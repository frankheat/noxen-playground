package dev.noxen.playground;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ordinary app workflows with visible results for runtime investigation. */
public class SecurityScenariosActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ScrollView scroll;
    private TextView result;
    private long taskGeneration;

    private interface Task { String run() throws Exception; }

    @Override protected void onCreate(Bundle state) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        scroll = new ScrollView(this);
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
        result = text("Choose an action to see what the app does.", 14, 0xff212121, false);
        result.setTypeface(Typeface.MONOSPACE);
        result.setTextIsSelectable(true);
        result.setBackgroundColor(0xffffffff);
        result.setPadding(dp(20), dp(20), dp(20), dp(20));
        content.addView(result);

        heading(content, "DOCUMENTS");
        description(content, "Import a report and browse the files stored by the app.");
        card(content, "Import sample report", () -> submit("Import report", () -> {
            FileImportScenario.run(this, false);
            return "Report imported";
        }));
        card(content, "Browse stored files", () -> show(storedFiles()));

        heading(content, "NOTES");
        description(content, "Read the notes available in the app.");
        card(content, "View notes", () -> submit("Notes", this::readNotes));

        heading(content, "INVITATIONS");
        description(content, "Follow an invitation to the private workspace.");
        card(content, "Continue invitation", () -> {
            Intent next = new Intent(this, SecurityScenarioVaultActivity.class);
            Intent invitation = new Intent(this, SecurityScenarioRedirectActivity.class);
            invitation.putExtra("next", next);
            startActivity(invitation);
            show("Invitation submitted");
        });
        card(content, "View workspace activity", () -> show("Workspace visits: "
                + SecurityScenarioState.count(this, SecurityScenarioState.REDIRECT)));

        heading(content, "STATUS");
        description(content, "Send an update and view the latest status.");
        card(content, "Post status update", () -> {
            Intent update = new Intent(this, SecurityScenarioRelayReceiver.class);
            update.setAction("dev.noxen.playground.security.RELAY");
            update.putExtra("message", "Ready for review");
            sendBroadcast(update);
            show("Status update sent");
        });
        card(content, "View latest status", () -> show("Latest status: "
                + SecurityScenarioState.relayValue(this)));

        heading(content, "DATA");
        card(content, "Reset local data", () -> submit("Reset", () -> {
            File proof = new File(getFilesDir(), "provider-proof.txt");
            File report = new File(getCacheDir(), "report.txt");
            if ((proof.exists() && !proof.delete()) || (report.exists() && !report.delete()))
                return "Some files could not be removed";
            SecurityScenarioState.reset(this, SecurityScenarioState.REDIRECT);
            SecurityScenarioState.reset(this, SecurityScenarioState.RELAY);
            return "Local data cleared";
        }));
    }

    private String readNotes() {
        Uri uri = Uri.parse("content://dev.noxen.playground.open/notes");
        StringBuilder lines = new StringBuilder();
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{"_id", "title", "body"}, null, null, "_id ASC")) {
            if (cursor == null) return "No notes available";
            while (cursor.moveToNext()) {
                if (lines.length() > 0) lines.append('\n');
                lines.append(cursor.getString(1)).append(" — ").append(cursor.getString(2));
            }
        }
        return lines.length() == 0 ? "No notes available" : lines.toString();
    }

    private String storedFiles() {
        StringBuilder lines = new StringBuilder();
        appendFiles(lines, "Imported", getCacheDir());
        appendFiles(lines, "App files", getFilesDir());
        return lines.toString();
    }

    private void appendFiles(StringBuilder lines, String label, File directory) {
        File[] files = directory.listFiles();
        lines.append(label).append(": ");
        if (files == null || files.length == 0) {
            lines.append("(empty)");
        } else {
            boolean first = true;
            for (File file : files) {
                if (!file.isFile()) continue;
                if (!first) lines.append(", ");
                lines.append(file.getName());
                first = false;
            }
            if (first) lines.append("(empty)");
        }
        lines.append('\n');
    }

    private void submit(String label, Task task) {
        long generation = ++taskGeneration;
        renderResult(label + "\nWaiting for result…");
        executor.execute(() -> {
            String outcome;
            try { outcome = task.run(); }
            catch (Exception error) { outcome = error.getClass().getSimpleName() + ": " + error.getMessage(); }
            String message = label + "\n" + outcome;
            runOnUiThread(() -> {
                if (!isDestroyed() && taskGeneration == generation) renderResult(message);
            });
        });
    }

    private void show(String message) {
        ++taskGeneration;
        renderResult(message);
    }

    private void renderResult(String message) {
        result.setText(message);
        scroll.smoothScrollTo(0, 0);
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

    @Override protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
