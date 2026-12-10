package dev.noxen.playground;

import android.content.Intent;
import android.os.Bundle;

/** Shared on-screen representation of an Activity's incoming Intent. */
final class IntentDump {
    private IntentDump() {}

    static String format(Intent intent) {
        if (intent == null) return "(null intent)";

        StringBuilder sb = new StringBuilder();

        sb.append("ACTION\n");
        sb.append(intent.getAction() != null ? intent.getAction() : "(none)");
        sb.append("\n\n");

        sb.append("DATA\n");
        sb.append(intent.getDataString() != null ? intent.getDataString() : "(none)");
        sb.append("\n\n");

        sb.append("CATEGORIES\n");
        if (intent.getCategories() != null && !intent.getCategories().isEmpty()) {
            for (String cat : intent.getCategories()) {
                sb.append("  ").append(cat).append("\n");
            }
        } else {
            sb.append("(none)\n");
        }
        sb.append("\n");

        sb.append("EXTRAS\n");
        Bundle extras = intent.getExtras();
        if (extras != null && !extras.isEmpty()) {
            for (String key : extras.keySet()) {
                Object value = extras.get(key);
                String type = value != null ? value.getClass().getSimpleName() : "null";
                sb.append("  ").append(key)
                  .append(" (").append(type).append(")")
                  .append(": ").append(value).append("\n");
            }
        } else {
            sb.append("(none)\n");
        }

        return sb.toString();
    }
}
