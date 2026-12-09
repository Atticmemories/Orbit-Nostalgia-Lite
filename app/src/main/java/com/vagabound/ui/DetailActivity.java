package com.vagabound.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinRepository;
import com.vagabound.jellyfin.ServerSessionStore;
import com.vagabound.player.VodPlayerActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetailActivity extends AppCompatActivity {
    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ImageView ivBackdrop;
    private ImageView ivPoster;
    private TextView tvPosterFallback;
    private TextView tvHeaderType;
    private LinearLayout rowGenrePills;
    private TextView tvTitle;
    private TextView tvTechLine;
    private TextView tvOverview;
    private TextView btnWatch;
    private TextView btnFavorite;
    private LinearLayout ratingBlock;
    private TextView tvRatingScore;
    private LinearLayout listCast;
    private LinearLayout sectionEpisodes;
    private LinearLayout rowSeasonPills;
    private LinearLayout rowEpisodes;

    private JellyfinRepository repo;
    private String itemId;
    private JSONObject itemJson;
    private boolean isFavorite = false;
    private JSONObject firstPlayableEpisode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionStore = new ServerSessionStore(this);
        executor = Executors.newSingleThreadExecutor();

        setContentView(R.layout.activity_detail);

        ivBackdrop = findViewById(R.id.ivDetailBackdrop);
        ivPoster = findViewById(R.id.ivDetailPoster);
        tvPosterFallback = findViewById(R.id.tvDetailPosterFallback);
        tvHeaderType = findViewById(R.id.tvDetailHeaderType);
        rowGenrePills = findViewById(R.id.rowDetailGenrePills);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvTechLine = findViewById(R.id.tvDetailTechLine);
        tvOverview = findViewById(R.id.tvDetailOverview);
        btnWatch = findViewById(R.id.btnDetailWatch);
        btnFavorite = findViewById(R.id.btnDetailFavorite);
        ratingBlock = findViewById(R.id.ratingBlock);
        tvRatingScore = findViewById(R.id.tvDetailRatingScore);
        listCast = findViewById(R.id.listDetailCast);
        sectionEpisodes = findViewById(R.id.sectionDetailEpisodes);
        rowSeasonPills = findViewById(R.id.rowSeasonPills);
        rowEpisodes = findViewById(R.id.rowDetailEpisodes);

        TextView btnBack = findViewById(R.id.btnDetailBack);
        NoireMotion.attachFocusScale(btnBack, 1.08f);
        NoireMotion.attachFocusScale(btnWatch, 1.05f);
        NoireMotion.attachFocusScale(btnFavorite, 1.04f);

        itemId = getIntent().getStringExtra("item_id");
        String initialTitle = getIntent().getStringExtra("title");
        if (initialTitle != null) tvTitle.setText(initialTitle);

        btnBack.setOnClickListener(v -> finish());
        btnWatch.setOnClickListener(v -> startPlayback());
        btnFavorite.setOnClickListener(v -> toggleFavorite());

        btnWatch.requestFocus();
        loadDetails();
    }

    private void loadDetails() {
        if (itemId == null || itemId.isEmpty()) return;
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) return;
            repo = sessionStore.createRepository();
            if (repo == null) return;

            try {
                itemJson = repo.getItemDetail(itemId);
                String type = itemJson.optString("Type", "Movie");
                mainHandler.post(() -> bindDetail(itemJson));

                if ("Series".equalsIgnoreCase(type)) {
                    List<JSONObject> seasons = repo.getSeasons(itemId);
                    mainHandler.post(() -> bindSeasons(seasons));
                    if (!seasons.isEmpty()) {
                        String firstSeasonId = seasons.get(0).optString("Id", "");
                        List<JSONObject> eps = repo.getEpisodes(itemId, firstSeasonId);
                        if (!eps.isEmpty()) firstPlayableEpisode = eps.get(0);
                        mainHandler.post(() -> bindEpisodes(eps));
                    }
                }
            } catch (Exception ignored) {}
        });
    }

    private void bindDetail(JSONObject item) {
        String type = item.optString("Type", "Movie");
        tvHeaderType.setText(type.toUpperCase(Locale.US) + " · JELLYFIN LIBRARY");
        String name = item.optString("Name", "Title");
        tvTitle.setText(name);
        tvOverview.setText(item.optString("Overview", "No synopsis available."));

        rowGenrePills.removeAllViews();
        JSONArray genres = item.optJSONArray("Genres");
        if (genres != null) {
            for (int i = 0; i < genres.length() && i < 4; i++) {
                TextView pill = new TextView(this);
                pill.setText(genres.optString(i));
                pill.setTextSize(12);
                pill.setTextColor(getResources().getColor(R.color.noire_on_surface));
                pill.setBackgroundResource(R.drawable.bg_noire_pill_badge);
                pill.setPadding(24, 8, 24, 8);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = 12;
                rowGenrePills.addView(pill, lp);
            }
        }

        int year = item.optInt("ProductionYear", 0);
        String official = item.optString("OfficialRating", "");
        String runtime = NoireFormatters.formatRuntime(item.optLong("RunTimeTicks", 0));
        String spec = NoireFormatters.extractStreamSpec(item);
        StringBuilder tech = new StringBuilder();
        if (year > 0) tech.append(year);
        if (!official.isEmpty()) {
            if (tech.length() > 0) tech.append(" · ");
            tech.append(official);
        }
        if (!runtime.isEmpty()) {
            if (tech.length() > 0) tech.append(" · ");
            tech.append(runtime);
        }
        if (!spec.isEmpty()) {
            if (tech.length() > 0) tech.append(" · ");
            tech.append(spec);
        }
        tvTechLine.setText(tech.toString());

        double score = item.optDouble("CommunityRating", 0.0);
        if (score > 0) {
            ratingBlock.setVisibility(View.VISIBLE);
            tvRatingScore.setText(String.format(Locale.US, "%.1f", score));
        } else {
            ratingBlock.setVisibility(View.GONE);
        }

        JSONObject userData = item.optJSONObject("UserData");
        isFavorite = userData != null && userData.optBoolean("IsFavorite", false);
        updateFavoriteButton();

        listCast.removeAllViews();
        JSONArray people = item.optJSONArray("People");
        if (people != null && people.length() > 0) {
            for (int i = 0; i < people.length() && i < 4; i++) {
                JSONObject p = people.optJSONObject(i);
                if (p == null) continue;
                TextView personName = new TextView(this);
                personName.setText(p.optString("Name", ""));
                personName.setTextColor(getResources().getColor(R.color.noire_on_surface));
                personName.setTextSize(14);
                personName.setTypeface(Typeface.DEFAULT_BOLD);
                listCast.addView(personName);

                TextView personRole = new TextView(this);
                String role = p.optString("Role", "");
                if (role.isEmpty()) role = p.optString("Type", "Cast");
                personRole.setText(role);
                personRole.setTextColor(getResources().getColor(R.color.noire_on_surface_variant));
                personRole.setTextSize(12);
                personRole.setPadding(0, 0, 0, 12);
                listCast.addView(personRole);
            }
        } else {
            TextView emptyCast = new TextView(this);
            emptyCast.setText("Metadata synced from Jellyfin");
            emptyCast.setTextColor(getResources().getColor(R.color.noire_on_surface_variant));
            emptyCast.setTextSize(13);
            listCast.addView(emptyCast);
        }

        String posterUrl = NoireFormatters.resolvePrimaryUrl(repo, item);
        if (posterUrl != null) {
            tvPosterFallback.setVisibility(View.GONE);
            NoireImageLoader.load(ivPoster, posterUrl, 300, 450);
        } else {
            tvPosterFallback.setVisibility(View.VISIBLE);
            tvPosterFallback.setText(name);
        }

        String backdropUrl = NoireFormatters.resolveBackdropUrl(repo, item);
        NoireImageLoader.load(ivBackdrop, backdropUrl, 1280, 720);
        NoireMotion.startHeroAmbientDrift(ivBackdrop);
    }

    private void bindSeasons(List<JSONObject> seasons) {
        if (seasons == null || seasons.isEmpty()) {
            sectionEpisodes.setVisibility(View.GONE);
            return;
        }
        sectionEpisodes.setVisibility(View.VISIBLE);
        rowSeasonPills.removeAllViews();
        for (int i = 0; i < seasons.size(); i++) {
            final JSONObject season = seasons.get(i);
            final int idx = i;
            TextView pill = new TextView(this);
            pill.setText(season.optString("Name", "Season " + (i + 1)));
            pill.setTextSize(13);
            pill.setGravity(Gravity.CENTER);
            pill.setBackgroundResource(R.drawable.bg_noire_chip);
            pill.setFocusable(true);
            pill.setFocusableInTouchMode(true);
            NoireMotion.attachFocusScale(pill, 1.05f);
            pill.setSelected(i == 0);
            pill.setTextColor(getResources().getColor(
                    i == 0 ? R.color.noire_on_brand_white : R.color.noire_on_surface));
            pill.setPadding(28, 10, 28, 10);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = 12;
            pill.setOnClickListener(v -> {
                for (int c = 0; c < rowSeasonPills.getChildCount(); c++) {
                    TextView tv = (TextView) rowSeasonPills.getChildAt(c);
                    boolean sel = (c == idx);
                    tv.setSelected(sel);
                    tv.setTextColor(getResources().getColor(
                            sel ? R.color.noire_on_brand_white : R.color.noire_on_surface));
                }
                executor.execute(() -> {
                    try {
                        List<JSONObject> eps = repo.getEpisodes(itemId, season.optString("Id", ""));
                        if (!eps.isEmpty()) firstPlayableEpisode = eps.get(0);
                        mainHandler.post(() -> bindEpisodes(eps));
                    } catch (Exception ignored) {}
                });
            });
            rowSeasonPills.addView(pill, lp);
        }
    }

    private void bindEpisodes(List<JSONObject> episodes) {
        rowEpisodes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (JSONObject ep : episodes) {
            View card = inflater.inflate(R.layout.item_continue_card, rowEpisodes, false);
            NoireMotion.attachFocusScale(card, 1.05f);
            ImageView thumb = card.findViewById(R.id.ivCardThumb);
            TextView fallback = card.findViewById(R.id.tvCardFallbackTitle);
            ProgressBar pb = card.findViewById(R.id.pbCardProgress);
            TextView title = card.findViewById(R.id.tvCardTitle);
            TextView subtitle = card.findViewById(R.id.tvCardSubtitle);

            int epNum = ep.optInt("IndexNumber", 0);
            String epName = ep.optString("Name", "Episode");
            title.setText(String.format(Locale.US, "E%d · %s", epNum, epName));

            String runtime = NoireFormatters.formatRuntime(ep.optLong("RunTimeTicks", 0));
            String spec = NoireFormatters.extractStreamSpec(ep);
            subtitle.setText(runtime.isEmpty() ? spec : (runtime + " · " + spec));

            JSONObject userData = ep.optJSONObject("UserData");
            double pct = userData != null ? userData.optDouble("PlayedPercentage", 0.0) : 0.0;
            pb.setProgress((int) Math.round(pct));

            String imgUrl = NoireFormatters.resolveLandscapeUrl(repo, ep);
            if (imgUrl != null) {
                fallback.setVisibility(View.GONE);
                NoireImageLoader.load(thumb, imgUrl, 340, 192);
            } else {
                fallback.setVisibility(View.VISIBLE);
                fallback.setText("E" + epNum);
            }

            card.setOnClickListener(v -> launchEpisodeOrMovie(ep));
            rowEpisodes.addView(card);
        }
    }

    private void updateFavoriteButton() {
        btnFavorite.setText(isFavorite ? "✓  In My List" : "+  Add to My List");
    }

    private void toggleFavorite() {
        if (repo == null || itemId == null) return;
        final boolean targetState = !isFavorite;
        executor.execute(() -> {
            try {
                if (repo.setFavorite(itemId, targetState)) {
                    isFavorite = targetState;
                    mainHandler.post(this::updateFavoriteButton);
                }
            } catch (Exception ignored) {}
        });
    }

    private void startPlayback() {
        JSONObject target = (firstPlayableEpisode != null) ? firstPlayableEpisode : itemJson;
        if (target != null) launchEpisodeOrMovie(target);
    }

    private void launchEpisodeOrMovie(JSONObject target) {
        if (repo == null) return;
        String playId = target.optString("Id", itemId);
        Intent intent = new Intent(this, VodPlayerActivity.class);
        intent.putExtra("item_id", playId);
        intent.putExtra("title", target.optString("Name", tvTitle.getText().toString()));
        intent.putExtra("stream_url", repo.getDirectStreamUrl(playId));
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        NoireMotion.stopHeroAmbientDrift(ivBackdrop);
        if (executor != null) executor.shutdownNow();
        super.onDestroy();
    }
}
