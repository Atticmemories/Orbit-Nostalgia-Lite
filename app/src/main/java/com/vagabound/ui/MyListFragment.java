package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import org.json.JSONObject;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyListFragment extends Fragment {
    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView tabSaved;
    private TextView tabContinue;
    private TextView tvStatus;
    private LinearLayout gridRows;
    private JellyfinRepository activeRepo;
    private boolean showSaved = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mylist, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        sessionStore = new ServerSessionStore(requireContext());
        executor = Executors.newSingleThreadExecutor();

        tabSaved = view.findViewById(R.id.tabMyListSaved);
        tabContinue = view.findViewById(R.id.tabMyListContinue);
        tvStatus = view.findViewById(R.id.tvMyListStatus);
        gridRows = view.findViewById(R.id.gridMyListRows);

        tabSaved.setOnClickListener(v -> selectTab(true));
        tabContinue.setOnClickListener(v -> selectTab(false));

        selectTab(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTabItems();
    }

    private void selectTab(boolean saved) {
        showSaved = saved;
        tabSaved.setSelected(saved);
        tabSaved.setTextColor(getResources().getColor(
                saved ? R.color.noire_on_brand_white : R.color.noire_on_surface));
        tabContinue.setSelected(!saved);
        tabContinue.setTextColor(getResources().getColor(
                !saved ? R.color.noire_on_brand_white : R.color.noire_on_surface));
        loadTabItems();
    }

    private void loadTabItems() {
        tvStatus.setText(showSaved ? "Loading Jellyfin favourites..." : "Loading resume queue...");
        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) {
                mainHandler.post(() -> {
                    if (isAdded()) tvStatus.setText("Jellyfin server unreachable.");
                });
                return;
            }
            JellyfinRepository repo = sessionStore.createRepository();
            if (repo == null) return;
            activeRepo = repo;
            try {
                List<JSONObject> items = showSaved ? repo.getFavoriteItems() : repo.getResumeItems(20);
                mainHandler.post(() -> {
                    if (!isAdded()) return;
                    if (items.isEmpty()) {
                        tvStatus.setText(showSaved
                                ? "No favourites yet. Open any movie or series and choose '+ Add to My List'."
                                : "No in-progress titles.");
                    } else {
                        tvStatus.setText(items.size() + " titles");
                    }
                    renderGrid(items);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (isAdded()) tvStatus.setText("Failed to load list: " + e.getMessage());
                });
            }
        });
    }

    private void renderGrid(List<JSONObject> items) {
        gridRows.removeAllViews();
        final int cols = 5;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = (int) (22 * getResources().getDisplayMetrics().density);
                gridRows.addView(row, rlp);
            }
            JSONObject item = items.get(i);
            View card = inflater.inflate(R.layout.item_poster_card, row, false);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.rightMargin = (i % cols == cols - 1) ? 0 : (int) (18 * getResources().getDisplayMetrics().density);
            card.setLayoutParams(clp);

            ImageView poster = card.findViewById(R.id.ivPoster);
            TextView fallback = card.findViewById(R.id.tvPosterFallback);
            TextView title = card.findViewById(R.id.tvPosterTitle);
            TextView ratingTv = card.findViewById(R.id.tvPosterRating);
            TextView metaLine = card.findViewById(R.id.tvPosterMetaLine);

            String name = item.optString("SeriesName", "");
            if (name.isEmpty()) name = item.optString("Name", "Untitled");
            title.setText(name);
            double rating = item.optDouble("CommunityRating", 0.0);
            ratingTv.setText(rating > 0 ? String.format(Locale.US, "%.1f", rating) : "");
            int year = item.optInt("ProductionYear", 0);
            metaLine.setText(year > 0 ? String.valueOf(year) : item.optString("Type", ""));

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
                String targetId = item.optString("SeriesId", "");
                if (targetId.isEmpty()) targetId = item.optString("Id", "");
                intent.putExtra("item_id", targetId);
                intent.putExtra("title", title.getText().toString());
                startActivity(intent);
            });
            row.addView(card);
        }

        int rem = items.size() % cols;
        if (rem != 0 && row != null) {
            for (int pad = rem; pad < cols; pad++) {
                View spacer = new View(requireContext());
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
                slp.rightMargin = (pad == cols - 1) ? 0 : (int) (18 * getResources().getDisplayMetrics().density);
                row.addView(spacer, slp);
            }
        }
    }

    @Override
    public void onDestroyView() {
        if (executor != null) executor.shutdownNow();
        super.onDestroyView();
    }
}
