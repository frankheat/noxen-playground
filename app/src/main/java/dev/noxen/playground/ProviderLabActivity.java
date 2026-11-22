package dev.noxen.playground;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Typeface;
import android.view.Gravity;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.LinkedHashMap;

/** Calls run off the UI thread so a provider hold can be inspected on the desktop. */
public class ProviderLabActivity extends AppCompatActivity {
    private static final String BASE = "content://dev.noxen.playground.providers/";
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private TextView output;
    private ScrollView scroll;
    private final LinkedHashMap<Long, String> results = new LinkedHashMap<>();
    private long nextResultId;

    private interface Operation { String run() throws Exception; }

    @Override protected void onCreate(Bundle state) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        EdgeToEdge.enable(this);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xfff8f9fa);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(16);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content);
        setContentView(scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        TextView title = new TextView(this);
        title.setText("Provider requests");
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xff333333);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.bottomMargin = dp(24);
        content.addView(title, titleParams);
        section(content, "RESULT");
        output = new TextView(this);
        output.setTextIsSelectable(true);
        output.setTextColor(0xff212121);
        output.setTextSize(14);
        output.setTypeface(Typeface.MONOSPACE);
        output.setBackgroundColor(0xffffffff);
        output.setText("Select a scenario. Results and exceptions appear here.");
        output.setPadding(dp(20), dp(20), dp(20), dp(20));
        content.addView(output);
        ContentResolver resolver = getContentResolver();
        section(content, "QUERY");
        add(content, "query · legacy arguments", () -> read(resolver.query(uri("notes"),
                new String[]{"_id", "title", "body"}, "title = ?", new String[]{"first"}, "_id ASC")));
        add(content, "query · Bundle arguments", () -> {
            Bundle args = new Bundle();
            args.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "title = ?");
            args.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, new String[]{"second"});
            return read(resolver.query(uri("notes"), null, args, new CancellationSignal()));
        });
        add(content, "query · empty result", () -> read(resolver.query(uri("notes"), null,
                "_id = ?", new String[]{"-1"}, null)));
        add(content, "query · null Cursor", () -> read(resolver.query(uri("null"), null, null, null, null)));
        add(content, "query · file metadata", () -> read(resolver.query(uri("metadata"), null, null, null, null)));
        section(content, "FILE IMPORT");
        add(content, "Import file · unsafe metadata filename", () -> importFile(false));
        add(content, "Import file · checked metadata filename", () -> importFile(true));
        add(content, "Check traversal proof", () -> {
            java.io.File proof = new java.io.File(getFilesDir(), "provider-proof.txt");
            return proof.exists() ? "Proof file exists: " + proof.getCanonicalPath() + " (" + proof.length() + " bytes)"
                    : "No traversal proof file";
        });
        add(content, "Reset traversal proof", () -> {
            java.io.File proof = new java.io.File(getFilesDir(), "provider-proof.txt");
            if (proof.exists() && !proof.delete()) throw new java.io.IOException("Cannot delete proof");
            return "Traversal proof removed";
        });
        section(content, "CURSOR DATA AND LIMITS");
        add(content, "query · integer / decimal / null", () -> read(resolver.query(uri("typed"), null, null, null, null)));
        add(content, "query · over snapshot row limit", () -> read(resolver.query(uri("many"), null, null, null, null)));
        add(content, "query · Blob remains original", () -> {
            try (Cursor c = resolver.query(uri("blob"), null, null, null, null)) {
                return c != null && c.moveToFirst() ? "Blob bytes: " + c.getBlob(0).length : "No blob";
            }
        });
        section(content, "ERRORS AND CANCELLATION");
        add(content, "query · provider exception", () -> read(resolver.query(uri("unknown"), null, null, null, null)));
        add(content, "query · cancelled", () -> {
            CancellationSignal signal = new CancellationSignal();
            signal.cancel();
            return read(resolver.query(uri("notes"), null, null, null, null, signal));
        });
        section(content, "MIME TYPE");
        add(content, "getType · expected MIME type", () -> describeMimeType(resolver.getType(uri("notes"))));
        add(content, "getType · unknown MIME type", () -> describeMimeType(resolver.getType(uri("mime-unknown"))));
        add(content, "getType · null MIME type", () -> describeMimeType(resolver.getType(uri("null"))));
        section(content, "FILE ACCESS");
        add(content, "openFileDescriptor · read", () -> {
            try (ParcelFileDescriptor file = resolver.openFileDescriptor(uri("report.txt"), "r")) {
                return file == null ? "null descriptor" : "Read descriptor returned";
            }
        });
        add(content, "openFileDescriptor · read/write", () -> {
            try (ParcelFileDescriptor file = resolver.openFileDescriptor(uri("report.txt"), "rw")) {
                return file == null ? "null descriptor" : "Read/write descriptor returned";
            }
        });
        add(content, "openFileDescriptor · missing file", () -> {
            try (ParcelFileDescriptor file = resolver.openFileDescriptor(uri("missing.txt"), "r")) {
                return file == null ? "null descriptor" : "Descriptor returned";
            }
        });
        add(content, "openInputStream", () -> {
            try (java.io.InputStream stream = resolver.openInputStream(uri("report.txt"))) {
                if (stream == null) return "null stream";
                byte[] bytes = new byte[128];
                int count = stream.read(bytes);
                return count < 0 ? "Empty file" : new String(bytes, 0, count, java.nio.charset.StandardCharsets.UTF_8);
            }
        });
        add(content, "openOutputStream · write demo file", () -> {
            try (java.io.OutputStream stream = resolver.openOutputStream(uri("report.txt"), "w")) {
                if (stream == null) return "null stream";
                stream.write("sender wrote demo\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                return "Demo file written";
            }
        });
        section(content, "INSERT, UPDATE AND DELETE");
        add(content, "insert demo note", () -> {
            ContentValues values = values("inserted");
            return String.valueOf(resolver.insert(uri("notes"), values));
        });
        add(content, "update first note", () -> Integer.toString(resolver.update(uri("notes"),
                values("updated"), "_id = ?", new String[]{"1"})));
        add(content, "delete inserted notes", () -> Integer.toString(resolver.delete(uri("notes"),
                "_id > ?", new String[]{"2"})));
        add(content, "Reset demo notes", () -> {
            Bundle result = resolver.call(uri("notes"), "reset", null, null);
            return result.getString("result");
        });
        section(content, "PROVIDER CALL");
        add(content, "call · echo", () -> {
            Bundle extras = new Bundle();
            extras.putString("message", "hello");
            Bundle result = resolver.call(uri("notes"), "echo", "original", extras);
            return result == null ? "null Bundle" : "arg=" + result.getString("arg") + ", message=" + result.getString("message");
        });
        section(content, "CONCURRENT QUERIES");
        addAction(content, "Two concurrent queries", () -> {
            results.clear();
            submit("Concurrent query A",
                    () -> read(resolver.query(uri("notes"), null, "_id = ?", new String[]{"1"}, null)));
            submit("Concurrent query B",
                    () -> read(resolver.query(uri("notes"), null, "_id = ?", new String[]{"2"}, null)));
        });
    }

    // Intentionally unsafe variant, confined to this test application's UID.
    // In the held response replace report.txt with ../files/provider-proof.txt.
    private String importFile(boolean checked) throws Exception {
        Uri source = uri("report.txt");
        try (Cursor cursor = getContentResolver().query(source, null, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) throw new java.io.IOException("No metadata");
            String name = cursor.getString(cursor.getColumnIndexOrThrow("_display_name"));
            long size = cursor.getLong(cursor.getColumnIndexOrThrow("_size"));
            if (name == null || size > 1024 * 1024) throw new java.io.IOException("Invalid file metadata");
            java.io.File base = getCacheDir().getCanonicalFile();
            java.io.File destination = new java.io.File(base, name);
            if (checked && !destination.getCanonicalPath().startsWith(base.getPath() + java.io.File.separator))
                throw new SecurityException("Filename escapes the cache directory");
            long copied = 0;
            try (java.io.InputStream input = getContentResolver().openInputStream(source)) {
                if (input == null) throw new java.io.IOException("No file stream");
                try (java.io.FileOutputStream output = new java.io.FileOutputStream(destination)) {
                    byte[] buffer = new byte[4096];
                    int count;
                    while ((count = input.read(buffer)) != -1) { output.write(buffer, 0, count); copied += count; }
                }
            }
            return "Written " + copied + " bytes to " + destination.getCanonicalPath()
                    + "\nOutside cache: " + !destination.getCanonicalPath().startsWith(base.getPath() + java.io.File.separator);
        }
    }

    private String describeMimeType(String mimeType) {
        String interpretation;
        if (mimeType == null) {
            interpretation = "The provider did not specify a MIME type.";
        } else if (ProviderLabProvider.NOTES_MIME_TYPE.equals(mimeType)) {
            interpretation = "Recognized as a list of playground notes.";
        } else {
            interpretation = "This MIME type is unknown to the playground.";
        }
        return "MIME type: " + mimeType + "\n" + interpretation;
    }

    private Uri uri(String path) { return Uri.parse(BASE + path); }

    private ContentValues values(String title) {
        ContentValues values = new ContentValues();
        values.put("title", title);
        values.put("body", "Demo body");
        return values;
    }

    private void add(LinearLayout content, String label, Operation operation) {
        addAction(content, label, () -> {
            results.clear();
            submit(label, operation);
        });
    }

    private void addAction(LinearLayout content, String label, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setBackgroundColor(0xffffffff);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextSize(16);
        button.setTextColor(0xff212121);
        card.addView(button);
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        card.setForeground(androidx.core.content.ContextCompat.getDrawable(this, value.resourceId));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        content.addView(card, params);
        card.setOnClickListener(view -> action.run());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void section(LinearLayout content, String label) {
        TextView heading = new TextView(this);
        heading.setText(label);
        heading.setTextSize(11);
        heading.setTextColor(0xff1565c0);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(dp(4), 0, 0, 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = label.equals("RESULT") ? 0 : dp(24);
        params.bottomMargin = dp(8);
        content.addView(heading, params);
    }

    private void submit(String label, Operation operation) {
        if (isDestroyed()) return;
        long resultId = ++nextResultId;
        results.put(resultId, label + "\nWaiting for result…");
        showResults();
        executor.execute(() -> execute(resultId, label, operation));
    }

    private void showResults() {
        output.setText(String.join("\n\n", results.values()));
        scroll.smoothScrollTo(0, 0);
    }

    private void execute(long resultId, String label, Operation operation) {
        String message;
        try { message = label + "\n" + operation.run(); }
        catch (Exception error) { message = label + "\n" + error.getClass().getSimpleName() + ": " + error.getMessage(); }
        String result = message;
        runOnUiThread(() -> {
            if (!isDestroyed() && results.containsKey(resultId)) {
                results.put(resultId, result);
                showResults();
            }
        });
    }

    private String read(Cursor cursor) {
        if (cursor == null) return "Cursor is null";
        try (Cursor c = cursor) {
            StringBuilder text = new StringBuilder();
            int rows = 0;
            while (c.moveToNext() && rows++ < 10) {
                for (int i = 0; i < c.getColumnCount(); i++)
                    text.append(c.getColumnName(i)).append('=').append(c.getString(i)).append("  ");
                text.append('\n');
            }
            return rows == 0 ? "No rows" : text.toString();
        }
    }

    @Override protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
