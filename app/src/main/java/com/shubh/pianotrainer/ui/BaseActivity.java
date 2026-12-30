package com.shubh.pianotrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigationrail.NavigationRailView;
import com.shubh.pianotrainer.R;

/**
 * Edge-to-edge base for every screen. On wide windows (tablets in landscape, e.g. a 13" tab) top-level
 * screens get a Material navigation rail instead of relying on back navigation.
 */
public abstract class BaseActivity extends AppCompatActivity {
    private NavigationRailView rail;
    private boolean resumed;

    @Override
    protected void onCreate(Bundle b) {
        EdgeToEdge.enable(this);
        super.onCreate(b);
    }

    /** Rail destination this screen represents, or 0 for screens without a rail (lesson, onboarding). */
    protected int railItem() {
        return 0;
    }

    protected boolean isWide() {
        return getResources().getConfiguration().screenWidthDp >= 840;
    }

    protected boolean hasRail() {
        return rail != null;
    }

    @Override
    public void setContentView(int layoutResID) {
        if (railItem() == 0 || !isWide()) {
            super.setContentView(layoutResID);
            return;
        }
        LinearLayout row = new LinearLayout(this);
        row.setId(R.id.railRow);
        rail = new NavigationRailView(this);
        rail.inflateMenu(R.menu.rail);
        rail.addHeaderView(getLayoutInflater().inflate(R.layout.view_rail_header, rail, false));
        rail.setMenuGravity(android.view.Gravity.CENTER_VERTICAL);
        rail.setLabelVisibilityMode(com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_LABELED);
        rail.setSelectedItemId(railItem());
        rail.setOnItemSelectedListener(item -> {
            if (item.getItemId() != railItem()) navigate(item.getItemId());
            return false;
        });
        row.addView(rail, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View content = getLayoutInflater().inflate(layoutResID, row, false);
        row.addView(content, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        super.setContentView(row);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rail != null) rail.getMenu().findItem(railItem()).setChecked(true);
        resumed = true;
        UpdatePrompter.onResume(this);
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    boolean isResumedNow() {
        return resumed;
    }

    /** Lessons, onboarding and the Updates screen itself are never interrupted by the update dialog. */
    protected boolean allowsUpdatePrompt() {
        return true;
    }

    /** Called after a background update check finishes, e.g. to refresh a banner. */
    protected void onUpdateStateChanged() {}

    private void navigate(int id) {
        Intent i;
        if (id == R.id.nav_home) {
            i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        } else if (id == R.id.nav_progress) {
            i = new Intent(this, ProgressActivity.class);
        } else if (id == R.id.nav_keyboard) {
            i = InfoActivity.intent(this, InfoActivity.KEYBOARD);
        } else if (id == R.id.nav_method) {
            i = InfoActivity.intent(this, InfoActivity.METHOD);
        } else {
            i = new Intent(this, SettingsActivity.class);
        }
        startActivity(i);
        if (!(this instanceof MainActivity)) finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /** For toolbar + scroll screens built on activity_scroll.xml. Wide windows centre a readable column. */
    protected LinearLayout scrollScreen(String title) {
        setContentView(R.layout.activity_scroll);
        MaterialToolbar tb = findViewById(R.id.toolbar);
        tb.setTitle(title);
        if (hasRail()) tb.setNavigationIcon(null);
        else tb.setNavigationOnClickListener(v -> finish());
        Ui.insets(tb, true, false);
        LinearLayout content = findViewById(R.id.content);
        Ui.insets(content, false, true);
        int max = maxContentWidthDp();
        if (max > 0) {
            View scroll = findViewById(R.id.scroll);
            scroll.addOnLayoutChangeListener((v, l, t, r, btm, ol, ot, or, ob) -> {
                int w = r - l, cap = Ui.dp(this, max);
                int pad = Math.max(Ui.dp(this, 20), (w - cap) / 2);
                if (content.getPaddingLeft() != pad) {
                    content.setPadding(pad, content.getPaddingTop(), pad, content.getPaddingBottom());
                }
            });
        }
        return content;
    }

    /** Max readable width for scroll screens, or 0 for full width. */
    protected int maxContentWidthDp() {
        return 760;
    }
}
