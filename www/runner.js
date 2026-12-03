// Madar heartbeat. Runs in the background about every 30 minutes, even when the app is closed.
// It reads a small snapshot the app saves, decides whether something deserves your attention,
// and posts at most a few nudges a day, never during quiet hours.

function pad(n) { return String(n).padStart(2, '0'); }
function ymd(d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); }
function pd(s) { return new Date(s + 'T12:00:00'); }
function days(a, b) { return Math.round((pd(b) - pd(a)) / 864e5); }
function hm(s) { var m = /^(\d{2}):(\d{2})$/.exec(s || ''); return m ? (+m[1]) * 60 + (+m[2]) : null; }
function r1(x) { return Math.round(x * 10) / 10; }
function kvGet(k) { try { var v = CapacitorKV.get(k); return v && v.value ? v.value : null; } catch (e) { return null; } }

addEventListener('sync', function (resolve, reject, args) {
  try { CapacitorKV.set('snap', String((args && args.snap) || '')); resolve(); } catch (e) { reject(e); }
});

addEventListener('last', function (resolve) {
  try { var v = kvGet('lastNudge'); resolve(v ? JSON.parse(v) : {}); } catch (e) { resolve({}); }
});

addEventListener('heartbeat', function (resolve) {
  try { beat(); } catch (e) { }
  resolve();
});

function beat() {
  var raw = kvGet('snap');
  if (!raw) return;
  var s = JSON.parse(raw);
  if (!s.on) return;
  var now = new Date();
  var mins = now.getHours() * 60 + now.getMinutes();
  var quietEnd = hm(s.quietEnd) || 510, bed = hm(s.bed) || 1425;
  if (mins < quietEnd || mins >= bed) return;
  if (Date.now() - (s.lastOpen || 0) < 45 * 60000) return; // you were just in the app

  var day = ymd(now);
  var log = {};
  try { log = JSON.parse(kvGet('nlog') || '{}'); } catch (e) { log = {}; }
  if (log.day !== day) log = { day: day, count: 0, keys: [] };
  if (log.count >= (s.maxNudges == null ? 4 : s.maxNudges)) return;
  if (log.lastAt && Date.now() - log.lastAt < 90 * 60000) return; // keep nudges spaced out

  // how far into the week we are (counted from the start date if it is this week)
  var ws = s.week, start = s.start && s.start > ws ? s.start : ws;
  var frac = Math.max(1, Math.min(7, days(start, day) + 1)) / 7;

  var c = [];
  (s.overdue || []).forEach(function (t) {
    c.push({ key: 'o' + t.id, kind: 'overdue', itemId: t.id, score: 9, title: 'Still open: ' + t.title, body: 'Do it today, move it, or drop it? Open Madar to decide.' });
  });
  (s.areas || []).forEach(function (a) {
    var idle = days(a.last || day, day);
    if (idle >= (a.neg || 7)) c.push({ key: 'n' + a.id, kind: 'nudge', areaId: a.id, score: 2 + idle / (a.neg || 7), title: 'Did we work on ' + a.name + ' today?', body: 'It has been ' + idle + ' days. Even 30 minutes keeps it alive.' });
    var debt = (a.q || 0) * frac - (a.done || 0);
    if (mins >= 15 * 60 && a.q > 0 && debt > Math.max(0.5, a.q * 0.25)) c.push({ key: 'd' + a.id, kind: 'nudge', areaId: a.id, score: 1 + debt / a.q, title: a.name + ' is ' + r1(debt) + ' h behind', body: 'Is now a good time for a focused hour?' });
  });
  c = c.filter(function (x) { return log.keys.indexOf(x.key) < 0; }).sort(function (x, y) { return y.score - x.score; });
  if (!c.length) return;
  var pick = c[0];

  CapacitorNotifications.schedule([{ id: 3000 + log.count, title: pick.title, body: pick.body, channelId: 'madar', smallIcon: 'ic_stat_madar', autoCancel: true }]);
  log.count++; log.keys.push(pick.key); log.lastAt = Date.now();
  CapacitorKV.set('nlog', JSON.stringify(log));
  pick.at = Date.now();
  CapacitorKV.set('lastNudge', JSON.stringify(pick));
}
