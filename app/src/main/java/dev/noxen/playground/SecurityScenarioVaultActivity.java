package dev.noxen.playground;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/** Non-exported effect used by the Intent redirection scenario. */
public class SecurityScenarioVaultActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SecurityScenarioState.recordRedirect(this);
        finish();
    }
}
