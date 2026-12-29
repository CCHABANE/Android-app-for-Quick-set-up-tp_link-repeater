package com.yahia.repeatercontrol;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText etBaseUrl;
    private TextInputEditText etPassword;
    private MaterialButton btnSignIn;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etBaseUrl = findViewById(R.id.etBaseUrl);
        etPassword = findViewById(R.id.etPassword);
        btnSignIn = findViewById(R.id.btnSignIn);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);

        btnSignIn.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String url = etBaseUrl.getText() != null ? etBaseUrl.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (url.isEmpty() || password.isEmpty()) {
            showError("Enter both extender URL/IP and admin password.");
            return;
        }

        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
            etBaseUrl.setText(url);
        }

        setLoading(true);
        String finalUrl = url;

        executor.execute(() -> {
            try {
                RepeaterClient.Result result = RepeaterClient.getInstance().login(finalUrl, password);
                runOnUiThread(() -> {
                    setLoading(false);
                    if (result.success) {
                        tvStatus.setVisibility(View.GONE);
                        startActivity(new Intent(MainActivity.this, WirelessSettingsActivity.class));
                    } else {
                        showError(result.message + "\n\nRaw response:\n" + result.rawBody);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Network error: " + e.getMessage());
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String msg) {
        tvStatus.setText(msg);
        tvStatus.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
