package dev.noxen.playground;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SecurityScenarioInternalReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if ("dev.noxen.playground.security.INTERNAL".equals(intent.getAction()))
            SecurityScenarioState.recordReviewStatus(context, intent.getStringExtra("status"));
    }
}
