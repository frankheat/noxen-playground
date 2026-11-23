package dev.noxen.playground;

import android.content.Context;
import android.content.SharedPreferences;

final class SecurityScenarioState {
    static final String REDIRECT = "redirect_count";
    static final String RELAY = "relay_count";
    static final String RELAY_VALUE = "relay_value";
    private static final String FILE = "security_scenarios";

    private SecurityScenarioState() {}

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static int count(Context context, String key) {
        return preferences(context).getInt(key, 0);
    }

    static String relayValue(Context context) {
        return preferences(context).getString(RELAY_VALUE, "(none)");
    }

    static void recordRedirect(Context context) {
        SharedPreferences store = preferences(context);
        store.edit().putInt(REDIRECT, store.getInt(REDIRECT, 0) + 1).apply();
    }

    static void recordRelay(Context context, String value) {
        SharedPreferences store = preferences(context);
        store.edit().putInt(RELAY, store.getInt(RELAY, 0) + 1)
                .putString(RELAY_VALUE, value).apply();
    }

    static void reset(Context context, String key) {
        SharedPreferences.Editor edit = preferences(context).edit().remove(key);
        if (RELAY.equals(key)) edit.remove(RELAY_VALUE);
        edit.apply();
    }
}
