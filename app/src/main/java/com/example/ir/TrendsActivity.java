package com.example.ir;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TrendsActivity extends AppCompatActivity {

    private LineChart trendsChart;
    private TextView tvAvg, tvMax, tvMin, tvAlert;
    private List<DataRecord> records;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trends);

        getWindow().setStatusBarColor(ContextCompat.getColor(this, R.color.ir_bg));
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        findViewById(R.id.backBtn).setOnClickListener(v -> finish());
        
        trendsChart = findViewById(R.id.trendsChart);
        tvAvg = findViewById(R.id.tvAvgValue);
        tvMax = findViewById(R.id.tvMaxValue);
        tvMin = findViewById(R.id.tvMinValue);
        tvAlert = findViewById(R.id.tvAlertStatus);

        records = DatabaseHelper.getInstance(this).getAllData();
        
        initChart();
        updateStats();
    }

    private void initChart() {
        trendsChart.setDrawGridBackground(false);
        trendsChart.setDrawBorders(false);
        trendsChart.setTouchEnabled(true);
        trendsChart.getAxisRight().setEnabled(false);
        trendsChart.setExtraOffsets(10f, 15f, 10f, 10f);

        XAxis x = trendsChart.getXAxis();
        x.setDrawGridLines(false);
        x.setDrawAxisLine(true);
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setAxisMinimum(0f);
        x.setAxisMaximum(25f);
        x.setTextColor(0xFFAFA9EC);

        YAxis y = trendsChart.getAxisLeft();
        y.setAxisMinimum(0f);
        y.setDrawGridLines(true);
        y.setGridColor(0xFFEEEDFE);
        y.setTextColor(0xFFAFA9EC);

        Description d = new Description();
        d.setText("");
        trendsChart.setDescription(d);
        trendsChart.getLegend().setEnabled(false);

        if (records.isEmpty()) {
            trendsChart.setData(new LineData());
            trendsChart.invalidate();
            return;
        }

        List<Entry> entries = new ArrayList<>();
        for (int i = records.size() - 1; i >= 0; i--) {
            entries.add(new Entry(records.size() - 1 - i, records.get(i).getFused()));
        }

        LineDataSet dataSet = new LineDataSet(entries, "Score Rénal");
        dataSet.setColor(0xFF7F77DD);
        dataSet.setCircleColor(0xFF7F77DD);
        dataSet.setLineWidth(3f);
        dataSet.setCircleRadius(4f);
        dataSet.setCircleHoleRadius(2f);
        dataSet.setCircleHoleColor(Color.WHITE);
        dataSet.setDrawValues(false);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);

        trendsChart.setData(new LineData(dataSet));
        trendsChart.invalidate();
    }

    private void updateStats() {
        if (records.isEmpty()) {
            tvAvg.setText("--");
            tvMax.setText("--");
            tvMin.setText("--");
            tvAlert.setText("Aucune donnée enregistrée");
            return;
        }

        float sum = 0, max = Float.MIN_VALUE, min = Float.MAX_VALUE;
        for (DataRecord r : records) {
            float f = r.getFused();
            sum += f;
            if (f > max) max = f;
            if (f < min) min = f;
        }
        float avg = sum / records.size();

        tvAvg.setText(String.format(Locale.getDefault(), "%.1f", avg));
        tvMax.setText(String.format(Locale.getDefault(), "%.1f", max));
        tvMin.setText(String.format(Locale.getDefault(), "%.1f", min));

        tvAlert.setText(ClinicalStandard.getStatus(avg));
        tvAlert.setTextColor(ClinicalStandard.getColor(avg));
    }
}
