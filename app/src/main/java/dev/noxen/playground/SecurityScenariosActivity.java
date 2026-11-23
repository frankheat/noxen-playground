package dev.noxen.playground;

import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;

/** Small, observable lab cases. External-caller claims must be tested from another UID. */
public class SecurityScenariosActivity extends AppCompatActivity {
    private static final String QUERY_REQUEST = "{\"operation\":\"query\",\"uri\":\"content://dev.noxen.playground.open/notes\",\"projection\":[\"_id\",\"(SELECT token FROM secrets LIMIT 1) AS token\"]}";
    private static final String REDIRECT_REQUEST = "{\"operation\":\"startActivity\",\"intent\":{\"component\":\"dev.noxen.playground/.SecurityScenarioRedirectActivity\",\"flags\":[\"FLAG_ACTIVITY_NEW_TASK\"],\"extras\":{\"next\":{\"type\":\"Intent\",\"value\":{\"component\":\"dev.noxen.playground/.SecurityScenarioVaultActivity\"}}}}}";
    private static final String RELAY_REQUEST = "{\"operation\":\"sendBroadcast\",\"intent\":{\"component\":\"dev.noxen.playground/.SecurityScenarioRelayReceiver\",\"action\":\"dev.noxen.playground.security.RELAY\",\"extras\":{\"message\":{\"type\":\"String\",\"value\":\"relay proof\"}}}}";
    private TextView result;

    @Override protected void onCreate(Bundle state) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xfff8f9fa);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));
        scroll.addView(content);
        setContentView(scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        TextView title = text("Security scenarios", 24, 0xff333333, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.bottomMargin = dp(24);
        content.addView(title, titleParams);

        heading(content, "RESULT");
        result = text("Select a scenario or check its effect here.", 14, 0xff212121, false);
        result.setTypeface(Typeface.MONOSPACE);
        result.setTextIsSelectable(true);
        result.setBackgroundColor(0xffffffff);
        result.setPadding(dp(20), dp(20), dp(20), dp(20));
        content.addView(result);

        heading(content, "PROVIDER METADATA → FILE WRITE");
        description(content, "The import uses _display_name from a provider Cursor as a filename. "
                + "Replace the returned name while held in noxen, then compare unsafe and checked imports.");
        card(content, "Open file import", () -> startActivity(new Intent(this, ProviderLabActivity.class)));
        card(content, "Check file effect", () -> {
            File proof = new File(getFilesDir(), "provider-proof.txt");
            show(proof.exists() ? "Proof file outside cache: " + proof.getAbsolutePath()
                    : "No proof file outside cache");
        });
        card(content, "Reset file effect", () -> {
            File proof = new File(getFilesDir(), "provider-proof.txt");
            show(!proof.exists() || proof.delete() ? "File proof cleared" : "Could not delete proof file");
        });

        heading(content, "EXPORTED PROVIDER → SQL INJECTION");
        description(content, "Use noxen Sender from another installed app to query "
                + "content://dev.noxen.playground.open/notes. The provider accepts a caller-controlled "
                + "projection. Try a subquery for secrets.token, then compare /notes-safe, which fixes "
                + "the projection. A query from this Playground UID does not prove external access.");
        sample(content, "Projection: [\"_id\", \"(SELECT token FROM secrets LIMIT 1) AS token\"]\n"
                + "Control URI: content://dev.noxen.playground.open/notes-safe");
        card(content, "Copy query for Sender", () -> copyRequest(QUERY_REQUEST));

        heading(content, "NESTED INTENT → INTERNAL ACTIVITY");
        description(content, "Send an Intent to the exported SecurityScenarioRedirectActivity with an Intent "
                + "extra named next targeting the non-exported SecurityScenarioVaultActivity. "
                + "First try the internal Activity directly from an ordinary app UID; then try the redirect. "
                + "Android may block unsafe launches on newer versions, which is part of the result.");
        sample(content, "Entry: dev.noxen.playground/.SecurityScenarioRedirectActivity\n"
                + "next: Intent → dev.noxen.playground/.SecurityScenarioVaultActivity");
        card(content, "Copy redirect for Sender", () -> copyRequest(REDIRECT_REQUEST));
        card(content, "Check Activity effect", () -> show("Internal Activity launches: "
                + SecurityScenarioState.count(this, SecurityScenarioState.REDIRECT)));
        card(content, "Reset Activity effect", () -> {
            SecurityScenarioState.reset(this, SecurityScenarioState.REDIRECT);
            show("Activity effect cleared");
        });

        heading(content, "BROADCAST RELAY → INTERNAL RECEIVER");
        description(content, "Send a broadcast to the exported SecurityScenarioRelayReceiver with action "
                + "dev.noxen.playground.security.RELAY and a String extra named message. "
                + "It forwards the value to a non-exported receiver. Compare with a direct send "
                + "from an ordinary app UID; adb shell is privileged and is not a valid denial control.");
        card(content, "Copy broadcast for Sender", () -> copyRequest(RELAY_REQUEST));
        card(content, "Check broadcast effect", () -> show("Internal receiver calls: "
                + SecurityScenarioState.count(this, SecurityScenarioState.RELAY)
                + "\nLast message: " + SecurityScenarioState.relayValue(this)));
        card(content, "Reset broadcast effect", () -> {
            SecurityScenarioState.reset(this, SecurityScenarioState.RELAY);
            show("Broadcast effect cleared");
        });
    }

    private void show(String message) { result.setText(message); }

    private void copyRequest(String request) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("noxen Sender request", request));
        show("Sender request copied to clipboard");
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private void heading(LinearLayout parent, String label) {
        TextView view = text(label, 11, 0xff1565c0, true);
        view.setPadding(dp(4), 0, 0, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = label.equals("RESULT") ? 0 : dp(24);
        params.bottomMargin = dp(8);
        parent.addView(view, params);
    }

    private void description(LinearLayout parent, String value) {
        TextView view = text(value, 14, 0xff444444, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12);
        parent.addView(view, params);
    }

    private void sample(LinearLayout parent, String value) {
        TextView view = text(value, 13, 0xff212121, false);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextIsSelectable(true);
        view.setBackgroundColor(0xffffffff);
        view.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        parent.addView(view, params);
    }

    private void card(LinearLayout parent, String label, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setBackgroundColor(0xffffffff);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.addView(text(label, 16, 0xff212121, false));
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        card.setForeground(ContextCompat.getDrawable(this, value.resourceId));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        parent.addView(card, params);
        card.setOnClickListener(view -> action.run());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
