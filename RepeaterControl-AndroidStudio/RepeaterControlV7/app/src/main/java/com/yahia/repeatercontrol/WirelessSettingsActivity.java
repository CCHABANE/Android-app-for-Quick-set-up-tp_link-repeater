package com.yahia.repeatercontrol;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WirelessSettingsActivity extends AppCompatActivity {

    private TextInputEditText etSsid;
    private TextInputEditText etWifiPassword;
    private MaterialButton btnSave;
    private ProgressBar progressSave;
    private TextView tvSaveStatus;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wireless_settings);

        TextView tvSessionInfo = findViewById(R.id.tvSessionInfo);
        etSsid = findViewById(R.id.etSsid);
        etWifiPassword = findViewById(R.id.etWifiPassword);
        btnSave = findViewById(R.id.btnSave);
        progressSave = findViewById(R.id.progressSave);
        tvSaveStatus = findViewById(R.id.tvSaveStatus);

        RepeaterClient client = RepeaterClient.getInstance();
        tvSessionInfo.setText("Connected to " + client.getBaseUrl() + " | id: " + client.getRawSessionId());

        btnSave.setOnClickListener(v -> applySettings());
    }

    private void applySettings() {
        String ssid = etSsid.getText() != null ? etSsid.getText().toString().trim() : "";
        String psk = etWifiPassword.getText() != null ? etWifiPassword.getText().toString() : "";

        if (ssid.isEmpty()) {
            showStatus(false, "SSID cannot be empty.");
            return;
        }
        if (psk.length() < 8) {
            showStatus(false, "WPA2 password must be at least 8 characters.");
            return;
        }

        btnSave.setEnabled(false);
        progressSave.setVisibility(View.VISIBLE);

        executor.execute(() -> {
            try {
                RepeaterClient.Result res = RepeaterClient.getInstance().saveWirelessSettings(ssid, psk);
                runOnUiThread(() -> {
                    btnSave.setEnabled(true);
                    progressSave.setVisibility(View.GONE);
                    showStatus(res.success, res.message + "\nRaw: " + res.rawBody.trim());
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    btnSave.setEnabled(true);
                    progressSave.setVisibility(View.GONE);
                    showStatus(false, "Network error: " + e.getMessage());
                });
            }
        });
    }

    private void showStatus(boolean ok, String text) {
        tvSaveStatus.setText(text);
        tvSaveStatus.setBackgroundColor(ContextCompat.getColor(this, ok ? R.color.success_bg : R.color.error_bg));
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, ok ? R.color.success_text : R.color.error_text));
        tvSaveStatus.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
