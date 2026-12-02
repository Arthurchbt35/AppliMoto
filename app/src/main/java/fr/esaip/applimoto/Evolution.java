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

        SharedPreferences prefs = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE);
        String favRider = prefs.getString("fav_rider", "Aucun");

        // On récupère la zone Compose du layout XML
        ComposeView composeChart = findViewById(R.id.compose_chart);

        ChartHelper.afficherGraphique(composeChart, favRider);
    }

    public void clicBack(View v) {
        finish();
    }
}