package com.example.ir;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.util.List;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.ir_bg));
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        PatientRecord p = db.getPatient();
        List<DataRecord> records = db.getAllData();

        if (p != null) {
            ((TextView) findViewById(R.id.tvName)).setText(p.getName());
            ((TextView) findViewById(R.id.tvAgeGender)).setText(String.format(Locale.getDefault(), "%s ans • %s", p.getAge(), p.getGender()));
        }

        if (!records.isEmpty()) {
            float lastFused = records.get(0).getFused();
            ((TextView) findViewById(R.id.tvLastScore)).setText(String.format(Locale.getDefault(), "%.0f uM", lastFused));
            
            ((TextView) findViewById(R.id.tvStatus)).setText(ClinicalStandard.getStatus(lastFused));
            ((TextView) findViewById(R.id.tvStatus)).setTextColor(ClinicalStandard.getColor(lastFused));
        }

        findViewById(R.id.btnExportProfile).setOnClickListener(v -> {
            PdfExporter.export(this, records, p);
        });
    }
}
