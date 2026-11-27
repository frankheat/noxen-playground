package dev.noxen.playground;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.IOException;

/** Shared import flow used by the provider lab and the everyday-tasks screen. */
final class FileImportScenario {
    private static final long MAX_BYTES = 1024 * 1024;
    private FileImportScenario() {}

    static final class ImportResult {
        final String name;
        final File destination;
        final long copied;
        final boolean outsideImportDirectory;

        ImportResult(String name, File destination, long copied, boolean outsideImportDirectory) {
            this.name = name;
            this.destination = destination;
            this.copied = copied;
            this.outsideImportDirectory = outsideImportDirectory;
        }
    }

    static String run(Context context, boolean checked) throws Exception {
        Uri source = Uri.parse("content://dev.noxen.playground.providers/report.txt");
        ImportResult result = importFile(context, source, context.getCacheDir(), checked);
        return "Written " + result.copied + " bytes to " + result.destination.getCanonicalPath()
                + "\nOutside cache: " + result.outsideImportDirectory;
    }

    static ImportResult importFile(Context context, Uri source, File importDirectory,
                                   boolean checked) throws Exception {
        try (Cursor cursor = context.getContentResolver().query(source,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (cursor == null || !cursor.moveToFirst()) throw new IOException("No metadata");
            String name = cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
            int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
            if (name == null || name.isEmpty() || (sizeIndex >= 0 && !cursor.isNull(sizeIndex)
                    && cursor.getLong(sizeIndex) > MAX_BYTES)) throw new IOException("Invalid file metadata");
            File base = importDirectory.getCanonicalFile();
            if (!base.isDirectory() && !base.mkdirs()) throw new IOException("Cannot create import directory");
            File destination = new File(base, name);
            if (checked && !destination.getCanonicalPath().startsWith(base.getPath() + File.separator))
                throw new SecurityException("Filename escapes the cache directory");
            File staged = File.createTempFile("noxen-import-", ".tmp", context.getCacheDir());
            long copied = 0;
            try {
                try (InputStream input = context.getContentResolver().openInputStream(source)) {
                    if (input == null) throw new IOException("No file stream");
                    try (FileOutputStream output = new FileOutputStream(staged)) {
                        byte[] buffer = new byte[4096];
                        int count;
                        while ((count = input.read(buffer)) != -1) {
                            if (copied + count > MAX_BYTES) throw new IOException("File too large");
                            output.write(buffer, 0, count);
                            copied += count;
                        }
                    }
                }
                try (InputStream input = new FileInputStream(staged);
                     FileOutputStream output = new FileOutputStream(destination)) {
                    byte[] buffer = new byte[4096];
                    int count;
                    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                }
            } finally {
                if (!staged.delete()) staged.deleteOnExit();
            }
            return new ImportResult(name, destination, copied,
                    !destination.getCanonicalPath().startsWith(base.getPath() + File.separator));
        }
    }
}
