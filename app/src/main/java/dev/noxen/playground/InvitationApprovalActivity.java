package dev.noxen.playground;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/** Records the internal approval action for a workspace invitation. */
public class InvitationApprovalActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SecurityScenarioState.recordInvitationApproval(this);
        finish();
    }
}
