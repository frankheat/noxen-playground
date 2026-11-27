package dev.noxen.playground;

import android.content.Context;
import android.content.SharedPreferences;

final class SecurityScenarioState {
    static final String APPROVAL = "invitation_approvals";
    static final String REVIEW_STATUS = "review_status";
    private static final String FILE = "security_scenarios";

    private SecurityScenarioState() {}

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static int count(Context context, String key) {
        return preferences(context).getInt(key, 0);
    }

    static String reviewStatus(Context context) {
        return preferences(context).getString(REVIEW_STATUS, "pending");
    }

    static void recordInvitationApproval(Context context) {
        SharedPreferences store = preferences(context);
        store.edit().putInt(APPROVAL, store.getInt(APPROVAL, 0) + 1).apply();
    }

    static void recordReviewStatus(Context context, String value) {
        if (!"pending".equals(value) && !"approved".equals(value)) return;
        preferences(context).edit().putString(REVIEW_STATUS, value).apply();
    }

    static void reset(Context context, String key) {
        preferences(context).edit().remove(key).apply();
    }
}
