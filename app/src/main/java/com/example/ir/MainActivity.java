package com.example.ir;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int    PERMISSION_CODE = 1;
    private static final String ESP32_URL       = "http://192.168.4.1";
    private static final int    MESURE_INTERVAL = 5000;
    private static final int    MESURE_DUREE    = 120000;

    // Couleurs Lueur — violet et teal
    private static final int COLOR_SPECTRO = 0xFF7F77DD;
    private static final int COLOR_ELECTRO = 0xFF1D9E75;
    private static final int COLOR_TITLE   = 0xFF26215C;
    private static final int COLOR_MUTED   = 0xFFAFA9EC;

    private ProgressBar  progressBar;
    private TextView     tvStatus, tvScoreValue, tvScoreLabel, tvScoreBadge;
    private TextView     tvLastSpectro, tvLastElectro;
    private TextView     tvFused, tvAbsorbance, tvLdrRaw, tvWeRaw;
    private LineChart    realtimeChart;
    
    // Switch Intelligent: Arreter / Connexion
    private View      btnSwitch;
    private ImageView ivSwitchIcon;
    private TextView  tvSwitchLabel;

    private ArrayList<Entry> spectroEntries = new ArrayList<>();
    private ArrayList<Entry> electroEntries = new ArrayList<>();
    private LineDataSet spectroDS, electroDS;
    private LineData    lineData;
    private int         xIndex = 0;

    private final ArrayList<Float> spectroValues = new ArrayList<>();
    private final ArrayList<Float> electroValues = new ArrayList<>();

    private DatabaseHelper db;
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor    = Executors.newSingleThreadExecutor();
    private       Runnable        mesureRunnable, stopRunnable;
    private       boolean         isMeasuring = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Status bar claire
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.ir_bg));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        // Garder l'écran allumé pendant l'utilisation de l'app
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        demanderPermissions();
        db = DatabaseHelper.getInstance(this);
        initVues();
        initGraphique();
        initBoutons();
        
        // Mise à jour dynamique de l'en-tête (Date et Bonjour + Prénom)
        mettreAJourEntete();

        updateSwitchUI();
        appliquerAnimationsEntree();
    }

    private void appliquerAnimationsEntree() {
        Animation slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);

        findViewById(R.id.headerLayout).startAnimation(fadeIn);
        findViewById(R.id.cardScore).startAnimation(slideUp);
        findViewById(R.id.cardChart).startAnimation(slideUp);
        findViewById(R.id.gridActions).startAnimation(slideUp);
    }

    private void mettreAJourEntete() {
        // 1. Date dynamique
        TextView tvDate = findViewById(R.id.tvDate);
        String currentDate = new SimpleDateFormat("EEEE d MMMM", Locale.FRENCH).format(new Date());
        currentDate = currentDate.substring(0, 1).toUpperCase() + currentDate.substring(1);
        tvDate.setText(currentDate);

        // 2. Bonjour + Prénom dynamique
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        PatientRecord p = db.getPatient();
        if (p != null && p.getName() != null && !p.getName().isEmpty()) {
            // On extrait le premier mot (prénom) s'il y a un nom complet
            String firstName = p.getName().split(" ")[0];
            tvGreeting.setText(getString(R.string.welcome_greeting) + ", " + firstName);
            
            // Mise à jour des initiales dans l'avatar
            TextView tvAvatar = findViewById(R.id.tvAvatar);
            if (firstName.length() >= 2) {
                tvAvatar.setText(firstName.substring(0, 2).toUpperCase());
            } else if (firstName.length() == 1) {
                tvAvatar.setText(firstName.substring(0, 1).toUpperCase());
            }
        } else {
            tvGreeting.setText(getString(R.string.welcome_greeting));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        mettreAJourEntete(); // Rafraîchir si le nom a été changé
        if (!isMeasuring) updateSwitchUI();
    }

    private void initVues() {
        progressBar     = findViewById(R.id.progressBar);
        tvStatus        = findViewById(R.id.chatbotTextView);
        tvScoreValue    = findViewById(R.id.tvScoreValue);
        tvScoreLabel    = findViewById(R.id.tvScoreLabel);
        tvScoreBadge    = findViewById(R.id.tvScoreBadge);
        tvLastSpectro   = findViewById(R.id.tvLastSpectro);
        tvLastElectro   = findViewById(R.id.tvLastElectro);
        tvFused         = findViewById(R.id.tvFused);
        tvAbsorbance    = findViewById(R.id.tvAbsorbance);
        tvLdrRaw        = findViewById(R.id.tvLdrRaw);
        tvWeRaw         = findViewById(R.id.tvWeRaw);
        realtimeChart   = findViewById(R.id.realtimeChart);
        
        btnSwitch       = findViewById(R.id.stopButton);
        ivSwitchIcon    = findViewById(R.id.ivStop);
        tvSwitchLabel   = findViewById(R.id.tvStop);
    }

    private void updateSwitchUI() {
        if (isMeasuring) {
            ivSwitchIcon.setImageResource(R.drawable.ic_stop);
            tvSwitchLabel.setText(R.string.btn_arreter);
        } else {
            ivSwitchIcon.setImageResource(R.drawable.ic_wifi);
            tvSwitchLabel.setText(isConnectedToIR()
                    ? R.string.btn_connected : R.string.btn_connexion);
        }
    }

    private void initGraphique() {
        spectroEntries = new ArrayList<>();
        electroEntries = new ArrayList<>();

        spectroDS = new LineDataSet(spectroEntries, "Spectro");
        configurerDS(spectroDS, COLOR_SPECTRO);

        electroDS = new LineDataSet(electroEntries, "Electro");
        configurerDS(electroDS, COLOR_ELECTRO);

        LineData ld = new LineData(spectroDS, electroDS);
        ld.setDrawValues(false);

        realtimeChart.setData(ld);
        configurerChart();
        realtimeChart.invalidate();
    }

    private void configurerDS(LineDataSet ds, int color) {
        ds.setColor(color);
        ds.setLineWidth(2.5f);
        ds.setDrawCircles(true);
        ds.setCircleColor(color);
        ds.setCircleRadius(3.5f);
        ds.setCircleHoleRadius(1.5f);
        ds.setCircleHoleColor(Color.WHITE);
        ds.setDrawValues(false);
        ds.setDrawFilled(false);
        ds.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        ds.setDrawHighlightIndicators(false);
    }

    private void configurerChart() {
        realtimeChart.setDrawGridBackground(false);
        realtimeChart.setDrawBorders(false);
        realtimeChart.setTouchEnabled(true);
        realtimeChart.setDragEnabled(true);
        realtimeChart.setScaleEnabled(false);
        realtimeChart.getAxisRight().setEnabled(false);
        realtimeChart.setExtraOffsets(10f, 15f, 10f, 10f);

        XAxis x = realtimeChart.getXAxis();
        x.setDrawGridLines(false);
        x.setDrawAxisLine(true);
        x.setAxisLineColor(0xFFEEEDFE);
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(COLOR_MUTED);
        x.setTextSize(10f);
        x.setAxisMinimum(0f);
        x.setAxisMaximum(25f); 
        x.setGranularity(5f);

        YAxis y = realtimeChart.getAxisLeft();
        y.setAxisMinimum(0f);
        y.setDrawGridLines(true);
        y.setGridColor(0xFFEEEDFE);
        y.setGridLineWidth(1f);
        y.setDrawAxisLine(false);
        y.setLabelCount(6, true);
        y.setTextColor(COLOR_MUTED);
        y.setTextSize(10f);

        Description desc = new Description();
        desc.setText("");
        realtimeChart.setDescription(desc);
        realtimeChart.getLegend().setEnabled(false);
    }

    private void initBoutons() {
        View btnMesurer     = findViewById(R.id.calibrateButton);
        View btnCalibrer    = findViewById(R.id.connectButton);
        View btnCalibration = findViewById(R.id.calibrationButton);
        View btnNavMid      = findViewById(R.id.resetChartButton);
        View btnHisto       = findViewById(R.id.historyButton);
        View tvHistLink     = findViewById(R.id.historyLink);
        View tvSeeAllTrends = findViewById(R.id.seeAllTrends);
        View navTrends      = findViewById(R.id.navTrends);
        View navProfile     = findViewById(R.id.navProfile);

        btnMesurer.setOnClickListener(v  -> animer(v, this::lancerMesure));
        btnSwitch.setOnClickListener(v   -> animer(v, () -> {
            if (isMeasuring) arreterMesure();
            else startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
        }));
        btnCalibrer.setOnClickListener(v    -> animer(v, this::calibrer));
        btnCalibration.setOnClickListener(v -> animer(v, this::lancerCalibrationSysteme));
        
        btnNavMid.setOnClickListener(v -> {
            v.animate().rotationBy(360f).scaleX(0.8f).scaleY(0.8f).setDuration(300)
                    .withEndAction(() -> {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(200).start();
                        reinitialiserAffichage();
                    }).start();
        });

        btnHisto.setOnClickListener(v       -> animer(v,
                () -> startActivity(new Intent(this, HistoryActivity.class))));
        if (tvHistLink  != null) tvHistLink.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        if (tvSeeAllTrends != null) tvSeeAllTrends.setOnClickListener(v ->
                startActivity(new Intent(this, TrendsActivity.class)));
        if (navTrends   != null) navTrends.setOnClickListener(v  -> animer(v,
                () -> startActivity(new Intent(this, TrendsActivity.class))));
        if (navProfile  != null) navProfile.setOnClickListener(v -> animer(v,
                () -> startActivity(new Intent(this, ProfileActivity.class))));
    }

    private void lancerMesure() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au WiFi iR", Toast.LENGTH_SHORT).show();
            updateSwitchUI();
            return;
        }
        if (isMeasuring) return;

        reinitialiserGraphiquesSeuls();

        isMeasuring = true;
        updateSwitchUI();
        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(getString(R.string.measuring_status));
        envoyerCommande("/startBlink");

        mesureRunnable = new Runnable() {
            @Override public void run() {
                faireMesure();
                if (isMeasuring) mainHandler.postDelayed(this, MESURE_INTERVAL);
            }
        };
        mainHandler.postDelayed(mesureRunnable, 1000);

        stopRunnable = this::terminerMesure;
        mainHandler.postDelayed(stopRunnable, MESURE_DUREE);
    }

    private void arreterMesure() {
        if (!isMeasuring) return;
        mainHandler.removeCallbacks(mesureRunnable);
        mainHandler.removeCallbacks(stopRunnable);
        envoyerCommande("/stopBlink");
        isMeasuring = false;
        updateSwitchUI();
        progressBar.setVisibility(View.GONE);
        tvStatus.setText(getString(R.string.connect_wifi));
    }

    private void terminerMesure() {
        mainHandler.removeCallbacks(mesureRunnable);
        envoyerCommande("/stopBlink");
        isMeasuring = false;
        updateSwitchUI();
        progressBar.setVisibility(View.GONE);
        afficherDialogFinal();
    }

    private void calibrer() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au WiFi iR", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Calibration blanc...", Toast.LENGTH_SHORT).show();
        envoyerCommande("/calibrer");
    }

    private void lancerCalibrationSysteme() {
        if (!isConnectedToIR()) {
            Toast.makeText(this, "Connectez-vous au WiFi iR", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Calibration systeme...", Toast.LENGTH_SHORT).show();
        envoyerCommande("/calibration_systeme");
    }

    private void faireMesure() {
        executor.execute(() -> {
            String jsonStr = null;
            try {
                HttpURLConnection conn = (HttpURLConnection)
                        new URL(ESP32_URL + "/mesure").openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                BufferedReader r = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));
                jsonStr = r.readLine();
                r.close();
                conn.disconnect();
            } catch (Exception e) {
                mainHandler.post(() -> tvStatus.setText("Erreur : " + e.getMessage()));
                return;
            }

            if (jsonStr == null || jsonStr.isEmpty()) return;

            try {
                JSONObject obj   = new JSONObject(jsonStr);
                float spectro    = (float) obj.getDouble("spectro");
                float electro    = (float) obj.getDouble("electro");
                float fused      = electro;
                float absorbance = obj.has("absorbance")
                        ? (float) obj.getDouble("absorbance") : 0f;
                int ldrRaw = obj.has("ldr_raw") ? obj.getInt("ldr_raw") : 0;
                int weRaw  = obj.has("we_raw")  ? obj.getInt("we_raw")  : 0;

                db.insertMesure(spectro, electro, fused, ldrRaw, weRaw);
                spectroValues.add(spectro);
                electroValues.add(electro);

                mainHandler.post(() ->
                        mettreAJourUI(spectro, electro, fused, absorbance, ldrRaw, weRaw));

            } catch (Exception e) {
                mainHandler.post(() -> tvStatus.setText("JSON : " + e.getMessage()));
            }
        });
    }

    private void mettreAJourUI(float spectro, float electro, float fused,
                               float absorbance, int ldrRaw, int weRaw) {

        // Score
        tvScoreValue.setText(String.format(Locale.getDefault(), "%.0f", fused));
        tvScoreLabel.setText(ClinicalStandard.getStatus(fused));
        int textCol = ClinicalStandard.getColor(fused);
        
        int bgBadge;
        if (fused >= 250f) bgBadge = R.drawable.bg_badge_ok;
        else if (fused >= 100f) bgBadge = R.drawable.bg_badge_warn;
        else bgBadge = R.drawable.bg_badge_danger;

        tvScoreBadge.setBackgroundResource(bgBadge);
        tvScoreBadge.setTextColor(textCol);
        tvScoreLabel.setTextColor(textCol);

        // Valeurs texte
        tvLastSpectro.setText(String.format(Locale.getDefault(), "%.1f uM", spectro));
        tvLastElectro.setText(String.format(Locale.getDefault(), "%.1f uM", electro));
        tvLastSpectro.setTextColor(ClinicalStandard.getColor(spectro));
        tvLastElectro.setTextColor(ClinicalStandard.getColor(electro));
        tvFused.setText(String.format(Locale.getDefault(), "%.0f", fused));
        tvAbsorbance.setText(String.format(Locale.getDefault(), "%.4f", absorbance));
        tvLdrRaw.setText(String.valueOf(ldrRaw));
        tvWeRaw.setText(String.valueOf(weRaw));
        tvStatus.setText(String.format(Locale.getDefault(),
                "Mesure %d  Score %.0f uM", xIndex + 1, fused));

        spectroEntries.add(new Entry(xIndex, spectro));
        electroEntries.add(new Entry(xIndex, electro));

        if (realtimeChart.getData() != null) {
            spectroDS.notifyDataSetChanged();
            electroDS.notifyDataSetChanged();
            realtimeChart.getData().notifyDataChanged();
            realtimeChart.notifyDataSetChanged();
            
            float currentMax = Math.max(spectro, electro);
            if (currentMax > realtimeChart.getAxisLeft().getAxisMaximum() * 0.9f) {
                realtimeChart.getAxisLeft().setAxisMaximum(currentMax * 1.2f);
            }

            realtimeChart.invalidate();
        }

        xIndex++;
    }

    private void reinitialiserGraphiquesSeuls() {
        xIndex = 0;
        spectroValues.clear();
        electroValues.clear();

        spectroEntries = new ArrayList<>();
        electroEntries = new ArrayList<>();
        spectroDS = new LineDataSet(spectroEntries, "Spectro");
        configurerDS(spectroDS, COLOR_SPECTRO);
        electroDS = new LineDataSet(electroEntries, "Electro");
        configurerDS(electroDS, COLOR_ELECTRO);

        LineData ld = new LineData(spectroDS, electroDS);
        ld.setDrawValues(false);
        realtimeChart.setData(ld);

        realtimeChart.fitScreen();
        configurerChart();
        realtimeChart.invalidate();
    }

    private void reinitialiserAffichage() {
        if (isMeasuring) arreterMesure();
        db.deleteAll(); 
        envoyerCommande("/reset");
        reinitialiserGraphiquesSeuls();
        tvScoreValue.setText("--");
        tvScoreLabel.setText(getString(R.string.score_normal));
        tvScoreBadge.setText("--");
        tvLastSpectro.setText("-- uM");
        tvLastElectro.setText("-- uM");
        tvFused.setText("--");
        tvAbsorbance.setText("--");
        tvLdrRaw.setText("--");
        tvWeRaw.setText("--");
        tvStatus.setText(getString(R.string.connect_wifi));
        updateSwitchUI();
        Toast.makeText(this, "Reinitialise", Toast.LENGTH_SHORT).show();
    }

    private void afficherDialogFinal() {
        float moyE = moyenne(electroValues);
        float finalScore = moyE; 
        String msg = String.format(Locale.getDefault(),
                "Mesure terminée (2 min)\n\nScore : %.1f uM\nStatut : %s\n\nAction conseillée : %s",
                finalScore, ClinicalStandard.getStatus(finalScore), ClinicalStandard.getAction(finalScore));
        runOnUiThread(() -> new AlertDialog.Builder(this)
                .setTitle("Résultat du dépistage")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .setNegativeButton("Historique",
                        (d, w) -> startActivity(new Intent(this, HistoryActivity.class)))
                .show());
    }

    private float moyenne(ArrayList<Float> v) {
        if (v.isEmpty()) return 0f;
        float s = 0f;
        for (float x : v) s += x;
        return s / v.size();
    }

    private void envoyerCommande(String route) {
        executor.execute(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection)
                        new URL(ESP32_URL + route).openConnection();
                c.setRequestMethod("GET");
                c.setConnectTimeout(3000);
                c.setReadTimeout(3000);
                c.getInputStream().close();
                c.disconnect();
            } catch (Exception ignored) {}
        });
    }

    private void animer(View v, Runnable a) {
        v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(80)
                .withEndAction(() -> v.animate()
                        .scaleX(1f).scaleY(1f).setDuration(80)
                        .withEndAction(a).start()).start();
    }

    private boolean isConnectedToIR() {
        WifiManager wm = (WifiManager)
                getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wm == null) return false;
        WifiInfo info = wm.getConnectionInfo();
        if (info == null || info.getSSID() == null) return false;
        return info.getSSID().replace("\"", "").equals("iR");
    }

    private void demanderPermissions() {
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_WIFI_STATE
            }, PERMISSION_CODE);
    }

    @Override public void onRequestPermissionsResult(int c,
                                                     @NonNull String[] p, @NonNull int[] r) {
        super.onRequestPermissionsResult(c, p, r);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
        mainHandler.removeCallbacksAndMessages(null);
    }
}
