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

    private static final String MOTOGP_CATEGORY_UUID = "e8c110ad-64aa-4e8e-8a86-f2f152f6a942";

    private TextView tvRaceTitle, tvCircuitName, tvRaceDates, tvStatus, tvSessionDetails;
    private LinearLayout containerSessions, containerResults;
    private RequestQueue requestQueue;
    private final List<Button> sessionButtons = new ArrayList<>();
    private String favRider = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_race_detail);

        requestQueue = Volley.newRequestQueue(this);
        favRider = getSharedPreferences("MotoGP_Prefs", MODE_PRIVATE).getString("fav_rider", "");

        tvRaceTitle = findViewById(R.id.tv_race_title);
        tvCircuitName = findViewById(R.id.tv_circuit_name);
        tvRaceDates = findViewById(R.id.tv_race_dates);
        tvStatus = findViewById(R.id.tv_status);
        tvSessionDetails = findViewById(R.id.tv_session_details);
        containerSessions = findViewById(R.id.container_sessions);
        containerResults = findViewById(R.id.container_results);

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
                if (isValid(eventId)) fetchSessionsResults(eventId);
            } else {
                tvStatus.setText("Week-end à venir");
                tvSessionDetails.setText("");
            }
        }
    }

    private void fetchSessionsResults(String broadcastEventId) {
        String urlSeasons = "https://api.motogp.pulselive.com/motogp/v1/results/seasons";

        StringRequest requestSeasons = new StringRequest(Request.Method.GET, urlSeasons,
                response -> {
                    try {
                        JSONArray seasons = new JSONArray(response.trim());
                        for (int i = 0; i < seasons.length(); i++) {
                            JSONObject s = seasons.getJSONObject(i);
                            if (s.optInt("year") == 2026) {
                                String seasonUuid = s.optString("id");
                                if (isValid(seasonUuid)) fetchResultsEventId(seasonUuid, broadcastEventId);
                                break;
                            }
                        }
                    } catch (Exception e) {
                        tvStatus.setText("Erreur Saisons");
                    }
                },
                error -> tvStatus.setText("Échec API (Saisons)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestSeasons.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        requestQueue.add(requestSeasons);
    }

    private void fetchResultsEventId(String seasonUuid, String broadcastEventId) {
        String urlEvents = "https://api.motogp.pulselive.com/motogp/v1/results/events?seasonUuid=" + seasonUuid;

        StringRequest requestEvents = new StringRequest(Request.Method.GET, urlEvents,
                response -> {
                    try {
                        JSONArray events = new JSONArray(decodeUtf8(response));
                        for (int i = 0; i < events.length(); i++) {
                            JSONObject ev = events.getJSONObject(i);
                            if (broadcastEventId.equals(ev.optString("toad_api_uuid"))) {
                                String resultsEventUuid = ev.optString("id");
                                if (isValid(resultsEventUuid)) fetchFinalSessions(resultsEventUuid);
                                break;
                            }
                        }
                    } catch (Exception e) {
                        tvStatus.setText("Erreur Events");
                    }
                },
                error -> tvStatus.setText("Échec API (Events)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestEvents.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        requestQueue.add(requestEvents);
    }

    private void fetchFinalSessions(String resultsEventUuid) {
        String urlSessions = "https://api.motogp.pulselive.com/motogp/v1/results/sessions?eventUuid="
                + resultsEventUuid + "&categoryUuid=" + MOTOGP_CATEGORY_UUID;

        StringRequest requestSessions = new StringRequest(Request.Method.GET, urlSessions,
                response -> {
                    try {
                        JSONArray sessions = new JSONArray(decodeUtf8(response));
                        containerSessions.removeAllViews();
                        sessionButtons.clear();

                        if (sessions.length() > 0) {
                            tvStatus.setText("Sélectionnez une session pour voir le classement :");
                            for (int i = 0; i < sessions.length(); i++) {
                                JSONObject session = sessions.getJSONObject(i);
                                String displayType = formatSessionName(session.optString("type", "Session"));
                                addSessionButton(displayType, session.optString("id"));
                            }
                        } else {
                            tvStatus.setText("Aucune session MotoGP trouvée");
                        }
                    } catch (Exception e) {
                        tvStatus.setText("Erreur Sessions");
                    }
                },
                error -> tvStatus.setText("Échec API (Sessions)")) {
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        requestSessions.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        requestQueue.add(requestSessions);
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
            boolean isSelected = (b == selectedBtn);
            b.setBackgroundColor(Color.parseColor(isSelected ? "#FBBF24" : "#22252A"));
            b.setTextColor(isSelected ? Color.parseColor("#111214") : Color.WHITE);
        }
    }

    private void fetchSessionClassification(String sessionUuid, String sessionName) {
        containerResults.removeAllViews();

        if (!isValid(sessionUuid)) {
            tvSessionDetails.setText("Session indisponible pour " + sessionName + ".");
            return;
        }

        tvSessionDetails.setText("Chargement de " + sessionName + "...");

        String url = "https://api.motogp.pulselive.com/motogp/v1/results/session/"
                + sessionUuid + "/classification?test=false";

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject root = new JSONObject(decodeUtf8(response));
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

                            String chrono = item.optString("time", "");
                            if (!isValid(chrono)) {
                                JSONObject bestLap = item.optJSONObject("best_lap");
                                if (bestLap != null) chrono = bestLap.optString("time", "");
                            }

                            JSONObject gapObj = item.optJSONObject("gap");
                            String gapFirst = (gapObj != null) ? gapObj.optString("first", "") : "";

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
            @Override public Map<String, String> getHeaders() { return getApiHeaders(); }
        };
        request.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1f));
        requestQueue.add(request);
    }

    private void addResultRow(int pos, String riderName, String teamName, String chrono, String gapFirst, int points) {
        boolean isFav = isValid(favRider) && !"Aucun".equals(favRider)
                && riderName.equalsIgnoreCase(favRider);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(Color.parseColor(isFav ? "#2A2416" : "#191B1F"));
        row.setPadding(24, 22, 24, 22);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.setMargins(0, 0, 0, 10);
        row.setLayoutParams(rowParams);

        TextView tvPos = new TextView(this);
        tvPos.setLayoutParams(new LinearLayout.LayoutParams(90, LinearLayout.LayoutParams.WRAP_CONTENT));
        tvPos.setText(pos > 0 ? String.valueOf(pos) : "NC");
        tvPos.setTextSize(17f);
        tvPos.setTypeface(null, Typeface.BOLD);
        if (pos == 1) tvPos.setTextColor(Color.parseColor("#FBBF24"));
        else if (pos == 2) tvPos.setTextColor(Color.parseColor("#E4E4E7"));
        else if (pos == 3) tvPos.setTextColor(Color.parseColor("#D97706"));
        else tvPos.setTextColor(Color.parseColor("#A1A1AA"));

        LinearLayout centerCol = new LinearLayout(this);
        centerCol.setOrientation(LinearLayout.VERTICAL);
        centerCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvRider = new TextView(this);
        tvRider.setText(isFav ? "★ " + riderName : riderName);
        tvRider.setTextSize(15f);
        tvRider.setTypeface(null, Typeface.BOLD);
        tvRider.setTextColor(isFav ? Color.parseColor("#FBBF24") : Color.WHITE);
        centerCol.addView(tvRider);

        if (isValid(teamName)) {
            TextView tvTeam = new TextView(this);
            tvTeam.setText(teamName);
            tvTeam.setTextSize(12f);
            tvTeam.setTextColor(Color.parseColor("#A1A1AA"));
            centerCol.addView(tvTeam);
        }

        LinearLayout rightCol = new LinearLayout(this);
        rightCol.setOrientation(LinearLayout.VERTICAL);
        rightCol.setGravity(Gravity.END);

        TextView tvMainStat = new TextView(this);
        tvMainStat.setTextSize(13f);
        tvMainStat.setTypeface(null, Typeface.BOLD);
        tvMainStat.setText(isValid(chrono) ? chrono : "-");
        tvMainStat.setTextColor(isValid(chrono) ? Color.WHITE : Color.parseColor("#A1A1AA"));
        rightCol.addView(tvMainStat);

        StringBuilder subInfo = new StringBuilder();
        if (isValid(gapFirst) && !"0.000".equals(gapFirst)) subInfo.append("+").append(gapFirst).append("s");
        if (points > 0) {
            if (subInfo.length() > 0) subInfo.append(" • ");
            subInfo.append("+").append(points).append(" pts");
        }

        if (subInfo.length() > 0) {
            TextView tvSubStat = new TextView(this);
            tvSubStat.setText(subInfo.toString());
            tvSubStat.setTextSize(11f);
            tvSubStat.setTextColor(Color.parseColor(points > 0 ? "#FBBF24" : "#A1A1AA"));
            rightCol.addView(tvSubStat);
        }

        row.addView(tvPos);
        row.addView(centerCol);
        row.addView(rightCol);
        containerResults.addView(row);
    }

    private String decodeUtf8(String raw) {
        return new String(raw.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8).trim();
    }

    private boolean isValid(String value) {
        return value != null && !value.isEmpty() && !"null".equals(value);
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