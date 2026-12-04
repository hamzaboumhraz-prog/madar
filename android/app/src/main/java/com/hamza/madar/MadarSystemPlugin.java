package com.hamza.madar;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.Settings;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;

/** Small bridge to Android system features Madar needs: battery, alarms, calendar, links. */
@CapacitorPlugin(name = "MadarSystem")
public class MadarSystemPlugin extends Plugin {

    private void start(Intent i, PluginCall call, String fail) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject(fail);
        }
    }

    @PluginMethod
    public void batteryStatus(PluginCall call) {
        PowerManager pm = (PowerManager) getContext().getSystemService(Context.POWER_SERVICE);
        JSObject r = new JSObject();
        r.put("ignoring", pm != null && pm.isIgnoringBatteryOptimizations(getContext().getPackageName()));
        call.resolve(r);
    }

    @PluginMethod
    public void requestIgnoreBattery(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        i.setData(Uri.parse("package:" + getContext().getPackageName()));
        start(i, call, "Could not open battery settings");
    }

    @PluginMethod
    public void setAlarm(PluginCall call) {
        Intent i = new Intent(AlarmClock.ACTION_SET_ALARM);
        i.putExtra(AlarmClock.EXTRA_HOUR, call.getInt("hour", 8));
        i.putExtra(AlarmClock.EXTRA_MINUTES, call.getInt("minute", 0));
        i.putExtra(AlarmClock.EXTRA_MESSAGE, call.getString("label", "Madar"));
        i.putExtra(AlarmClock.EXTRA_SKIP_UI, call.getBoolean("skipUi", true));
        JSArray days = call.getArray("days");
        if (days != null && days.length() > 0) {
            ArrayList<Integer> d = new ArrayList<>();
            for (int k = 0; k < days.length(); k++) {
                try { d.add(days.getInt(k)); } catch (Exception ignored) { }
            }
            if (!d.isEmpty()) i.putExtra(AlarmClock.EXTRA_DAYS, d);
        }
        start(i, call, "No clock app found");
    }

    @PluginMethod
    public void addEvent(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI);
        i.putExtra(CalendarContract.Events.TITLE, call.getString("title", ""));
        i.putExtra(CalendarContract.Events.DESCRIPTION, call.getString("notes", ""));
        i.putExtra(CalendarContract.Events.EVENT_LOCATION, call.getString("location", ""));
        Long b = call.getLong("begin");
        Long e = call.getLong("end");
        if (b != null) i.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, b.longValue());
        if (e != null) i.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.longValue());
        start(i, call, "No calendar app found");
    }

    @PluginMethod
    public void openUrl(PluginCall call) {
        String url = call.getString("url", "");
        Intent i = new Intent(url.startsWith("tel:") ? Intent.ACTION_DIAL : Intent.ACTION_VIEW, Uri.parse(url));
        start(i, call, "Could not open link");
    }

    /** A short tap of vibration so you feel when Madar starts and stops listening. */
    @PluginMethod
    public void buzz(PluginCall call) {
        int ms = call.getInt("ms", 30);
        try {
            Vibrator v;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                v = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(Math.max(10, Math.min(ms, 400)), VibrationEffect.DEFAULT_AMPLITUDE));
        } catch (Exception e) {}
        call.resolve();
    }
}
