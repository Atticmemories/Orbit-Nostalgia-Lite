package com.vagabound.ui;

import android.content.Intent;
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
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinRepository;
import com.vagabound.jellyfin.ServerSessionStore;
import com.vagabound.player.VodPlayerActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {
    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private View heroSection;
    private ImageView ivHeroBackdrop;
    private TextView tvHeroSpecBadge;
    private TextView tvHeroMeta;
    private TextView tvHeroTitle;
    private TextView tvHeroOverview;
    private TextView btnHeroWatch;
    private TextView btnHeroDetails;

    private LinearLayout rowHomeFilterChips;
    private LinearLayout offlineStatePanel;
    private LinearLayout sectionContinueWatching;
    private LinearLayout rowContinueWatching;
    private LinearLayout sectionLatestMovies;
    private TextView tvMoviesRowHeading;
    private LinearLayout rowLatestMovies;
    private LinearLayout sectionLatestSeries;
    private LinearLayout rowLatestSeries;

    private JSONObject featuredItem;
    private JellyfinRepository activeRepo;
    private List<JSONObject> cachedResume = new ArrayList<>();
    private List<JSONObject> cachedMovies = new ArrayList<>();
    private List<JSONObject> cachedSeries = new ArrayList<>();
    private String selectedChip = "All";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionStore = new ServerSessionStore(requireContext());
        executor = Executors.newSingleThreadExecutor();

        heroSection = view.findViewById(R.id.heroSection);
        ivHeroBackdrop = view.findViewById(R.id.ivHeroBackdrop);
        tvHeroSpecBadge = view.findViewById(R.id.tvHeroSpecBadge);
        tvHeroMeta = view.findViewById(R.id.tvHeroMeta);
        tvHeroTitle = view.findViewById(R.id.tvHeroTitle);
        tvHeroOverview = view.findViewById(R.id.tvHeroOverview);
        btnHeroWatch = view.findViewById(R.id.btnHeroWatch);
        btnHeroDetails = view.findViewById(R.id.btnHeroDetails);

        NoireMotion.attachFocusScale(btnHeroWatch, 1.05f);
        NoireMotion.attachFocusScale(btnHeroDetails, 1.04f);

        rowHomeFilterChips = view.findViewById(R.id.rowHomeFilterChips);
        offlineStatePanel = view.findViewById(R.id.offlineStatePanel);
        TextView btnOfflineRetry = view.findViewById(R.id.btnOfflineRetry);
        NoireMotion.attachFocusScale(btnOfflineRetry, 1.04f);

        sectionContinueWatching = view.findViewById(R.id.sectionContinueWatching);
        rowContinueWatching = view.findViewById(R.id.rowContinueWatching);
        sectionLatestMovies = view.findViewById(R.id.sectionLatestMovies);
        tvMoviesRowHeading = view.findViewById(R.id.tvMoviesRowHeading);
        rowLatestMovies = view.findViewById(R.id.rowLatestMovies);
        sectionLatestSeries = view.findViewById(R.id.sectionLatestSeries);
        rowLatestSeries = view.findViewById(R.id.rowLatestSeries);

        btnOfflineRetry.setOnClickListener(v -> loadHomeFeed());
        btnHeroWatch.setOnClickListener(v -> {
            if (featuredItem != null && activeRepo != null) launchPlayback(featuredItem);
        });
        btnHeroDetails.setOnClickListener(v -> {
            if (featuredItem != null) openDetail(featuredItem);
        });

        view.findViewById(R.id.btnSeeAllContinue).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).navigateToTab("MY_LIST");
        });
        view.findViewById(R.id.btnBrowseAllMovies).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).navigateToTab("BROWSE");
        });
        view.findViewById(R.id.btnBrowseAllSeries).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).navigateToTab("BROWSE");
        });

        loadHomeFeed();
    }

    public void loadHomeFeed() {
        offlineStatePanel.setVisibility(View.GONE);
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (getActivity() instanceof MainActivity) {
                mainHandler.post(() -> ((MainActivity) getActivity()).updateConnectionBadge(reachable));
            }
            if (reachable == null) {
                mainHandler.post(this::renderOfflineState);
                return;
            }
            JellyfinRepository repo = sessionStore.createRepository();
            if (repo == null) return;
            activeRepo = repo;

            try {
                cachedResume = repo.getResumeItems(10);
                cachedMovies = repo.getLatestItems("Movie", 16);
                cachedSeries = repo.getLatestItems("Series", 16);

                JSONObject hero = pickHeroMovie(cachedMovies);
                if (hero == null && !cachedResume.isEmpty()) hero = cachedResume.get(0);
                final JSONObject finalHero = hero;

                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    bindHero(finalHero);
                    buildFilterChips();
                    applyChipFilter("All");
                });
            } catch (Exception e) {
                mainHandler.post(this::renderOfflineState);
            }
        });
    }

    private void buildFilterChips() {
        rowHomeFilterChips.removeAllViews();
        Set<String> chips = new LinkedHashSet<>();
        chips.add("All");
        if (!cachedResume.isEmpty()) chips.add("Continue");
        for (JSONObject m : cachedMovies) {
            JSONArray g = m.optJSONArray("Genres");
            if (g != null) {
                for (int i = 0; i < g.length() && chips.size() < 7; i++) {
                    String genre = g.optString(i, "");
                    if (!genre.isEmpty()) chips.add(genre);
                }
            }
        }
        for (String label : chips) {
            TextView chip = new TextView(requireContext());
            chip.setText(label);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setBackgroundResource(R.drawable.bg_noire_chip);
            chip.setFocusable(true);
            chip.setFocusableInTouchMode(true);
            NoireMotion.attachFocusScale(chip, 1.05f);
            boolean active = label.equals(selectedChip);
            chip.setSelected(active);
            chip.setTextColor(getResources().getColor(
                    active ? R.color.noire_on_brand_white : R.color.noire_on_surface));
            int padH = (int) (18 * getResources().getDisplayMetrics().density);
            int height = (int) (36 * getResources().getDisplayMetrics().density);
            chip.setPadding(padH, 0, padH, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height);
            lp.rightMargin = (int) (10 * getResources().getDisplayMetrics().density);
            chip.setOnClickListener(v -> applyChipFilter(label));
            rowHomeFilterChips.addView(chip, lp);
        }
    }

    private void applyChipFilter(String chipLabel) {
        selectedChip = chipLabel;
        for (int i = 0; i < rowHomeFilterChips.getChildCount(); i++) {
            TextView tv = (TextView) rowHomeFilterChips.getChildAt(i);
            boolean active = chipLabel.equals(tv.getText().toString());
            tv.setSelected(active);
            tv.setTextColor(getResources().getColor(
                    active ? R.color.noire_on_brand_white : R.color.noire_on_surface));
        }

        if ("All".equals(chipLabel)) {
            tvMoviesRowHeading.setText("Recently Added Movies");
            bindContinueWatching(cachedResume);
            bindPosterRow(sectionLatestMovies, rowLatestMovies, cachedMovies);
            bindPosterRow(sectionLatestSeries, rowLatestSeries, cachedSeries);
        } else if ("Continue".equals(chipLabel)) {
            bindContinueWatching(cachedResume);
            sectionLatestMovies.setVisibility(View.GONE);
            sectionLatestSeries.setVisibility(View.GONE);
        } else {
            sectionContinueWatching.setVisibility(View.GONE);
            tvMoviesRowHeading.setText(chipLabel + " Movies");
            bindPosterRow(sectionLatestMovies, rowLatestMovies, filterByGenre(cachedMovies, chipLabel));
            bindPosterRow(sectionLatestSeries, rowLatestSeries, filterByGenre(cachedSeries, chipLabel));
        }
    }

    private List<JSONObject> filterByGenre(List<JSONObject> source, String genre) {
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject item : source) {
            JSONArray g = item.optJSONArray("Genres");
            if (g != null) {
                for (int i = 0; i < g.length(); i++) {
                    if (genre.equalsIgnoreCase(g.optString(i))) {
                        out.add(item);
                        break;
                    }
                }
            }
        }
        return out;
    }

    private JSONObject pickHeroMovie(List<JSONObject> movies) {
        if (movies == null || movies.isEmpty()) return null;
        for (JSONObject m : movies) {
            JSONObject userData = m.optJSONObject("UserData");
            if (userData == null || !userData.optBoolean("Played", false)) return m;
        }
        return movies.get(0);
    }

    private void renderOfflineState() {
        if (!isAdded()) return;
        tvHeroSpecBadge.setText("OFFLINE");
        tvHeroMeta.setText("No Jellyfin host reachable");
        tvHeroTitle.setText("Library Offline");
        tvHeroOverview.setText("Connect to your Jellyfin server or switch directly to Live TV on the left rail.");
        offlineStatePanel.setVisibility(View.VISIBLE);
    }

    private void bindHero(JSONObject item) {
        featuredItem = item;
        if (item == null) {
            tvHeroSpecBadge.setText("READY");
            tvHeroMeta.setText("Library synced");
            tvHeroTitle.setText("Welcome to Vagabound");
            tvHeroOverview.setText("Browse your Jellyfin movies and series or launch Live TV.");
            return;
        }
        tvHeroSpecBadge.setText(NoireFormatters.extractStreamSpec(item));

        int year = item.optInt("ProductionYear", 0);
        String rating = item.optString("OfficialRating", "");
        String runtime = NoireFormatters.formatRuntime(item.optLong("RunTimeTicks", 0));
        StringBuilder meta = new StringBuilder();
        if (year > 0) meta.append(year);
        if (!rating.isEmpty()) {
            if (meta.length() > 0) meta.append(" · ");
            meta.append(rating);
        }
        if (!runtime.isEmpty()) {
            if (meta.length() > 0) meta.append(" · ");
            meta.append(runtime);
        }
        JSONArray genres = item.optJSONArray("Genres");
        if (genres != null && genres.length() > 0) {
            if (meta.length() > 0) meta.append(" · ");
            meta.append(genres.optString(0));
            if (genres.length() > 1) meta.append(" · ").append(genres.optString(1));
        }

        tvHeroMeta.setText(meta.length() > 0 ? meta.toString() : "Featured in Library");
        tvHeroTitle.setText(item.optString("Name", "Untitled"));
        tvHeroOverview.setText(item.optString("Overview", ""));

        heroSection.setAlpha(0.25f);
        heroSection.animate().alpha(1.0f).setDuration(260).start();

        String backdropUrl = NoireFormatters.resolveBackdropUrl(activeRepo, item);
        NoireImageLoader.load(ivHeroBackdrop, backdropUrl, 1280, 720);
        NoireMotion.startHeroAmbientDrift(ivHeroBackdrop);
    }

    private void bindContinueWatching(List<JSONObject> items) {
        rowContinueWatching.removeAllViews();
        if (items == null || items.isEmpty()) {
            sectionContinueWatching.setVisibility(View.GONE);
            return;
        }
        sectionContinueWatching.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (JSONObject item : items) {
            View card = inflater.inflate(R.layout.item_continue_card, rowContinueWatching, false);
            NoireMotion.attachFocusScale(card, 1.05f);
            ImageView thumb = card.findViewById(R.id.ivCardThumb);
            TextView fallback = card.findViewById(R.id.tvCardFallbackTitle);
            ProgressBar pb = card.findViewById(R.id.pbCardProgress);
            TextView title = card.findViewById(R.id.tvCardTitle);
            TextView subtitle = card.findViewById(R.id.tvCardSubtitle);

            JSONObject userData = item.optJSONObject("UserData");
            long posTicks = userData != null ? userData.optLong("PlaybackPositionTicks", 0) : 0;
            long runTicks = item.optLong("RunTimeTicks", 0);
            double pct = userData != null ? userData.optDouble("PlayedPercentage", 0.0) : 0.0;
            pb.setProgress((int) Math.round(pct));

            String seriesName = item.optString("SeriesName", "");
            String itemName = item.optString("Name", "Untitled");
            String remText = NoireFormatters.formatRemaining(runTicks, posTicks);
            if (!seriesName.isEmpty()) {
                title.setText(seriesName);
                int s = item.optInt("ParentIndexNumber", 0);
                int e = item.optInt("IndexNumber", 0);
                subtitle.setText(String.format(Locale.US, "S%d:E%d · %s", s, e, remText));
            } else {
                title.setText(itemName);
                subtitle.setText(remText);
            }

            String imgUrl = NoireFormatters.resolveLandscapeUrl(activeRepo, item);
            if (imgUrl != null) {
                fallback.setVisibility(View.GONE);
                NoireImageLoader.load(thumb, imgUrl, 340, 192);
            } else {
                fallback.setVisibility(View.VISIBLE);
                fallback.setText(title.getText());
            }

            card.setOnClickListener(v -> launchPlayback(item));
            rowContinueWatching.addView(card);
        }
    }

    private void bindPosterRow(LinearLayout section, LinearLayout row, List<JSONObject> items) {
        row.removeAllViews();
        if (items == null || items.isEmpty()) {
            section.setVisibility(View.GONE);
            return;
        }
        section.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (JSONObject item : items) {
            View card = inflater.inflate(R.layout.item_poster_card, row, false);
            NoireMotion.attachFocusScale(card, 1.06f);
            ImageView poster = card.findViewById(R.id.ivPoster);
            TextView fallback = card.findViewById(R.id.tvPosterFallback);
            TextView title = card.findViewById(R.id.tvPosterTitle);
            TextView ratingTv = card.findViewById(R.id.tvPosterRating);
            TextView metaLine = card.findViewById(R.id.tvPosterMetaLine);

            String name = item.optString("Name", "Untitled");
            title.setText(name);
            double rating = item.optDouble("CommunityRating", 0.0);
            ratingTv.setText(rating > 0 ? String.format(Locale.US, "%.1f", rating) : "");

            int year = item.optInt("ProductionYear", 0);
            String spec = NoireFormatters.extractStreamSpec(item);
            metaLine.setText(year > 0 ? (year + " · " + spec) : spec);

            String imgUrl = NoireFormatters.resolvePrimaryUrl(activeRepo, item);
            if (imgUrl != null) {
                fallback.setVisibility(View.GONE);
                NoireImageLoader.load(poster, imgUrl, 240, 360);
            } else {
                fallback.setVisibility(View.VISIBLE);
                fallback.setText(name);
            }

            card.setOnClickListener(v -> openDetail(item));
            row.addView(card);
        }
    }

    private void openDetail(JSONObject item) {
        Intent intent = new Intent(requireContext(), DetailActivity.class);
        intent.putExtra("item_id", item.optString("Id", ""));
        intent.putExtra("title", item.optString("Name", ""));
        startActivity(intent);
    }

    private void launchPlayback(JSONObject item) {
        if (activeRepo == null) return;
        Intent intent = new Intent(requireContext(), VodPlayerActivity.class);
        intent.putExtra("item_id", item.optString("Id", ""));
        intent.putExtra("title", item.optString("Name", ""));
        intent.putExtra("stream_url", activeRepo.getDirectStreamUrl(item.optString("Id", "")));
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        NoireMotion.stopHeroAmbientDrift(ivHeroBackdrop);
        if (executor != null) executor.shutdownNow();
        super.onDestroyView();
    }
}
