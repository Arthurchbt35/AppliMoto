package fr.esaip.applimoto;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RaceDetail extends AppCompatActivity {

    private TextView tvRaceTitle, tvCircuitName, tvRaceDates, tvStatus, tvSessionDetails;
    private LinearLayout containerSessions;
    private LinearLayout containerResults;
    private final List<Button> sessionButtons = new ArrayList<>();
    private String favRider = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_race_detail);
        containerResults = findViewById(R.id.container_results);
        favRider = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE).getString("fav_rider", "");

        tvRaceTitle = findViewById(R.id.tv_race_title);
        tvCircuitName = findViewById(R.id.tv_circuit_name);
        tvRaceDates = findViewById(R.id.tv_race_dates);
        tvStatus = findViewById(R.id.tv_status);
        tvSessionDetails = findViewById(R.id.tv_session_details);
        containerSessions = findViewById(R.id.container_sessions);

        Intent intent = getIntent();
        if (intent != null) {
            String title = intent.getStringExtra("RACE_TITLE");
            String circuit = intent.getStringExtra("CIRCUIT_NAME");
            String dates = intent.getStringExtra("RACE_DATES");
            String eventId = intent.getStringExtra("EVENT_ID");
            boolean isFinished = intent.getBooleanExtra("IS_FINISHED", false);

            if (title != null) tvRaceTitle.setText(title);
            if (circuit != null) tvCircuitName.setText(circuit);
            if (dates != null) tvRaceDates.setText(dates);

            if (isFinished) {
                tvStatus.setText("Grand Prix terminé");
                if (eventId != null && !eventId.isEmpty()) {
                    fetchSessionsResults(eventId);
                }
            } else {
                tvStatus.setText("Week-end à venir");
            }
        }
    }

    private void fetchSessionsResults(String broadcastEventId) {
        RequestQueue queue = Volley.newRequestQueue(this);
        String urlSeasons = "https://api.motogp.pulselive.com/motogp/v1/results/seasons";

        StringRequest requestSeasons = new StringRequest(Request.Method.GET, urlSeasons,
                response -> {
                    try {
                        JSONArray seasons = new JSONArray(response.trim());
                        String seasonUuid = "";
                        for (int i = 0; i < seasons.length(); i++) {
                            JSONObject s = seasons.getJSONObject(i);
                            if (s.optInt("year") == 2026) {
                                seasonUuid = s.optString("id");
                                break;
                            }
                        }
                        if (!seasonUuid.isEmpty()) fetchResultsEventId(queue, seasonUuid, broadcastEventId);
                    } catch (Exception e) { tvStatus.setText("Erreur Saisons"); }
                },
                error -> tvStatus.setText("Échec API (Saisons)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestSeasons.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        queue.add(requestSeasons);
    }

    private void fetchResultsEventId(RequestQueue queue, String seasonUuid, String broadcastEventId) {
        String urlEvents = "https://api.motogp.pulselive.com/motogp/v1/results/events?seasonUuid=" + seasonUuid;
        StringRequest requestEvents = new StringRequest(Request.Method.GET, urlEvents,
                response -> {
                    try {
                        JSONArray events = new JSONArray(new String(response.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8).trim());
                        String resultsEventUuid = "";
                        for (int i = 0; i < events.length(); i++) {
                            JSONObject ev = events.getJSONObject(i);
                            if (broadcastEventId.equals(ev.optString("toad_api_uuid"))) {
                                resultsEventUuid = ev.optString("id");
                                break;
                            }
                        }
                        if (!resultsEventUuid.isEmpty()) fetchFinalSessions(queue, resultsEventUuid);
                    } catch (Exception e) { tvStatus.setText("Erreur Events"); }
                },
                error -> tvStatus.setText("Échec API (Events)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestEvents.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        queue.add(requestEvents);
    }

    private void fetchFinalSessions(RequestQueue queue, String resultsEventUuid) {
        String categoryMotoGP = "e8c110ad-64aa-4e8e-8a86-f2f152f6a942";
        String urlSessions = "https://api.motogp.pulselive.com/motogp/v1/results/sessions?eventUuid=" + resultsEventUuid + "&categoryUuid=" + categoryMotoGP;

        StringRequest requestSessions = new StringRequest(Request.Method.GET, urlSessions,
                response -> {
                    try {
                        String utf8Response = new String(response.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
                        JSONArray sessions = new JSONArray(utf8Response.trim());

                        containerSessions.removeAllViews();
                        tvStatus.setText("Sélectionnez une session pour voir le classement :");

                        if (sessions.length() > 0) {
                            for (int i = 0; i < sessions.length(); i++) {
                                JSONObject session = sessions.getJSONObject(i);
                                String rawType = session.optString("type", "Session");
                                String sessionUuid = session.optString("id");

                                String displayType = formatSessionName(rawType);
                                addSessionButton(displayType, sessionUuid);
                            }
                        } else {
                            tvStatus.setText("Aucune session MotoGP trouvée");
                        }
                    } catch (Exception e) { tvStatus.setText("Erreur Sessions"); }
                },
                error -> tvStatus.setText("Échec API (Sessions)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestSessions.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        queue.add(requestSessions);
    }

    private String formatSessionName(String type) {
        switch (type) {
            case "RAC": return "Course Principale";
            case "SPR": return "Course Sprint";
            case "Q2": return "Qualifications 2";
            case "Q1": return "Qualifications 1";
            case "PR": return "Practice (Essais)";
            case "FP1": return "Essais Libres 1";
            case "FP2": return "Essais Libres 2";
            case "WUP": return "Warm Up";
            case "P": return "Essais";
            default: return type;
        }
    }

    private void addSessionButton(String sessionName, String sessionUuid) {
        Button btn = new Button(this);
        btn.setText(sessionName);
        btn.setAllCaps(false);
        btn.setTextSize(13f);
        btn.setBackgroundColor(Color.parseColor("#22252A"));
        btn.setTextColor(Color.WHITE);
        btn.setPadding(32, 14, 32, 14);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 14, 0);
        btn.setLayoutParams(params);

        btn.setOnClickListener(v -> {
            highlightSelectedButton(btn);
            fetchSessionClassification(sessionUuid, sessionName);
        });

        sessionButtons.add(btn);
        containerSessions.addView(btn);
    }

    private void highlightSelectedButton(Button selectedBtn) {
        for (Button b : sessionButtons) {
            if (b == selectedBtn) {
                b.setBackgroundColor(Color.parseColor("#FBBF24"));
                b.setTextColor(Color.parseColor("#111214"));
            } else {
                b.setBackgroundColor(Color.parseColor("#22252A"));
                b.setTextColor(Color.WHITE);
            }
        }
    }

    // NOUVELLE MÉTHODE : Récupère le classement d'une session spécifique


    private void fetchSessionClassification(String sessionUuid, String sessionName) {
        containerResults.removeAllViews();

        if (sessionUuid == null || sessionUuid.isEmpty() || "null".equals(sessionUuid)) {
            tvSessionDetails.setText("Session indisponible pour " + sessionName + ".");
            return;
        }

        tvSessionDetails.setText("Chargement de " + sessionName + "...");

        String url = "https://api.motogp.pulselive.com/motogp/v1/results/session/"
                + sessionUuid + "/classification?test=false";

        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        String utf8Response = new String(
                                response.getBytes(StandardCharsets.ISO_8859_1),
                                StandardCharsets.UTF_8
                        ).trim();

                        JSONObject root = new JSONObject(utf8Response);
                        JSONArray classificationArray = root.optJSONArray("classification");

                        if (classificationArray == null || classificationArray.length() == 0) {
                            tvSessionDetails.setText("Aucun classement disponible pour " + sessionName + ".");
                            return;
                        }

                        tvSessionDetails.setText("Classement : " + sessionName);
                        containerResults.removeAllViews();

                        for (int i = 0; i < classificationArray.length(); i++) {
                            JSONObject item = classificationArray.getJSONObject(i);

                            int pos = item.isNull("position") ? -1 : item.optInt("position", -1);

                            JSONObject rider = item.optJSONObject("rider");
                            String riderName = (rider != null) ? rider.optString("full_name", "Pilote") : "Pilote";

                            JSONObject team = item.optJSONObject("team");
                            String teamName = (team != null) ? team.optString("name", "") : "";

                            int points = item.optInt("points", 0);

                            // Chrono : "time" en course, sinon "best_lap.time" en essais / qualifs
                            String chrono = item.optString("time", "");
                            if (chrono.isEmpty() || "null".equals(chrono)) {
                                JSONObject bestLap = item.optJSONObject("best_lap");
                                if (bestLap != null) {
                                    chrono = bestLap.optString("time", "");
                                }
                            }

                            // Écart avec le premier
                            String gapFirst = "";
                            JSONObject gapObj = item.optJSONObject("gap");
                            if (gapObj != null) {
                                gapFirst = gapObj.optString("first", "");
                            }

                            addResultRow(pos, riderName, teamName, chrono, gapFirst, points);
                        }

                    } catch (Exception e) {
                        tvSessionDetails.setText("Erreur de lecture : " + e.getMessage());
                    }
                },
                error -> {
                    int code = (error.networkResponse != null) ? error.networkResponse.statusCode : -1;
                    tvSessionDetails.setText("Impossible de charger " + sessionName + " (HTTP " + code + ")");
                }) {
            @Override
            public Map<String, String> getHeaders() {
                return getApiHeaders();
            }
        };

        request.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        queue.add(request);
    }

    private void addResultRow(int pos, String riderName, String teamName, String chrono, String gapFirst, int points) {
        boolean isFav = !favRider.isEmpty() && !"Aucun".equals(favRider)
                && riderName.equalsIgnoreCase(favRider);

        // Carte principale de la ligne
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(isFav ? Color.parseColor("#2A2416") : Color.parseColor("#191B1F"));
        row.setPadding(24, 22, 24, 22);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.setMargins(0, 0, 0, 10);
        row.setLayoutParams(rowParams);

        // 1. Colonne gauche : Position (Or / Argent / Bronze pour le podium)
        TextView tvPos = new TextView(this);
        tvPos.setLayoutParams(new LinearLayout.LayoutParams(90, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvPos.setText(pos > 0 ? String.valueOf(pos) : "NC");
        tvPos.setTextSize(17f);
        tvPos.setTypeface(null, Typeface.BOLD);
        if (pos == 1) {
            tvPos.setTextColor(Color.parseColor("#FBBF24")); // Or
        } else if (pos == 2) {
            tvPos.setTextColor(Color.parseColor("#E4E4E7")); // Argent
        } else if (pos == 3) {
            tvPos.setTextColor(Color.parseColor("#D97706")); // Bronze
        } else {
            tvPos.setTextColor(Color.parseColor("#A1A1AA"));
        }

        // 2. Colonne centrale : Nom du pilote + Écurie en dessous
        LinearLayout centerCol = new LinearLayout(this);
        centerCol.setOrientation(LinearLayout.VERTICAL);
        centerCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvRider = new TextView(this);
        tvRider.setText(isFav ? "★ " + riderName : riderName);
        tvRider.setTextSize(15f);
        tvRider.setTypeface(null, Typeface.BOLD);
        tvRider.setTextColor(isFav ? Color.parseColor("#FBBF24") : Color.WHITE);
        centerCol.addView(tvRider);

        if (!teamName.isEmpty() && !"null".equals(teamName)) {
            TextView tvTeam = new TextView(this);
            tvTeam.setText(teamName);
            tvTeam.setTextSize(12f);
            tvTeam.setTextColor(Color.parseColor("#A1A1AA"));
            centerCol.addView(tvTeam);
        }

        // 3. Colonne droite : Chrono + Écart (et points si course/sprint)
        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        rightCol.setGravity(Gravity.END);

        TextView tvMainStat = new TextView(this);
        tvMainStat.setTextSize(13f);
        tvMainStat.setTypeface(null, Typeface.BOLD);
        if (!chrono.isEmpty() && !"null".equals(chrono)) {
            tvMainStat.setText(chrono);
            tvMainStat.setTextColor(Color.WHITE);
        } else {
            tvMainStat.setText("-");
            tvMainStat.setTextColor(Color.parseColor("#A1A1AA"));
        }
        rightCol.addView(tvMainStat);

        // Sous-ligne droite : points + écart
        StringBuilder subInfo = new StringBuilder();
        if (!gapFirst.isEmpty() && !"null".equals(gapFirst) && !"0.000".equals(gapFirst)) {
            subInfo.append("+").append(gapFirst).append("s");
        }
        if (points > 0) {
            if (subInfo.length() > 0) subInfo.append(" • ");
            subInfo.append("+").append(points).append(" pts");
        }

        if (subInfo.length() > 0) {
            TextView tvSubStat = new TextView(this);
            tvSubStat.setText(subInfo.toString());
            tvSubStat.setTextSize(11f);
            tvSubStat.setTextColor(points > 0 ? Color.parseColor("#FBBF24") : Color.parseColor("#A1A1AA"));
            rightCol.addView(tvSubStat);
        }

        row.addView(tvPos);
        row.addView(centerCol);
        row.addView(rightCol);

        containerResults.addView(row);
    }
    private Map<String, String> getApiHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "application/json");
        headers.put("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
        headers.put("Origin", "https://www.motogp.com");
        headers.put("Referer", "https://www.motogp.com/");
        return headers;
    }

    public void clicBack(View v) {
        finish();
    }
}