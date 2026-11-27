package dev.noxen.playground;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ordinary app workflows with visible results for runtime investigation. */
public class AppWorkflowsActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String[]> documentPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) {
                    show("Import file", "No file selected");
                    return;
                }
                submit("Import file", () -> {
                    FileImportScenario.ImportResult imported = FileImportScenario.importFile(
                            this, uri, new File(getCacheDir(), "documents"), false);
                    SpannableStringBuilder details = new SpannableStringBuilder();
                    appendBoldLabel(details, "Imported:");
                    details.append(imported.name).append('\n');
                    appendBoldLabel(details, "Saved to:");
                    details.append(imported.destination.getCanonicalPath());
                    return details;
                });
            });
    private ScrollView scroll;
    private TextView result;
    private long taskGeneration;

    private interface Task { CharSequence run() throws Exception; }

    private static void appendBoldText(SpannableStringBuilder text, String label) {
        int start = text.length();
        text.append(label);
        text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static void appendBoldLabel(SpannableStringBuilder text, String label) {
        appendBoldText(text, label);
        text.append(' ');
    }

    private static CharSequence formatResult(String title, CharSequence details) {
        SpannableStringBuilder text = new SpannableStringBuilder();
        appendBoldText(text, title);
        return text.append("\n\n").append(details);
    }

    private static CharSequence labeledValue(String label, String value) {
        SpannableStringBuilder text = new SpannableStringBuilder();
        appendBoldLabel(text, label);
        return text.append(value);
    }

    @Override protected void onCreate(Bundle state) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        if (getIntent().hasExtra("next")) {
            openInvitationDestination();
            return;
        }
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

        TextView title = text("App workflows", 24, 0xff333333, true);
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
        description(content, "Choose a file to import. The app shows where it saved the copy.");
        card(content, "Import file", () -> documentPicker.launch(new String[]{"*/*"}));

        heading(content, "NOTES");
        description(content, "Read the notes available in the app.");
        card(content, "View notes", () -> submit("View notes", this::readNotes));

        heading(content, "INVITATIONS");
        description(content, "Review a workspace invitation and check its status.");
        card(content, "Review invitation", () -> new AlertDialog.Builder(this)
                .setTitle("Workspace invitation")
                .setMessage("Research workspace\n\nYou have been invited to join as a collaborator.")
                .setPositiveButton("Accept invitation", (dialog, which) -> {
                    Intent invitation = new Intent(this, AppWorkflowsActivity.class);
                    invitation.putExtra("next", new Intent(this, InvitationApprovalActivity.class));
                    startActivity(invitation);
                })
                .setNegativeButton("Not now", null)
                .show());
        card(content, "View invitation status", () -> {
            int approvals = SecurityScenarioState.count(this, SecurityScenarioState.APPROVAL);
            SpannableStringBuilder details = new SpannableStringBuilder();
            appendBoldLabel(details, "Status:");
            details.append(approvals == 0 ? "Pending" : "Accepted").append('\n');
            appendBoldLabel(details, "Approvals:");
            details.append(String.valueOf(approvals));
            show("View invitation status", details);
        });

        heading(content, "STATUS");
        description(content, "Submit a document for review and check whether it is available.");
        card(content, "Submit for review", () -> {
            Intent update = new Intent(this, SecurityScenarioRelayReceiver.class);
            update.setAction("dev.noxen.playground.security.RELAY");
            update.putExtra("status", "pending");
            sendBroadcast(update);
            show("Submit for review", "Review requested");
        });
        card(content, "View review status", () -> show("View review status",
                labeledValue("Status:", "approved".equals(SecurityScenarioState.reviewStatus(this))
                        ? "Approved" : "Pending")));
        card(content, "Open review document", () -> {
            if (!"approved".equals(SecurityScenarioState.reviewStatus(this))) {
                show("Open review document", "Document unavailable until approval");
                return;
            }
            show("Open review document", "Internal review document\n\n"
                    + "Project: Northstar\nDecision: Approved\nReview reference: NS-2048");
        });

        heading(content, "DATA");
        card(content, "Reset local data", () -> submit("Reset local data", () -> {
            File proof = new File(getFilesDir(), "provider-proof.txt");
            File report = new File(getCacheDir(), "report.txt");
            File imported = new File(getCacheDir(), "documents");
            if ((proof.exists() && !proof.delete()) || (report.exists() && !report.delete())
                    || !clearImportedFiles(imported))
                return "Some files could not be removed";
            SecurityScenarioState.reset(this, SecurityScenarioState.APPROVAL);
            SecurityScenarioState.reset(this, SecurityScenarioState.REVIEW_STATUS);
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

    private boolean clearImportedFiles(File directory) {
        File[] files = directory.listFiles();
        if (files == null) return !directory.exists();
        boolean cleared = true;
        for (File file : files) {
            if (file.isFile() && !file.delete()) cleared = false;
        }
        return cleared;
    }

    private void submit(String label, Task task) {
        long generation = ++taskGeneration;
        renderResult(formatResult(label, "Waiting for result…"));
        executor.execute(() -> {
            CharSequence outcome;
            try { outcome = task.run(); }
            catch (Exception error) { outcome = error.getClass().getSimpleName() + ": " + error.getMessage(); }
            CharSequence message = formatResult(label, outcome);
            runOnUiThread(() -> {
                if (!isDestroyed() && taskGeneration == generation) renderResult(message);
            });
        });
    }

    /** Intentionally trusts the nested destination for the Intent redirection scenario. */
    private void openInvitationDestination() {
        try {
            Intent next = Build.VERSION.SDK_INT >= 33
                    ? getIntent().getParcelableExtra("next", Intent.class)
                    : getIntent().getParcelableExtra("next");
            if (next == null) {
                Toast.makeText(this, "Invitation could not be opened", Toast.LENGTH_LONG).show();
            } else {
                startActivity(next);
            }
        } catch (RuntimeException error) {
            Toast.makeText(this, "Invitation could not be opened", Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void show(String title, CharSequence details) {
        ++taskGeneration;
        renderResult(formatResult(title, details));
    }

    private void renderResult(CharSequence message) {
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
