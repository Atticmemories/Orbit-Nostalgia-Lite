package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinRepository;
import com.vagabound.jellyfin.ServerSessionStore;
import org.json.JSONObject;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SearchFragment extends Fragment {
    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView tvSearchQueryDisplay;
    private TextView tvSearchCountBadge;
    private LinearLayout keyboardContainer;
    private FrameLayout cardTopResult;
    private ImageView ivTopResultBackdrop;
    private TextView tvTopResultTitle;
    private TextView tvTopResultMeta;
    private LinearLayout gridSearchResults;

    private final StringBuilder queryBuilder = new StringBuilder();
    private Runnable pendingSearch;
    private JellyfinRepository activeRepo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionStore = new ServerSessionStore(requireContext());
        executor = Executors.newSingleThreadExecutor();

        tvSearchQueryDisplay = view.findViewById(R.id.tvSearchQueryDisplay);
        tvSearchCountBadge = view.findViewById(R.id.tvSearchCountBadge);
        keyboardContainer = view.findViewById(R.id.keyboardContainer);
        cardTopResult = view.findViewById(R.id.cardTopResult);
        ivTopResultBackdrop = view.findViewById(R.id.ivTopResultBackdrop);
        tvTopResultTitle = view.findViewById(R.id.tvTopResultTitle);
        tvTopResultMeta = view.findViewById(R.id.tvTopResultMeta);
        gridSearchResults = view.findViewById(R.id.gridSearchResults);

        buildTvKeyboard();
        loadInitialSuggestions();
    }

    private void buildTvKeyboard() {
        String[][] rows = {
                {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
                {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
                {"A", "S", "D", "F", "G", "H", "J", "K", "L"},
                {"Z", "X", "C", "V", "B", "N", "M"}
        };
        float d = getResources().getDisplayMetrics().density;
        int keyH = (int) (40 * d);
        int gap = (int) (5 * d);

        for (String[] rowKeys : rows) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = gap;

            for (int i = 0; i < rowKeys.length; i++) {
                final String ch = rowKeys[i];
                TextView btn = new TextView(requireContext());
                btn.setText(ch);
                btn.setTextSize(14);
                btn.setGravity(Gravity.CENTER);
                btn.setTextColor(getResources().getColor(R.color.noire_on_surface));
                btn.setBackgroundResource(R.drawable.bg_noire_key);
                btn.setFocusable(true);
                btn.setFocusableInTouchMode(true);
                btn.setOnClickListener(v -> appendChar(ch));

                LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, keyH, 1f);
                klp.rightMargin = (i == rowKeys.length - 1) ? 0 : gap;
                row.addView(btn, klp);
            }
            keyboardContainer.addView(row, rlp);
        }

        // Utility Row: SPACE | BACKSPACE | CLEAR (matches Stitch search/code.html)
        LinearLayout utilRow = new LinearLayout(requireContext());
        utilRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ulp.topMargin = (int) (4 * d);

        addUtilityKey(utilRow, "SPACE", 1.2f, gap, keyH, v -> appendChar(" "));
        addUtilityKey(utilRow, "BACKSPACE", 1.4f, gap, keyH, v -> backspace());
        addUtilityKey(utilRow, "CLEAR", 1.0f, 0, keyH, v -> clearQuery());
        keyboardContainer.addView(utilRow, ulp);
    }

    private void addUtilityKey(LinearLayout row, String label, float weight, int rightMargin, int height, View.OnClickListener l) {
        TextView btn = new TextView(requireContext());
        btn.setText(label);
        btn.setTextSize(11);
        btn.setGravity(Gravity.CENTER);
        btn.setTextColor(getResources().getColor(R.color.noire_on_surface));
        btn.setBackgroundResource(R.drawable.bg_noire_key);
        btn.setFocusable(true);
        btn.setFocusableInTouchMode(true);
        btn.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, height, weight);
        lp.rightMargin = rightMargin;
        row.addView(btn, lp);
    }

    private void appendChar(String ch) {
        if (queryBuilder.length() >= 32) return;
        queryBuilder.append(ch);
        onQueryUpdated();
    }

    private void backspace() {
        if (queryBuilder.length() > 0) {
            queryBuilder.deleteCharAt(queryBuilder.length() - 1);
            onQueryUpdated();
        }
    }

    private void clearQuery() {
        queryBuilder.setLength(0);
        onQueryUpdated();
    }

    private void onQueryUpdated() {
        String q = queryBuilder.toString();
        if (q.isEmpty()) {
            tvSearchQueryDisplay.setText("TYPE TO SEARCH...");
            tvSearchQueryDisplay.setTextColor(getResources().getColor(R.color.noire_muted));
            tvSearchCountBadge.setText("");
            loadInitialSuggestions();
            return;
        }
        tvSearchQueryDisplay.setText(q + "|");
        tvSearchQueryDisplay.setTextColor(getResources().getColor(R.color.noire_brand_white));

        if (pendingSearch != null) mainHandler.removeCallbacks(pendingSearch);
        pendingSearch = () -> executeSearch(q.trim());
        mainHandler.postDelayed(pendingSearch, 280);
    }

    private void loadInitialSuggestions() {
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) return;
            JellyfinRepository repo = sessionStore.createRepository();
            if (repo == null) return;
            activeRepo = repo;
            try {
                List<JSONObject> latest = repo.getLatestItems("Movie,Series", 12);
                mainHandler.post(() -> {
                    if (isAdded()) renderResults(latest);
                });
            } catch (Exception ignored) {}
        });
    }

    private void executeSearch(String term) {
        if (term.isEmpty()) return;
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) return;
            JellyfinRepository repo = sessionStore.createRepository();
            if (repo == null) return;
            activeRepo = repo;
            try {
                List<JSONObject> results = repo.searchItems(term);
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    tvSearchCountBadge.setText(results.size() + " FOUND");
                    renderResults(results);
                });
            } catch (Exception ignored) {}
        });
    }

    private void renderResults(List<JSONObject> items) {
        gridSearchResults.removeAllViews();
        if (items == null || items.isEmpty()) {
            cardTopResult.setVisibility(View.GONE);
            return;
        }

        JSONObject top = items.get(0);
        cardTopResult.setVisibility(View.VISIBLE);
        tvTopResultTitle.setText(top.optString("Name", "Untitled"));
        int year = top.optInt("ProductionYear", 0);
        String spec = NoireFormatters.extractStreamSpec(top);
        tvTopResultMeta.setText(year > 0 ? (year + " · " + spec) : spec);
        String topImg = NoireFormatters.resolveLandscapeUrl(activeRepo, top);
        NoireImageLoader.load(ivTopResultBackdrop, topImg, 720, 405);
        cardTopResult.setOnClickListener(v -> openDetail(top));

        final int cols = 3;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = (int) (18 * getResources().getDisplayMetrics().density);
                gridSearchResults.addView(row, rlp);
            }
            JSONObject item = items.get(i);
            View card = inflater.inflate(R.layout.item_poster_card, row, false);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.rightMargin = (i % cols == cols - 1) ? 0 : (int) (14 * getResources().getDisplayMetrics().density);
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
            int y = item.optInt("ProductionYear", 0);
            metaLine.setText(y > 0 ? String.valueOf(y) : item.optString("Type", ""));

            String imgUrl = NoireFormatters.resolvePrimaryUrl(activeRepo, item);
            if (imgUrl != null) {
                fallback.setVisibility(View.GONE);
                NoireImageLoader.load(poster, imgUrl, 220, 330);
            } else {
                fallback.setVisibility(View.VISIBLE);
                fallback.setText(name);
            }
            card.setOnClickListener(v -> openDetail(item));
            row.addView(card);
        }

        int rem = items.size() % cols;
        if (rem != 0 && row != null) {
            for (int pad = rem; pad < cols; pad++) {
                View spacer = new View(requireContext());
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
                slp.rightMargin = (pad == cols - 1) ? 0 : (int) (14 * getResources().getDisplayMetrics().density);
                row.addView(spacer, slp);
            }
        }
    }

    private void openDetail(JSONObject item) {
        Intent intent = new Intent(requireContext(), DetailActivity.class);
        intent.putExtra("item_id", item.optString("Id", ""));
        intent.putExtra("title", item.optString("Name", ""));
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        if (executor != null) executor.shutdownNow();
        super.onDestroyView();
    }
}
