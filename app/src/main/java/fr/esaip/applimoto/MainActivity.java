package fr.esaip.applimoto;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }

    @Override
    protected void onResume() {
        super.onResume();

        String pseudo = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE).getString("pseudo", "");
        String favRider = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE).getString("fav_rider", "Aucun");

        TextView tvWelcome = findViewById(R.id.tv_welcome);
        if (tvWelcome != null) {
            String nom = pseudo.isEmpty() ? "Pilote" : pseudo;
            String favoriText = favRider.equals("Aucun") ? "" : " • 🏍️ " + favRider;
            tvWelcome.setText("Salut " + nom + favoriText);
        }

        TextView profileIcon = findViewById(R.id.btn_profile_icon);
        if (profileIcon != null) {
            profileIcon.setText(pseudo.isEmpty() ? "👤" : pseudo.substring(0, 1).toUpperCase());
        }
    }

    public void clicCalendar(View v) {
        startActivity(new Intent(this, Calendar.class));
    }

    public void clicStandings(View v) {

        startActivity(new Intent(this, Standing.class));
    }

    public void clicCompare(View v) {

        startActivity(new Intent(this, Compare.class));
    }
    public void clicProfile(View v) {
        startActivity(new Intent(this, Profile.class));
    }
}