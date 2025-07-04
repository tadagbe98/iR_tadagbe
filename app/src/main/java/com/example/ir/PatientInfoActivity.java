package com.example.ir;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import com.google.android.material.button.MaterialButton;
import androidx.appcompat.app.AppCompatActivity;

public class PatientInfoActivity extends AppCompatActivity {

    private EditText nameEditText, ageEditText, genderEditText;
    private MaterialButton saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_info);

        nameEditText = findViewById(R.id.nameEditText);
        ageEditText = findViewById(R.id.ageEditText);
        genderEditText = findViewById(R.id.genderEditText);
        saveButton = findViewById(R.id.saveButton);

        saveButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString().trim();
            String age = ageEditText.getText().toString().trim();
            String gender = genderEditText.getText().toString().trim();

            if (name.isEmpty() || age.isEmpty() || gender.isEmpty()) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            // Optionnel : tu peux stocker les infos dans des extras
            Intent intent = new Intent(PatientInfoActivity.this, MainActivity.class);
            intent.putExtra("patient_name", name);
            intent.putExtra("patient_age", age);
            intent.putExtra("patient_gender", gender);
            startActivity(intent);
            finish();
        });
    }
}
