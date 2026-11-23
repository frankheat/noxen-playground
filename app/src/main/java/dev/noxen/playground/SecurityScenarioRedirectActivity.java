package dev.noxen.playground;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Deliberately forwards a caller-supplied nested Intent for the lab. */
public class SecurityScenarioRedirectActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Intent next = Build.VERSION.SDK_INT >= 33
                    ? getIntent().getParcelableExtra("next", Intent.class)
                    : getIntent().getParcelableExtra("next");
            if (next == null) {
                Toast.makeText(this, "Missing nested Intent: next", Toast.LENGTH_LONG).show();
            } else {
                // Do not bypass Android's launch protection: its decision is part of the result.
                startActivity(next);
            }
        } catch (RuntimeException error) {
            Toast.makeText(this, "Redirect blocked: " + error.getClass().getSimpleName(),
                    Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
