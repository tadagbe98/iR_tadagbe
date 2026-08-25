package com.example.ir;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Environment;
import android.view.View;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PdfExporter {

    public static void export(Activity activity, List<DataRecord> records, PatientRecord patient) {
        if (records.isEmpty()) {
            Toast.makeText(activity, "Aucune donnée à exporter", Toast.LENGTH_SHORT).show();
            return;
        }

        PdfDocument pdf = new PdfDocument();
        final int PAGE_W = 595;
        final int PAGE_H = 842;
        final int MARGIN = 40;
        final int LINE_H = 22;

        Paint pHeader = new Paint();
        pHeader.setColor(Color.WHITE);
        pHeader.setTextSize(11f);
        pHeader.setFakeBoldText(true);
        pHeader.setAntiAlias(true);

        Paint pTitle = new Paint();
        pTitle.setColor(Color.parseColor("#003D6B"));
        pTitle.setTextSize(16f);
        pTitle.setFakeBoldText(true);
        pTitle.setAntiAlias(true);

        Paint pLabel = new Paint();
        pLabel.setColor(Color.parseColor("#555555"));
        pLabel.setTextSize(10f);
        pLabel.setFakeBoldText(true);
        pLabel.setAntiAlias(true);

        Paint pValue = new Paint();
        pValue.setColor(Color.BLACK);
        pValue.setTextSize(10f);
        pValue.setAntiAlias(true);

        Paint pRow = new Paint();
        pRow.setColor(Color.parseColor("#1A1A1A"));
        pRow.setTextSize(10f);
        pRow.setAntiAlias(true);

        Paint pBgBlue = new Paint();
        pBgBlue.setColor(Color.parseColor("#003D6B"));
        pBgBlue.setStyle(Paint.Style.FILL);

        Paint pBgAlt = new Paint();
        pBgAlt.setColor(Color.parseColor("#EEF5FF"));
        pBgAlt.setStyle(Paint.Style.FILL);

        Paint pLine = new Paint();
        pLine.setColor(Color.parseColor("#CCCCCC"));
        pLine.setStrokeWidth(0.5f);

        Paint pPage = new Paint();
        pPage.setColor(Color.parseColor("#888888"));
        pPage.setTextSize(9f);
        pPage.setAntiAlias(true);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        String dateGen = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());

        int totalRows = records.size();
        int infoSpace = 100;
        int rowsPerPage = (PAGE_H - MARGIN * 2 - infoSpace - 80) / LINE_H;
        if (rowsPerPage < 1) rowsPerPage = 1;
        int totalPages = (int) Math.ceil((double) totalRows / rowsPerPage);

        for (int page = 0; page < totalPages; page++) {
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, page + 1).create();
            PdfDocument.Page pdfPage = pdf.startPage(pageInfo);
            Canvas canvas = pdfPage.getCanvas();

            canvas.drawRect(0, 0, PAGE_W, 50, pBgBlue);
            canvas.drawText("Dispositif iR - Historique des mesures", MARGIN, 32, pHeader);
            canvas.drawText("Généré le " + dateGen, PAGE_W - 180f, 32, pHeader);

            int currentY = 75;
            canvas.drawText("Rapport de mesures créatinine", MARGIN, currentY, pTitle);
            currentY += 25;

            if (patient != null) {
                canvas.drawText("Patient : ", MARGIN, currentY, pLabel);
                canvas.drawText(patient.getName(), MARGIN + 50, currentY, pValue);
                canvas.drawText("Age : ", MARGIN + 200, currentY, pLabel);
                canvas.drawText(patient.getAge() + " ans", MARGIN + 235, currentY, pValue);
                canvas.drawText("Sexe : ", MARGIN + 350, currentY, pLabel);
                canvas.drawText(patient.getGender(), MARGIN + 390, currentY, pValue);
                currentY += 20;
            }

            canvas.drawLine(MARGIN, currentY - 10, PAGE_W - MARGIN, currentY - 10, pLine);
            currentY += 15;

            int tY = currentY;
            canvas.drawRect(MARGIN, tY, PAGE_W - MARGIN, tY + LINE_H + 4, pBgBlue);
            canvas.drawText("#", MARGIN + 4, tY + LINE_H - 2, pHeader);
            canvas.drawText("Date/Heure", MARGIN + 25, tY + LINE_H - 2, pHeader);
            canvas.drawText("Spectro (uM)", MARGIN + 180, tY + LINE_H - 2, pHeader);
            canvas.drawText("Electro (uM)", MARGIN + 310, tY + LINE_H - 2, pHeader);
            canvas.drawText("Statut", MARGIN + 430, tY + LINE_H - 2, pHeader);

            int startIdx = page * rowsPerPage;
            int endIdx = Math.min(startIdx + rowsPerPage, totalRows);
            int rowY = tY + LINE_H + 4;

            for (int i = startIdx; i < endIdx; i++) {
                DataRecord rec = records.get(i);
                String dateStr = sdf.format(new Date(rec.getTimestamp()));
                String spectroStr = String.format(Locale.getDefault(), "%.1f", rec.getSpectro());
                String electroStr = String.format(Locale.getDefault(), "%.1f", rec.getElectro());
                String statut = rec.getFused() < 50f ? "IRC" : rec.getFused() < 200f ? "Elevé" : "Normal";

                if (i % 2 == 0) {
                    canvas.drawRect(MARGIN, rowY, PAGE_W - MARGIN, rowY + LINE_H, pBgAlt);
                }
                canvas.drawText(String.valueOf(i + 1), MARGIN + 4, rowY + LINE_H - 5, pRow);
                canvas.drawText(dateStr, MARGIN + 25, rowY + LINE_H - 5, pRow);
                canvas.drawText(spectroStr, MARGIN + 180, rowY + LINE_H - 5, pRow);
                canvas.drawText(electroStr, MARGIN + 310, rowY + LINE_H - 5, pRow);
                canvas.drawText(statut, MARGIN + 430, rowY + LINE_H - 5, pRow);

                canvas.drawLine(MARGIN, rowY + LINE_H, PAGE_W - MARGIN, rowY + LINE_H, pLine);
                rowY += LINE_H;
            }

            canvas.drawText("Page " + (page + 1) + " / " + totalPages, PAGE_W / 2f - 25, PAGE_H - 20, pPage);
            pdf.finishPage(pdfPage);
        }

        try {
            File dir = new File(activity.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "iR");
            if (!dir.exists() && !dir.mkdirs()) {
                Toast.makeText(activity, "Impossible de créer le dossier", Toast.LENGTH_LONG).show();
                pdf.close();
                return;
            }

            String fileName = "iR_Rapport_" + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(new Date()) + ".pdf";
            File file = new File(dir, fileName);
            pdf.writeTo(new FileOutputStream(file));
            pdf.close();

            Snackbar.make(activity.findViewById(android.R.id.content), "Rapport PDF généré", Snackbar.LENGTH_LONG)
                    .setAction("OUVRIR", v -> {
                        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", file);
                        Intent intent = new Intent(Intent.ACTION_VIEW);
                        intent.setDataAndType(uri, "application/pdf");
                        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        activity.startActivity(intent);
                    }).show();
        } catch (Exception e) {
            pdf.close();
            Toast.makeText(activity, "Erreur export : " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
