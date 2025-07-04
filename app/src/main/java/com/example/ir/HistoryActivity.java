package com.example.ir;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private ListView historyListView;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        historyListView = findViewById(R.id.historyListView);
        databaseHelper = new DatabaseHelper(this);

        List<DataRecord> records = databaseHelper.getAllData();  // Méthode à implémenter pour récupérer toutes les données

        List<String> displayList = new ArrayList<>();

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());

        for (DataRecord record : records) {
            String dateStr = sdf.format(new Date(record.getTimestamp()));
            displayList.add("Valeur : " + record.getData() + "  -  Date : " + dateStr);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, displayList);

        historyListView.setAdapter(adapter);
    }
}
