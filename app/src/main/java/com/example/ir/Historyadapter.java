package com.example.ir;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private List<DataRecord> records;
    private SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public HistoryAdapter(List<DataRecord> records) {
        this.records = records;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        DataRecord rec = records.get(position);

        h.tvNum.setText(String.valueOf(records.size() - position));
        h.tvDate.setText(sdf.format(new Date(rec.getTimestamp())));

        float spectro = rec.getSpectro();
        float electro = rec.getElectro();
        float fused   = rec.getFused();

        // Fallback: parser le champ data si les colonnes numeriques sont a 0
        if (spectro == 0f && electro == 0f) {
            String data = rec.getData();
            if (data != null && data.contains("|")) {
                try {
                    String[] parts = data.split("\\|");
                    spectro = Float.parseFloat(parts[0].replace("S:", "").trim());
                    electro = Float.parseFloat(parts[1].replace("E:", "").trim());
                    fused   = electro; // Nouvelle règle: basé sur l'électrochimie
                } catch (Exception ignored) {}
            }
        }

        h.tvSpectro.setText(String.format(Locale.getDefault(), "Spectro : %.1f uM", spectro));
        h.tvElectro.setText(String.format(Locale.getDefault(), "Electro : %.1f uM", electro));

        h.tvStatut.setText(ClinicalStandard.getStatus(fused));
        h.tvStatut.setTextColor(ClinicalStandard.getColor(fused));
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNum, tvDate, tvSpectro, tvElectro, tvStatut;

        public ViewHolder(@NonNull View v) {
            super(v);
            tvNum     = v.findViewById(R.id.tvNum);
            tvDate    = v.findViewById(R.id.tvDate);
            tvSpectro = v.findViewById(R.id.tvSpectro);
            tvElectro = v.findViewById(R.id.tvElectro);
            tvStatut  = v.findViewById(R.id.tvStatut);
        }
    }
}
