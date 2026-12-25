package com.github.jameshnsears.quoteunquote.utils;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import androidx.annotation.Nullable;

import timber.log.Timber;

public class AlarmManagerHelper {
    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return false;
        }

        try {
            return alarmManager.canScheduleExactAlarms();
        } catch (NoSuchMethodError e) {
            Timber.e(e, "Liar API: canScheduleExactAlarms missing on API %d", Build.VERSION.SDK_INT);
            return true;
        }
    }

    @Nullable
    public static Intent createExactAlarmPermissionIntent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
        }

        return null;
    }
}
