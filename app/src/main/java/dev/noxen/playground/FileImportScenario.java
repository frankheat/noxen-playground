package dev.noxen.playground;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Shared import flow used by the provider lab and the everyday-tasks screen. */
final class FileImportScenario {
    private FileImportScenario() {}

    static String run(Context context, boolean checked) throws Exception {
        Uri source = Uri.parse("content://dev.noxen.playground.providers/report.txt");
        try (Cursor cursor = context.getContentResolver().query(source, null, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) throw new java.io.IOException("No metadata");
            String name = cursor.getString(cursor.getColumnIndexOrThrow("_display_name"));
            long size = cursor.getLong(cursor.getColumnIndexOrThrow("_size"));
            if (name == null || size > 1024 * 1024) throw new java.io.IOException("Invalid file metadata");
            File base = context.getCacheDir().getCanonicalFile();
            File destination = new File(base, name);
            if (checked && !destination.getCanonicalPath().startsWith(base.getPath() + File.separator))
                throw new SecurityException("Filename escapes the cache directory");
            long copied = 0;
            try (InputStream input = context.getContentResolver().openInputStream(source)) {
                if (input == null) throw new java.io.IOException("No file stream");
                try (FileOutputStream output = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[4096];
                    int count;
                    while ((count = input.read(buffer)) != -1) { output.write(buffer, 0, count); copied += count; }
                }
            }
            return "Written " + copied + " bytes to " + destination.getCanonicalPath()
                    + "\nOutside cache: " + !destination.getCanonicalPath().startsWith(base.getPath() + File.separator);
        }
    }
}
