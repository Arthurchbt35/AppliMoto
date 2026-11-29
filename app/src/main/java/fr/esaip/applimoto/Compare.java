package fr.esaip.applimoto;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Compare extends AppCompatActivity {

    private static class RiderStats {
        final String team;
        final int points;
        final int wins;
        final int podiums;

        RiderStats(String team, int points, int wins, int podiums) {
            this.team = team;
            this.points = points;
            this.wins = wins;
            this.podiums = podiums;
        }
    }

    private Spinner spinnerRider1, spinnerRider2;
    private LinearLayout containerCompare;
    private final Map<String, RiderStats> ridersData = new HashMap<>();
    private final List<String> riderNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compare);

        spinnerRider1 = findViewById(R.id.spinner_rider_1);
        spinnerRider2 = findViewById(R.id.spinner_rider_2);
        containerCompare = findViewById(R.id.container_compare);

        loadRidersData();
        setupSpinner(spinnerRider1);
        setupSpinner(spinnerRider2);

        // Pré-sélectionne le pilote favori du profil si disponible
        String favRider = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE).getString("fav_rider", "");
        int favIndex = riderNames.indexOf(favRider);
        if (favIndex >= 0) {
            spinnerRider1.setSelection(favIndex);
            spinnerRider2.setSelection(favIndex == 1 ? 2 : 1);
        } else if (riderNames.size() > 2) {
            spinnerRider1.setSelection(0);
            spinnerRider2.setSelection(1);
        }

        renderComparison();
    }

    private void loadRidersData() {
        addRider("Marc Márquez", "Ducati Lenovo Team", 431, 7, 8);
        addRider("Jorge Martín", "Aprilia Racing", 371, 1, 9);
        addRider("Marco Bezzecchi", "Aprilia Racing", 357, 6, 12);
        addRider("Pedro Acosta", "Red Bull KTM Factory", 309, 1, 7);
        addRider("Ai Ogura", "Trackhouse MotoGP", 294, 1, 4);
        addRider("Fabio Di Giannantonio", "Pertamina Enduro VR46", 282, 1, 3);
        addRider("Raúl Fernández", "Trackhouse MotoGP", 258, 1, 6);
        addRider("Álex Márquez", "Gresini Racing MotoGP", 197, 1, 3);
        addRider("Francesco Bagnaia", "Ducati Lenovo Team", 173, 0, 4);
        addRider("Enea Bastianini", "Red Bull KTM Tech3", 147, 0, 0);
        addRider("Fermín Aldeguer", "Gresini Racing MotoGP", 129, 0, 1);
        addRider("Brad Binder", "Red Bull KTM Factory", 118, 0, 0);
        addRider("Luca Marini", "Honda HRC Castrol", 117, 0, 0);
        addRider("Fabio Quartararo", "Monster Energy Yamaha", 79, 0, 0);
        addRider("Diogo Moreira", "LCR Honda", 78, 0, 0);
        addRider("Franco Morbidelli", "Pertamina Enduro VR46", 70, 0, 0);
        addRider("Johann Zarco", "Castrol Honda LCR", 63, 0, 0);
        addRider("Joan Mir", "Honda HRC Castrol", 33, 0, 0);
        addRider("Jack Miller", "Prima Pramac Yamaha", 31, 0, 0);
        addRider("Álex Rins", "Monster Energy Yamaha", 29, 0, 0);
    }

    private void addRider(String name, String team, int points, int wins, int podiums) {
        riderNames.add(name);
        ridersData.put(name, new RiderStats(team, points, wins, podiums));
    }

    private void setupSpinner(Spinner spinner) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, riderNames) {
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

    public void clicCompareRiders(View v) {
        renderComparison();
    }

    private void renderComparison() {
        containerCompare.removeAllViews();

        String name1 = (String) spinnerRider1.getSelectedItem();
        String name2 = (String) spinnerRider2.getSelectedItem();

        if (name1 == null || name2 == null) return;
        if (name1.equals(name2)) {
            Toast.makeText(this, "Choisis deux pilotes différents", Toast.LENGTH_SHORT).show();
            return;
        }

        RiderStats s1 = ridersData.get(name1);
        RiderStats s2 = ridersData.get(name2);
        if (s1 == null || s2 == null) return;

        addStatRow("ÉCURIE", s1.team, s2.team, -1, -1);
        addStatRow("POINTS", String.valueOf(s1.points), String.valueOf(s2.points), s1.points, s2.points);
        addStatRow("VICTOIRES", String.valueOf(s1.wins), String.valueOf(s2.wins), s1.wins, s2.wins);
        addStatRow("PODIUMS", String.valueOf(s1.podiums), String.valueOf(s2.podiums), s1.podiums, s2.podiums);
    }

    private void addStatRow(String label, String val1, String val2, int num1, int num2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(Color.parseColor("#1E1E1E"));
        row.setPadding(20, 22, 20, 22);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 12);
        row.setLayoutParams(params);

        TextView tvLeft = new TextView(this);
        tvLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvLeft.setText(val1);
        tvLeft.setTextSize(15f);
        tvLeft.setTypeface(null, Typeface.BOLD);
        tvLeft.setTextColor(num1 > num2 ? Color.parseColor("#4CAF50") : Color.WHITE);

        TextView tvCenter = new TextView(this);
        tvCenter.setLayoutParams(new LinearLayout.LayoutParams(210, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvCenter.setGravity(Gravity.CENTER);
        tvCenter.setText(label);
        tvCenter.setTextColor(Color.parseColor("#AAAAAA"));
        tvCenter.setTextSize(12f);
        tvCenter.setTypeface(null, Typeface.BOLD);

        TextView tvRight = new TextView(this);
        tvRight.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvRight.setGravity(Gravity.END);
        tvRight.setText(val2);
        tvRight.setTextSize(15f);
        tvRight.setTypeface(null, Typeface.BOLD);
        tvRight.setTextColor(num2 > num1 ? Color.parseColor("#4CAF50") : Color.WHITE);

        row.addView(tvLeft);
        row.addView(tvCenter);
        row.addView(tvRight);

        containerCompare.addView(row);
    }

    public void clicBack(View v) {
        finish();
    }
}