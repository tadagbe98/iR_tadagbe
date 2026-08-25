package com.example.ir;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView    historyRecyclerView;
    private TextView        emptyView;
    private ImageButton     exportPdfBtn;
    private List<DataRecord> records;
    private PatientRecord   patient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.ir_primary_dark));

        historyRecyclerView = findViewById(R.id.historyRecyclerView);
        emptyView           = findViewById(R.id.emptyView);
        exportPdfBtn        = findViewById(R.id.exportPdfBtn);

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        records = db.getAllData();
        patient = db.getPatient();

        if (records.isEmpty()) {
            historyRecyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            historyRecyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
            historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
            historyRecyclerView.setAdapter(new HistoryAdapter(records));
        }

        exportPdfBtn.setOnClickListener(v -> PdfExporter.export(this, records, patient));
    }
}
