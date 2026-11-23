package dev.noxen.playground;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Exported entry that deliberately relays caller-controlled data internally. */
public class SecurityScenarioRelayReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent request) {
        if (!"dev.noxen.playground.security.RELAY".equals(request.getAction())) return;
        Intent forwarded = new Intent(context, SecurityScenarioInternalReceiver.class);
        forwarded.setAction("dev.noxen.playground.security.INTERNAL");
        forwarded.putExtra("message", request.getStringExtra("message"));
        context.sendBroadcast(forwarded);
    }
}
