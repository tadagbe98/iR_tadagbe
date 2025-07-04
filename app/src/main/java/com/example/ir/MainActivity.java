package com.example.ir;

import android.content.ContentValues;
import android.content.Intent;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextView resultTextView;
    private DatabaseHelper databaseHelper;

    private final String ESP32_BASE_URL = "http://192.168.4.1";

    // Handler pour gérer la fin différée de la calibration
    private final Handler calibrationHandler = new Handler();
    private Runnable calibrationEndRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        progressBar = findViewById(R.id.progressBar);
        resultTextView = findViewById(R.id.resultTextView);
        databaseHelper = new DatabaseHelper(this);

        ImageView calibrateButton = findViewById(R.id.calibrateButton);
        ImageView connectButton = findViewById(R.id.connectButton);
        ImageView resetChartButton = findViewById(R.id.resetChartButton);

        connectButton.setOnClickListener(v -> {
            animateButton(v, () -> {
                Intent intent = new Intent(Settings.ACTION_WIFI_SETTINGS);
                startActivity(intent);
            });
        });

        calibrateButton.setOnClickListener(v -> {
            animateButton(v, this::lancerCalibration);
        });

        resetChartButton.setOnClickListener(v -> {
            animateButton(v, () -> {
                resetResultat();
                if (calibrationEndRunnable != null) {
                    calibrationHandler.removeCallbacks(calibrationEndRunnable);
                    calibrationEndRunnable = null;
                }
            });
        });
    }

    /**
     * Animation zoom au clic, puis exécution de l'action passée en paramètre.
     */
    private void animateButton(View view, Runnable action) {
        view.animate()
                .scaleX(0.9f)
                .scaleY(0.9f)
                .setDuration(100)
                .withEndAction(() -> {
                    view.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .withEndAction(action)
                            .start();
                }).start();
    }

    private void lancerCalibration() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au Wi-Fi iR", Toast.LENGTH_SHORT).show();
            return;
        }

        if (calibrationEndRunnable != null) {
            calibrationHandler.removeCallbacks(calibrationEndRunnable);
        }

        progressBar.setVisibility(ProgressBar.VISIBLE);
        resultTextView.setText("Calibration en cours...");

        new Thread(() -> {
            String result;
            try {
                URL url = new URL(ESP32_BASE_URL + "/calibrate");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                result = reader.readLine();  // Exemple : "Calibration started"
                reader.close();

            } catch (Exception e) {
                result = "Erreur : " + e.getMessage();
            }

            String finalResult = result;
            runOnUiThread(() -> {
                resultTextView.setText(finalResult);
                Toast.makeText(this, finalResult, Toast.LENGTH_SHORT).show();

                calibrationEndRunnable = () -> {
                    progressBar.setVisibility(ProgressBar.GONE);
                    resultTextView.setText("Calibration terminée !");
                    Toast.makeText(this, "Calibration terminée !", Toast.LENGTH_LONG).show();
                    calibrationEndRunnable = null;
                };
                calibrationHandler.postDelayed(calibrationEndRunnable, 120000);
            });
        }).start();
    }

    private void lireValeurLDR() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au Wi-Fi iR", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(ProgressBar.VISIBLE);
        resultTextView.setText("Lecture en cours...");

        new Thread(() -> {
            String result;
            try {
                URL url = new URL(ESP32_BASE_URL + "/ldr");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                result = reader.readLine();
                reader.close();

            } catch (Exception e) {
                result = "Erreur : " + e.getMessage();
            }

            String finalResult = result;

            runOnUiThread(() -> {
                progressBar.setVisibility(ProgressBar.GONE);
                resultTextView.setText("Valeur LDR : " + finalResult);

                ContentValues values = new ContentValues();
                values.put("data", finalResult);
                values.put("timestamp", System.currentTimeMillis());
                databaseHelper.insertData(values);

                new AlertDialog.Builder(this)
                        .setTitle("Valeur reçue")
                        .setMessage("Lecture LDR : " + finalResult)
                        .setPositiveButton("OK", null)
                        .show();
            });
        }).start();
    }

    private void resetResultat() {
        progressBar.setVisibility(ProgressBar.GONE);
        resultTextView.setText("Créatinine : 0.00 mg/dL");
        Toast.makeText(this, "Résultat réinitialisé", Toast.LENGTH_SHORT).show();
    }

    private boolean isConnectedToIR() {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            String ssid = wifiInfo.getSSID();
            if (ssid != null) {
                ssid = ssid.replace("\"", "");
                return ssid.equals("iR");
            }
        }
        return false;
    }
}
