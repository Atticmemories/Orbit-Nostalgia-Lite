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
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinRepository;
import com.vagabound.jellyfin.ServerSessionStore;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BrowseFragment extends Fragment {
    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView btnBrowseTypeToggle;
    private TextView btnBrowseSort;
    private LinearLayout rowBrowseGenres;
    private TextView tvBrowseStatus;
    private LinearLayout gridBrowseRows;

    private JellyfinRepository activeRepo;
    private List<JSONObject> allItems = new ArrayList<>();
    private String selectedGenre = "All";
    private String selectedType = "All"; // All, Movie, Series
    private boolean sortByRating = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_browse, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionStore = new ServerSessionStore(requireContext());
        executor = Executors.newSingleThreadExecutor();

        btnBrowseTypeToggle = view.findViewById(R.id.btnBrowseTypeToggle);
        btnBrowseSort = view.findViewById(R.id.btnBrowseSort);
        rowBrowseGenres = view.findViewById(R.id.rowBrowseGenres);
        tvBrowseStatus = view.findViewById(R.id.tvBrowseStatus);
        gridBrowseRows = view.findViewById(R.id.gridBrowseRows);

        btnBrowseTypeToggle.setOnClickListener(v -> {
            if ("All".equals(selectedType)) selectedType = "Movie";
            else if ("Movie".equals(selectedType)) selectedType = "Series";
            else selectedType = "All";
            btnBrowseTypeToggle.setText("Type: " + ("Movie".equals(selectedType) ? "Movies" : selectedType));
            renderFilteredGrid();
        });

        btnBrowseSort.setOnClickListener(v -> {
            sortByRating = !sortByRating;
            btnBrowseSort.setText(sortByRating ? "Sort: Rating" : "Sort: A–Z");
            renderFilteredGrid();
        });

        loadLibrary();
    }

    private void loadLibrary() {
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) {
                mainHandler.post(() -> {
                    if (isAdded()) tvBrowseStatus.setText("Jellyfin server unreachable.");
                });
                return;
            }
            JellyfinRepository repo = sessionStore.createRepository();
            if (repo == null) return;
            activeRepo = repo;
            try {
                allItems = repo.getItems(null, "Movie,Series");
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    buildGenreChips();
                    renderFilteredGrid();
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (isAdded()) tvBrowseStatus.setText("Failed to load catalog: " + e.getMessage());
                });
            }
        });
    }

    private void buildGenreChips() {
        rowBrowseGenres.removeAllViews();
        Set<String> genres = new LinkedHashSet<>();
        genres.add("All");
        for (JSONObject item : allItems) {
            JSONArray arr = item.optJSONArray("Genres");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    String g = arr.optString(i, "");
                    if (!g.isEmpty()) genres.add(g);
                }
            }
        }
        for (String genre : genres) {
            TextView chip = new TextView(requireContext());
            chip.setText(genre);
            chip.setTextSize(13);
            chip.setGravity(Gravity.CENTER);
            chip.setBackgroundResource(R.drawable.bg_noire_chip);
            chip.setFocusable(true);
            chip.setFocusableInTouchMode(true);
            boolean active = genre.equals(selectedGenre);
            chip.setSelected(active);
            chip.setTextColor(getResources().getColor(
                    active ? R.color.noire_on_brand_white : R.color.noire_on_surface));
            int padH = (int) (18 * getResources().getDisplayMetrics().density);
            int height = (int) (36 * getResources().getDisplayMetrics().density);
            chip.setPadding(padH, 0, padH, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height);
            lp.rightMargin = (int) (10 * getResources().getDisplayMetrics().density);
            chip.setOnClickListener(v -> {
                selectedGenre = genre;
                for (int i = 0; i < rowBrowseGenres.getChildCount(); i++) {
                    TextView tv = (TextView) rowBrowseGenres.getChildAt(i);
                    boolean isSel = genre.equals(tv.getText().toString());
                    tv.setSelected(isSel);
                    tv.setTextColor(getResources().getColor(
                            isSel ? R.color.noire_on_brand_white : R.color.noire_on_surface));
                }
                renderFilteredGrid();
            });
            rowBrowseGenres.addView(chip, lp);
        }
    }

    private void renderFilteredGrid() {
        gridBrowseRows.removeAllViews();
        List<JSONObject> filtered = new ArrayList<>();
        for (JSONObject item : allItems) {
            if (!"All".equals(selectedType) && !selectedType.equalsIgnoreCase(item.optString("Type", ""))) {
                continue;
            }
            if (!"All".equals(selectedGenre)) {
                JSONArray g = item.optJSONArray("Genres");
                boolean match = false;
                if (g != null) {
                    for (int i = 0; i < g.length(); i++) {
                        if (selectedGenre.equalsIgnoreCase(g.optString(i))) {
                            match = true;
                            break;
                        }
                    }
                }
                if (!match) continue;
            }
            filtered.add(item);
        }

        if (sortByRating) {
            Collections.sort(filtered, (a, b) -> Double.compare(
                    b.optDouble("CommunityRating", 0.0), a.optDouble("CommunityRating", 0.0)));
        } else {
            Collections.sort(filtered, (a, b) -> a.optString("Name", "")
                    .compareToIgnoreCase(b.optString("Name", "")));
        }

        tvBrowseStatus.setText(filtered.size() + " titles in library");

        final int cols = 5;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        LinearLayout currentRow = null;

        for (int i = 0; i < filtered.size(); i++) {
            if (i % cols == 0) {
                currentRow = new LinearLayout(requireContext());
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = (int) (22 * getResources().getDisplayMetrics().density);
                gridBrowseRows.addView(currentRow, rlp);
            }
            JSONObject item = filtered.get(i);
            View card = inflater.inflate(R.layout.item_poster_card, currentRow, false);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.rightMargin = (i % cols == cols - 1) ? 0 : (int) (18 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(clp);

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

            card.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), DetailActivity.class);
                intent.putExtra("item_id", item.optString("Id", ""));
                intent.putExtra("title", name);
                startActivity(intent);
            });
            currentRow.addView(card);
        }

        // Pad last row so grid columns stay aligned
        int rem = filtered.size() % cols;
        if (rem != 0 && currentRow != null) {
            for (int pad = rem; pad < cols; pad++) {
                View spacer = new View(requireContext());
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
                slp.rightMargin = (pad == cols - 1) ? 0 : (int) (18 * getResources().getDisplayMetrics().density);
                currentRow.addView(spacer, slp);
            }
        }
    }

    @Override
    public void onDestroyView() {
        if (executor != null) executor.shutdownNow();
        super.onDestroyView();
    }
}
