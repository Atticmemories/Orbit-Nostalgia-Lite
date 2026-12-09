package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.ServerSessionStore;

/**
 * Hosts secondary rail destinations inside MainActivity so the NOIRE left rail
 * stays persistent across all top-level navigation.
 */
public class RailSectionFragment extends Fragment {
    private static final String ARG_SECTION = "section";

    public static RailSectionFragment newInstance(String section) {
        RailSectionFragment f = new RailSectionFragment();
        Bundle b = new Bundle();
        b.putString(ARG_SECTION, section);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        String section = getArguments() != null ? getArguments().getString(ARG_SECTION, "BROWSE") : "BROWSE";
        ServerSessionStore store = new ServerSessionStore(requireContext());

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.noire_bg_lowest));
        root.setPadding(48, 36, 48, 36);

        TextView header = new TextView(requireContext());
        header.setTextSize(28);
        header.setTextColor(getResources().getColor(R.color.noire_brand_white));
        root.addView(header);

        TextView sub = new TextView(requireContext());
        sub.setTextSize(15);
        sub.setTextColor(getResources().getColor(R.color.noire_on_surface_variant));
        sub.setPadding(0, 8, 0, 28);
        root.addView(sub);

        if ("SETTINGS".equals(section)) {
            header.setText("Settings & Connection");
            sub.setText("Active Jellyfin: " + store.getActiveUrl()
                    + "  |  Primary: " + store.getPrimaryUrl()
                    + "  |  Fallback: " + store.getFallbackUrl());

            addActionButton(root, "Quick Connect / Switch Server IP", v -> {
                Intent i = new Intent(requireContext(), QuickConnectActivity.class);
                i.putExtra(QuickConnectActivity.EXTRA_FORCE_SETUP, true);
                startActivity(i);
            });
            addActionButton(root, "Run Daenyx Hardware & Green-Line Diagnostics", v ->
                    startActivity(new Intent(requireContext(), DiagnosticActivity.class)));
            addActionButton(root, "Sign Out of Jellyfin", v -> {
                store.clearAuth();
                Intent i = new Intent(requireContext(), QuickConnectActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                requireActivity().finish();
            });
        } else if ("BROWSE".equals(section)) {
            header.setText("Movies & Series");
            sub.setText("Full catalog grid with alphabetical & genre filters (Milestone 2).");
            addActionButton(root, "Open Catalog View", v ->
                    startActivity(new Intent(requireContext(), BrowseActivity.class)));
        } else if ("MY_LIST".equals(section)) {
            header.setText("My List");
            sub.setText("Jellyfin Favourites synced to your account (Milestone 2).");
            addActionButton(root, "Open Favourites", v ->
                    startActivity(new Intent(requireContext(), MyListActivity.class)));
        } else {
            header.setText("Search Library");
            sub.setText("Debounced Jellyfin search across movies, series, and cast (Milestone 2).");
            addActionButton(root, "Open Search", v ->
                    startActivity(new Intent(requireContext(), SearchActivity.class)));
        }

        return root;
    }

    private void addActionButton(LinearLayout parent, String label, View.OnClickListener listener) {
        TextView btn = new TextView(requireContext());
        btn.setText(label);
        btn.setTextSize(15);
        btn.setTextColor(getResources().getColor(R.color.noire_on_surface));
        btn.setBackgroundResource(R.drawable.bg_noire_btn_secondary);
        btn.setGravity(Gravity.CENTER_VERTICAL);
        btn.setPadding(28, 0, 28, 0);
        btn.setFocusable(true);
        btn.setFocusableInTouchMode(true);
        btn.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, (int) (46 * getResources().getDisplayMetrics().density));
        lp.bottomMargin = 14;
        parent.addView(btn, lp);
    }
}
