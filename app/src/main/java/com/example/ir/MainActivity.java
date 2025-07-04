package com.example.ir;

import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1;

    private ProgressBar progressBar;
    private TextView resultTextView;
    private LineChart lineChart;
    private DatabaseHelper databaseHelper;
    private LineData lineData;
    private LineDataSet dataSet;
    private int xIndex = 0;

    private final String ESP32_BASE_URL = "http://192.168.4.1";

    private final Handler calibrationHandler = new Handler();
    private Runnable calibrationEndRunnable;
    private Handler liveMeasureHandler = new Handler();
    private Runnable liveMeasureRunnable;

    private boolean isMeasuring = false; // Indique si mesure en cours

    // Liste pour stocker les mesures pendant la session
    private final ArrayList<Float> mesureValues = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Demande de permissions à l'exécution
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(android.Manifest.permission.ACCESS_WIFI_STATE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_WIFI_STATE
            }, PERMISSION_REQUEST_CODE);
        }

        progressBar = findViewById(R.id.progressBar);
        resultTextView = findViewById(R.id.resultTextView);
        lineChart = findViewById(R.id.ldrChart);
        databaseHelper = new DatabaseHelper(this);

        // Setup graphique
        dataSet = new LineDataSet(new ArrayList<>(), "Mesures Créatinine");
        dataSet.setColor(Color.BLUE);
        dataSet.setCircleColor(Color.RED);
        dataSet.setValueTextSize(10f);
        dataSet.setDrawFilled(true);
        lineData = new LineData(dataSet);
        lineChart.setData(lineData);
        Description desc = new Description();
        desc.setText("Créatinine mg/dL");
        lineChart.setDescription(desc);
        lineChart.invalidate();

        LinearLayout calibrateButton = findViewById(R.id.calibrateButton);
        LinearLayout connectButton = findViewById(R.id.connectButton);
        LinearLayout resetChartButton = findViewById(R.id.resetChartButton);
        LinearLayout historyButton = findViewById(R.id.historyButton);

        connectButton.setOnClickListener(v -> animateButton(v, () -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS))));

        calibrateButton.setOnClickListener(v -> animateButton(v, this::lancerCalibration));

        resetChartButton.setOnClickListener(v -> animateButton(v, () -> {
            resetResultat();
            if (isMeasuring) {
                liveMeasureHandler.removeCallbacks(liveMeasureRunnable);
                calibrationHandler.removeCallbacks(calibrationEndRunnable);
                isMeasuring = false;
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Mesure arrêtée", Toast.LENGTH_SHORT).show();
            }
        }));

        historyButton.setOnClickListener(v -> animateButton(v, this::lireValeurLDR));
    }

    private void animateButton(View view, Runnable action) {
        view.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction(() -> {
            view.animate().scaleX(1f).scaleY(1f).setDuration(100).withEndAction(action).start();
        }).start();
    }

    private void lancerCalibration() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au Wi-Fi iR", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isMeasuring) {
            Toast.makeText(this, "Mesure déjà en cours", Toast.LENGTH_SHORT).show();
            return;
        }

        isMeasuring = true;
        mesureValues.clear(); // Nettoyer les anciennes mesures
        xIndex = 0;           // Réinitialiser l'index du graphique
        progressBar.setVisibility(View.VISIBLE);
        resultTextView.setText("Mesure en cours...");
        resultTextView.setTextColor(Color.BLACK);

        // Demander au ESP32 de démarrer clignotement LED
        new Thread(() -> {
            try {
                URL url = new URL(ESP32_BASE_URL + "/startBlink");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.getInputStream().close();
                conn.disconnect();
            } catch (Exception ignored) {}
        }).start();

        // Lancer la collecte des mesures toutes les 5 secondes
        liveMeasureRunnable = new Runnable() {
            @Override
            public void run() {
                lireValeurLDR();
                liveMeasureHandler.postDelayed(this, 5000);
            }
        };
        liveMeasureHandler.post(liveMeasureRunnable);

        // Fin de la mesure au bout de 2 minutes
        calibrationEndRunnable = () -> {
            isMeasuring = false;
            progressBar.setVisibility(View.GONE);
            resultTextView.setText("Mesure terminée !");
            Toast.makeText(MainActivity.this, "Mesure terminée !", Toast.LENGTH_LONG).show();

            liveMeasureHandler.removeCallbacks(liveMeasureRunnable);

            // Demander au ESP32 d'arrêter clignotement LED
            new Thread(() -> {
                try {
                    URL url = new URL(ESP32_BASE_URL + "/stopBlink");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.getInputStream().close();
                    conn.disconnect();
                } catch (Exception ignored) {}
            }).start();

            // Afficher la popup finale avec interprétation basée sur la moyenne
            showResultDialog();
        };
        calibrationHandler.postDelayed(calibrationEndRunnable, 120000);
    }

    private void lireValeurLDR() {
        new Thread(() -> {
            String result;
            try {
                URL url = new URL(ESP32_BASE_URL + "/ldr");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                result = reader.readLine();
                reader.close();
                conn.disconnect();
            } catch (Exception e) {
                result = "Erreur : " + e.getMessage();
            }

            String finalResult = result;
            runOnUiThread(() -> {
                // Ne pas cacher la progress bar ici (sinon elle disparaît trop tôt)
                resultTextView.setText("Valeur LDR : " + finalResult);

                ContentValues values = new ContentValues();
                values.put("data", finalResult);
                values.put("timestamp", System.currentTimeMillis());
                databaseHelper.insertData(values);

                try {
                    float ldrValue = Float.parseFloat(finalResult);
                    mesureValues.add(ldrValue);  // Stockage pour calcul de moyenne

                    String interpretation;
                    if (ldrValue < 200) {
                        interpretation = "⚠️ Suspicion d'insuffisance rénale sévère. Veuillez consulter un médecin !";
                        resultTextView.setTextColor(Color.RED);
                    } else if (ldrValue < 1000) {
                        interpretation = "⚠️ Créatinine élevée. Suivi recommandé. Veuillez consulter un médecin !";
                        resultTextView.setTextColor(Color.parseColor("#FFA500"));
                    } else {
                        interpretation = "✅ Valeur normale.";
                        resultTextView.setTextColor(Color.BLUE);
                    }
                    resultTextView.append("\n" + interpretation);

                    dataSet.addEntry(new Entry(xIndex++, ldrValue));
                    lineData.notifyDataChanged();
                    lineChart.notifyDataSetChanged();
                    lineChart.invalidate();
                } catch (NumberFormatException ignored) {}
            });
        }).start();
    }

    private void resetResultat() {
        resultTextView.setText("Créatinine : 0.00 mg/dL");
        resultTextView.setTextColor(Color.BLACK);
        dataSet.clear();
        lineChart.invalidate();
        Toast.makeText(this, "Résultat réinitialisé", Toast.LENGTH_SHORT).show();
    }

    private float calculerMoyenne() {
        if (mesureValues.isEmpty()) return -1f;
        float somme = 0f;
        for (float val : mesureValues) {
            somme += val;
        }
        return somme / mesureValues.size();
    }

    private void showResultDialog() {
        float moyenne = calculerMoyenne();
        String interpretation;

        if (moyenne < 0) {
            interpretation = "Aucune donnée mesurée.";
        } else if (moyenne < 200) {
            interpretation = "⚠️ Suspicion d'insuffisance rénale sévère. Veuillez consulter un médecin !";
        } else if (moyenne < 1000) {
            interpretation = "⚠️ Créatinine élevée. Suivi recommandé. Veuillez consulter un médecin !";
        } else {
            interpretation = "✅ Valeur normale.";
        }

        new AlertDialog.Builder(this)
                .setTitle("Mesure terminée")
                .setMessage("Les mesures sur 2 minutes sont terminées.\n\nValeur moyenne : " + moyenne +
                        "\nInterprétation finale :\n" + interpretation)
                .setPositiveButton("OK", null)
                .show();

        // Nettoyage pour la prochaine session
        mesureValues.clear();
        xIndex = 0;
        dataSet.clear();
        lineChart.invalidate();
    }

    private boolean isConnectedToIR() {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiManager != null) {
            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
            if (wifiInfo != null && wifiInfo.getSSID() != null) {
                String ssid = wifiInfo.getSSID().replace("\"", "");
                return ssid.equals("iR");
            }
        }
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "Permissions refusées. Certaines fonctions ne marcheront pas.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
