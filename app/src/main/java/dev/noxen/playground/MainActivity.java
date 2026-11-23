package dev.noxen.playground;

import android.content.Intent;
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

/** Entry point for app workflows and the component API catalogue. */
public class MainActivity extends AppCompatActivity {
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

        TextView title = new TextView(this);
        title.setText("noxen playground");
        title.setTextColor(0xff333333);
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.bottomMargin = dp(24);
        content.addView(title, titleParams);

        heading(content, "EXPLORE");
        card(content, "App workflows", () -> startActivity(new Intent(this, AppWorkflowsActivity.class)));

        heading(content, "COMPONENTS");
        card(content, "Activities", () -> open(ScenarioCatalogueActivity.ACTIVITIES));
        card(content, "Broadcasts", () -> open(ScenarioCatalogueActivity.BROADCASTS));
        card(content, "Services", () -> open(ScenarioCatalogueActivity.SERVICES));
        card(content, "PendingIntents", () -> open(ScenarioCatalogueActivity.PENDING_INTENTS));
        card(content, "Providers", () -> startActivity(new Intent(this, ProviderLabActivity.class)));
    }

    private void open(String category) {
        Intent intent = new Intent(this, ScenarioCatalogueActivity.class);
        intent.putExtra(ScenarioCatalogueActivity.EXTRA_CATEGORY, category);
        startActivity(intent);
    }

    private void heading(LinearLayout parent, String label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextSize(11);
        view.setTextColor(0xff1565c0);
        view.setTypeface(null, Typeface.BOLD);
        view.setPadding(dp(4), 0, 0, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = label.equals("EXPLORE") ? 0 : dp(24);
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
        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(16);
        text.setTextColor(0xff212121);
        card.addView(text);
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
