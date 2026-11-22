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

import androidx.appcompat.app.AppCompatActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Calls run off the UI thread so a provider hold can be inspected on the desktop. */
public class ProviderLabActivity extends AppCompatActivity {
    private static final String BASE = "content://dev.noxen.playground.providers/";
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private TextView output;
    private ScrollView scroll;

    private interface Operation { String run() throws Exception; }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding, padding, padding);
        scroll.addView(content);
        setContentView(scroll);
        TextView title = new TextView(this);
        title.setText("Provider requests");
        title.setTextSize(24);
        content.addView(title);
        output = new TextView(this);
        output.setTextIsSelectable(true);
        output.setText("Select a scenario. Results and exceptions appear here.");
        output.setPadding(0, padding, 0, padding);
        content.addView(output);
        ContentResolver resolver = getContentResolver();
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
        add(content, "query · integer / decimal / null", () -> read(resolver.query(uri("typed"), null, null, null, null)));
        add(content, "query · over snapshot row limit", () -> read(resolver.query(uri("many"), null, null, null, null)));
        add(content, "query · Blob remains original", () -> {
            try (Cursor c = resolver.query(uri("blob"), null, null, null, null)) {
                return c != null && c.moveToFirst() ? "Blob bytes: " + c.getBlob(0).length : "No blob";
            }
        });
        add(content, "query · provider exception", () -> read(resolver.query(uri("unknown"), null, null, null, null)));
        add(content, "query · cancelled", () -> {
            CancellationSignal signal = new CancellationSignal();
            signal.cancel();
            return read(resolver.query(uri("notes"), null, null, null, null, signal));
        });
        add(content, "getType · expected MIME type", () -> describeMimeType(resolver.getType(uri("notes"))));
        add(content, "getType · unknown MIME type", () -> describeMimeType(resolver.getType(uri("mime-unknown"))));
        add(content, "getType · null MIME type", () -> describeMimeType(resolver.getType(uri("null"))));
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
        add(content, "insert demo note", () -> {
            ContentValues values = values("inserted");
            return String.valueOf(resolver.insert(uri("notes"), values));
        });
        add(content, "update first note", () -> Integer.toString(resolver.update(uri("notes"),
                values("updated"), "_id = ?", new String[]{"1"})));
        add(content, "delete inserted notes", () -> Integer.toString(resolver.delete(uri("notes"),
                "_id > ?", new String[]{"2"})));
        add(content, "call · echo", () -> {
            Bundle extras = new Bundle();
            extras.putString("message", "hello");
            Bundle result = resolver.call(uri("notes"), "echo", "original", extras);
            return result == null ? "null Bundle" : "arg=" + result.getString("arg") + ", message=" + result.getString("message");
        });
        add(content, "Two concurrent queries", () -> {
            executor.execute(() -> execute("Concurrent query B",
                    () -> read(resolver.query(uri("notes"), null, "_id = ?", new String[]{"2"}, null))));
            return read(resolver.query(uri("notes"), null, "_id = ?", new String[]{"1"}, null));
        });
        add(content, "Reset demo notes", () -> {
            Bundle result = resolver.call(uri("notes"), "reset", null, null);
            return result.getString("result");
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
        TextView button = new TextView(this);
        button.setText(label);
        button.setTextSize(16);
        button.setTextColor(0xff212121);
        button.setBackgroundColor(0xffffffff);
        button.setPadding(24, 24, 24, 24);
        button.setClickable(true);
        button.setFocusable(true);
        android.util.TypedValue value = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        button.setForeground(androidx.core.content.ContextCompat.getDrawable(this, value.resourceId));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = 12;
        content.addView(button, params);
        button.setOnClickListener(view -> {
            output.setText(label + "\nWaiting for result…");
            scroll.smoothScrollTo(0, 0);
            executor.execute(() -> execute(label, operation));
        });
    }

    private void execute(String label, Operation operation) {
        String message;
        try { message = label + "\n" + operation.run(); }
        catch (Exception error) { message = label + "\n" + error.getClass().getSimpleName() + ": " + error.getMessage(); }
        String result = message;
        runOnUiThread(() -> {
            if (!isDestroyed()) {
                String previous = output.getText().toString();
                output.setText((previous.length() > 3000 ? "" : previous + "\n\n") + result);
                scroll.smoothScrollTo(0, 0);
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
