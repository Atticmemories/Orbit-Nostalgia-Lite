package com.vagabound.ui;

import android.content.ComponentCallbacks2;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.ServerSessionStore;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ServerSessionStore sessionStore;
    private TextView tvConnectionPill;
    private TextView navHome, navBrowse, navLiveTv, navMyList, navSearch, navSettings;
    private List<TextView> railItems;
    private String currentTab = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionStore = new ServerSessionStore(this);

        if (!sessionStore.isAuthenticated()) {
            Intent setup = new Intent(this, QuickConnectActivity.class);
            startActivity(setup);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        tvConnectionPill = findViewById(R.id.tvConnectionPill);
        navHome = findViewById(R.id.navHome);
        navBrowse = findViewById(R.id.navBrowse);
        navLiveTv = findViewById(R.id.navLiveTv);
        navMyList = findViewById(R.id.navMyList);
        navSearch = findViewById(R.id.navSearch);
        navSettings = findViewById(R.id.navSettings);

        railItems = Arrays.asList(navHome, navBrowse, navLiveTv, navMyList, navSearch, navSettings);
        for (TextView item : railItems) {
            NoireMotion.attachFocusScale(item, 1.03f);
        }

        navHome.setOnClickListener(v -> navigateToTab("HOME"));
        navBrowse.setOnClickListener(v -> navigateToTab("BROWSE"));
        navMyList.setOnClickListener(v -> navigateToTab("MY_LIST"));
        navSearch.setOnClickListener(v -> navigateToTab("SEARCH"));
        navSettings.setOnClickListener(v -> navigateToTab("SETTINGS"));

        navLiveTv.setOnClickListener(v -> {
            Intent i = new Intent();
            i.setClassName(this, "org.daenyx.tv.MainActivity");
            startActivity(i);
        });

        navigateToTab("HOME");
        navHome.requestFocus();
    }

    public void navigateToTab(String tabKey) {
        TextView selectedView;
        Fragment fragment;
        switch (tabKey) {
            case "BROWSE":
                selectedView = navBrowse;
                fragment = new BrowseFragment();
                break;
            case "MY_LIST":
                selectedView = navMyList;
                fragment = new MyListFragment();
                break;
            case "SEARCH":
                selectedView = navSearch;
                fragment = new SearchFragment();
                break;
            case "SETTINGS":
                selectedView = navSettings;
                fragment = new SettingsFragment();
                break;
            default:
                tabKey = "HOME";
                selectedView = navHome;
                fragment = new HomeFragment();
                break;
        }

        for (TextView item : railItems) {
            boolean active = (item == selectedView);
            item.setSelected(active);
            item.setTextColor(getResources().getColor(
                    active ? R.color.noire_brand_white : R.color.noire_on_surface_variant));
        }

        if (tabKey.equals(currentTab)) return;
        currentTab = tabKey;
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.noire_frag_enter, R.anim.noire_frag_exit)
                .replace(R.id.contentContainer, fragment)
                .commit();
    }

    public void updateConnectionBadge(String reachableBaseUrl) {
        if (tvConnectionPill == null) return;
        if (reachableBaseUrl != null && !reachableBaseUrl.isEmpty()) {
            tvConnectionPill.setText("● " + reachableBaseUrl.replace("http://", ""));
            tvConnectionPill.setTextColor(getResources().getColor(R.color.noire_accent_emerald));
        } else {
            tvConnectionPill.setText("● OFFLINE");
            tvConnectionPill.setTextColor(getResources().getColor(R.color.noire_accent_crimson));
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            NoireImageLoader.trimMemory();
        }
    }
}
