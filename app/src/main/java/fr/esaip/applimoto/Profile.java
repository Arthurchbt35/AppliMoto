package fr.esaip.applimoto;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class Profile extends AppCompatActivity {

    private TextView tvUserEmail;
    private EditText etPseudo;
    private Spinner spinnerRider, spinnerTeam;
    private SharedPreferences prefs;

    private final String[] riders = {
            "Aucun", "Marc Márquez", "Jorge Martín", "Marco Bezzecchi", "Pedro Acosta",
            "Ai Ogura", "Fabio Di Giannantonio", "Raúl Fernández", "Álex Márquez",
            "Francesco Bagnaia", "Enea Bastianini", "Fermín Aldeguer", "Brad Binder",
            "Luca Marini", "Fabio Quartararo", "Diogo Moreira", "Franco Morbidelli",
            "Johann Zarco", "Joan Mir", "Jack Miller", "Álex Rins"
    };

    private final String[] teams = {
            "Aucune", "Aprilia Racing", "Ducati Lenovo Team", "Trackhouse MotoGP Team",
            "Red Bull KTM Factory Racing", "Pertamina Enduro VR46", "BK8 Gresini Racing MotoGP",
            "Red Bull KTM Tech3", "Honda HRC Castrol", "Honda LCR Team",
            "Monster Energy Yamaha", "Prima Pramac Yamaha"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        tvUserEmail = findViewById(R.id.tv_user_email);
        etPseudo = findViewById(R.id.et_pseudo);
        spinnerRider = findViewById(R.id.spinner_rider);
        spinnerTeam = findViewById(R.id.spinner_team);

        // Affichage de l'e-mail Firebase
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null && user.getEmail() != null) {
            tvUserEmail.setText(user.getEmail());
        } else {
            tvUserEmail.setText("Non connecté");
        }

        // Remplissage des menus déroulants
        setupSpinner(spinnerRider, riders);
        setupSpinner(spinnerTeam, teams);

        // Chargement des préférences enregistrées
        prefs = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE);
        etPseudo.setText(prefs.getString("pseudo", ""));
        spinnerRider.setSelection(getIndex(riders, prefs.getString("fav_rider", "Aucun")));
        spinnerTeam.setSelection(getIndex(teams, prefs.getString("fav_team", "Aucune")));
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(Color.WHITE);
                return tv;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private int getIndex(String[] list, String value) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].equals(value)) return i;
        }
        return 0;
    }

    public void clicSave(View v) {
        String pseudo = etPseudo.getText().toString().trim();
        String favRider = spinnerRider.getSelectedItem().toString();
        String favTeam = spinnerTeam.getSelectedItem().toString();

        prefs.edit()
                .putString("pseudo", pseudo)
                .putString("fav_rider", favRider)
                .putString("fav_team", favTeam)
                .apply();

        Toast.makeText(this, "Profil enregistré !", Toast.LENGTH_SHORT).show();
    }

    public void clicLogout(View v) {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(Profile.this, Auth.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    public void clicBack(View v) {
        finish();
    }
}