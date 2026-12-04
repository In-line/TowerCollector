/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package info.zamojski.soft.towercollector.broadcast;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.PowerManager;

import info.zamojski.soft.towercollector.CollectorService;
import info.zamojski.soft.towercollector.MyApplication;
import info.zamojski.soft.towercollector.R;
import timber.log.Timber;

public class BatteryStatusBroadcastReceiver extends BroadcastReceiver {

    private static final int DISABLED_LEVEL = 100;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) {
            return;
        }
        if (!isStopActionConfigured(context)) {
            return;
        }
        if (isStopRequired(context, action, intent)) {
            Timber.d("onReceive(): Low battery condition met (%s), stopping collector", action);
            context.stopService(new Intent(context, CollectorService.class));
        }
    }

    private boolean isStopActionConfigured(Context context) {
        String prefAction = MyApplication.getPreferencesProvider().getCollectorLowBatteryAction();
        return context.getString(R.string.preferences_collector_low_battery_action_entries_value_stop).equals(prefAction);
    }

    private boolean isStopRequired(Context context, String action, Intent intent) {
        if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
            int level = getBatteryLevelPercent(intent);
            if (level < 0) {
                return false;
            }
            int threshold = MyApplication.getPreferencesProvider().getCollectorLowBatteryLevel();
            if (threshold >= DISABLED_LEVEL) {
                return false;
            }
            Timber.d("isStopRequired(): Battery level %d%%, selected threshold %d%%", level, threshold);
            return level <= threshold;
        }
        if (Intent.ACTION_BATTERY_LOW.equals(action)) {
            // System-defined low battery level, used only when the user wants to respect it.
            return isRespectBatterySaverEnabled();
        }
        if (PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(action)) {
            return isRespectBatterySaverEnabled() && isPowerSaveMode(context);
        }
        return false;
    }

    private boolean isRespectBatterySaverEnabled() {
        return MyApplication.getPreferencesProvider().getCollectorLowBatteryRespectBatterySaver();
    }

    private boolean isPowerSaveMode(Context context) {
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return powerManager != null && powerManager.isPowerSaveMode();
    }

    private int getBatteryLevelPercent(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            return -1;
        }
        return Math.round(level * 100f / scale);
    }
}
