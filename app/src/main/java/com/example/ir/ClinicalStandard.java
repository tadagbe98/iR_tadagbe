package com.example.ir;

import android.graphics.Color;

public class ClinicalStandard {
    
    public static final int COLOR_OK     = 0xFF085041; // Vert
    public static final int COLOR_WARN   = 0xFFFFC107; // Jaune (Standard Amber)
    public static final int COLOR_ALERT  = 0xFFFF9800; // Orange
    public static final int COLOR_DANGER = 0xFF791F1F; // Rouge

    public static String getStatus(float score) {
        if (score >= 250f) return "Valeur normale";
        if (score >= 100f) return "À surveiller";
        if (score >= 20f)  return "Alerte";
        return "Suspicion IRC";
    }

    public static int getColor(float score) {
        if (score >= 250f) return COLOR_OK;
        if (score >= 100f) return COLOR_WARN;
        if (score >= 20f)  return COLOR_ALERT;
        return COLOR_DANGER;
    }

    public static String getAction(float score) {
        if (score >= 250f) return "Aucune action requise.";
        if (score >= 100f) return "Refaire un test dans 7 jours.";
        if (score >= 20f)  return "Consulter un médecin pour avis.";
        return "CONSULTATION URGENTE REQUISE.";
    }
}
