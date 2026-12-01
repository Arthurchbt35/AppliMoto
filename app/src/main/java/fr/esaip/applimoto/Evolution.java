package fr.esaip.applimoto;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.compose.ui.platform.ComposeView;

public class Evolution extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evolution);

        // 1. On récupère le pilote favori depuis le profil
        SharedPreferences prefs = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE);
        String favRider = prefs.getString("fav_rider", "Aucun");

        // 2. On récupère la zone Compose du layout XML
        ComposeView composeChart = findViewById(R.id.compose_chart);

        // 3. On demande au fichier Kotlin de dessiner le graphique dedans
        ChartHelper.afficherGraphique(composeChart, favRider);
    }

    public void clicBack(View v) {
        finish();
    }
}