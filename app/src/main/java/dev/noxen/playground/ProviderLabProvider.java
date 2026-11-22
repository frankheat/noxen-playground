package dev.noxen.playground;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

/** Isolated, resettable provider data for request interception experiments. */
public class ProviderLabProvider extends ContentProvider {
    static final String NOTES_MIME_TYPE = "vnd.android.cursor.dir/vnd.noxen.note";
    private SQLiteOpenHelper helper;

    @Override public boolean onCreate() {
        Context context = getContext();
        helper = new SQLiteOpenHelper(context, "provider_lab.db", null, 1) {
            @Override public void onCreate(SQLiteDatabase db) {
                db.execSQL("CREATE TABLE notes (_id INTEGER PRIMARY KEY, title TEXT, body TEXT)");
                seed(db);
            }
            @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {}
        };
        return true;
    }

    private static void seed(SQLiteDatabase db) {
        db.execSQL("INSERT INTO notes (_id, title, body) VALUES (1, 'first', 'public note')");
        db.execSQL("INSERT INTO notes (_id, title, body) VALUES (2, 'second', 'another note')");
    }

    private void checkPath(Uri uri, String expected) {
        if (!expected.equals(uri.getLastPathSegment()))
            throw new IllegalArgumentException("Unknown provider lab path: " + uri.getPath());
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String path = uri.getLastPathSegment();
        if ("null".equals(path)) return null;
        if ("metadata".equals(path) || "report.txt".equals(path)) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"_display_name", "_size"});
            cursor.addRow(new Object[]{"report.txt", 18L});
            return cursor;
        }
        if ("many".equals(path)) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"_id", "title"});
            for (int i = 0; i < 101; i++) cursor.addRow(new Object[]{i, "row " + i});
            return cursor;
        }
        if ("typed".equals(path)) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"text", "integer", "decimal", "nullable"});
            cursor.addRow(new Object[]{"demo", Long.MAX_VALUE, 1.25, null});
            return cursor;
        }
        if ("blob".equals(path)) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"blob"});
            cursor.addRow(new Object[]{new byte[]{1, 2, 3}});
            return cursor;
        }
        checkPath(uri, "notes");
        return helper.getReadableDatabase().query("notes", projection, selection, args, null, null, sort);
    }

    @Override public String getType(Uri uri) {
        if ("null".equals(uri.getLastPathSegment())) return null;
        if ("mime-unknown".equals(uri.getLastPathSegment())) return "application/vnd.noxen.unknown";
        return NOTES_MIME_TYPE;
    }

    @Override public Uri insert(Uri uri, ContentValues values) {
        checkPath(uri, "notes");
        long id = helper.getWritableDatabase().insertOrThrow("notes", null, values);
        return uri.buildUpon().appendPath(Long.toString(id)).build();
    }

    @Override public int update(Uri uri, ContentValues values, String where, String[] args) {
        checkPath(uri, "notes");
        return helper.getWritableDatabase().update("notes", values, where, args);
    }

    @Override public int delete(Uri uri, String where, String[] args) {
        checkPath(uri, "notes");
        return helper.getWritableDatabase().delete("notes", where, args);
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        Bundle result = new Bundle();
        if ("reset".equals(method)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                db.delete("notes", null, null);
                seed(db);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            result.putString("result", "Demo notes reset");
            File report = new File(getContext().getFilesDir(), "provider-lab-report.txt");
            if (report.exists() && !report.delete())
                throw new IllegalStateException("Could not reset the demo file");
        } else if ("echo".equals(method)) {
            result.putString("arg", arg);
            result.putString("message", extras == null ? null : extras.getString("message"));
        } else throw new IllegalArgumentException("Unknown provider lab method");
        return result;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        checkPath(uri, "report.txt");
        if (!java.util.Arrays.asList("r", "rw", "w", "wa", "wt", "rwt").contains(mode))
            throw new FileNotFoundException("Unsupported demo file mode");
        File file = new File(getContext().getFilesDir(), "provider-lab-report.txt");
        if (!file.exists()) {
            try (FileOutputStream stream = new FileOutputStream(file)) {
                stream.write("playground report\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            } catch (IOException error) {
                throw new FileNotFoundException(error.toString());
            }
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode));
    }
}
