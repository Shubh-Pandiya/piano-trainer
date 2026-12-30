package com.shubh.pianotrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Curriculum;
import com.shubh.pianotrainer.core.Lesson;
import com.shubh.pianotrainer.core.Progress;
import com.shubh.pianotrainer.core.ReviewScheduler;
import com.shubh.pianotrainer.core.SessionPlanner;
import com.shubh.pianotrainer.update.UpdateManager;
import java.util.Calendar;

public final class MainActivity extends BaseActivity {
    private final Curriculum curriculum = new Curriculum();
    private WeekPathView week;
    private boolean animated;

    @Override
    protected int railItem() {
        return R.id.nav_home;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!Prefs.onboarded(this)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        PianoSynth.get(this); // synthesise tones early so the first lesson starts instantly
        setContentView(R.layout.activity_main);
        Ui.insets(findViewById(R.id.scroll), true, false);
        ((androidx.core.widget.NestedScrollView) findViewById(R.id.scroll)).setClipToPadding(true);
        Ui.insets(findViewById(R.id.content), false, true);
        week = new WeekPathView(this);
        ((FrameLayout) findViewById(R.id.weekHolder)).addView(week,
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 44)));
        findViewById(R.id.settings).setVisibility(hasRail() ? View.GONE : View.VISIBLE);
        findViewById(R.id.settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.updateOpen).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        tool(R.id.toolFree, R.drawable.ic_piano, "Free play", "Explore the keyboard", v -> {
            Intent i = new Intent(this, LessonActivity.class);
            i.putExtra(LessonActivity.EXTRA_FREE, true);
            startActivity(i);
        });
        tool(R.id.toolStudio, R.drawable.ic_headphones, "Practice studio", "12 classic songs · sargam · piano mic · recording",
                v -> startActivity(new Intent(this, StudioActivity.class)));
        tool(R.id.toolProgress, R.drawable.ic_insights, "Progress", "Scores, tempo, reviews",
                v -> startActivity(new Intent(this, ProgressActivity.class)));
        tool(R.id.toolKeyboard, R.drawable.ic_music_note, "Real keyboard", "Posture & transfer",
                v -> InfoActivity.open(this, InfoActivity.KEYBOARD));
        tool(R.id.toolScience, R.drawable.ic_lightbulb, "The method", "Why this works",
                v -> InfoActivity.open(this, InfoActivity.METHOD));
    }

    private void tool(int id, int icon, String title, String caption, View.OnClickListener l) {
        View t = findViewById(id);
        ((ImageView) t.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) t.findViewById(R.id.title)).setText(title);
        ((TextView) t.findViewById(R.id.caption)).setText(caption);
        t.setContentDescription(title + ". " + caption);
        t.setOnClickListener(l);
    }

    private void stat(int id, String value, String label) {
        View s = findViewById(id);
        ((TextView) s.findViewById(R.id.value)).setText(value);
        ((TextView) s.findViewById(R.id.label)).setText(label);
        s.setContentDescription(label + ": " + value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    protected void onUpdateStateChanged() {
        render();
    }

    private void render() {
        if (isFinishing() || isDestroyed()) return;
        Progress p = Store.load(this);
        long today = Store.today();
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        ((TextView) findViewById(R.id.greeting)).setText(hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening");

        UpdateManager.Available up = UpdateManager.cachedAvailable(this);
        findViewById(R.id.updateCard).setVisibility(up != null ? View.VISIBLE : View.GONE);
        if (up != null) ((TextView) findViewById(R.id.updateText)).setText("Version " + up.versionName + " is ready to review");

        int next = p.lessonsCompleted + 1;
        int due = SessionPlanner.dueSkills(p, today).size();
        Lesson lesson = curriculum.lesson(next);
        TextView overline = findViewById(R.id.heroOverline), title = findViewById(R.id.heroTitle),
                goal = findViewById(R.id.heroGoal), meta1 = findViewById(R.id.heroMeta1), meta2 = findViewById(R.id.heroMeta2),
                note = findViewById(R.id.heroNote);
        MaterialButton start = findViewById(R.id.heroStart);
        week.setDone(Math.min(7, p.lessonsCompleted), true);
        boolean learnedToday = p.lastLessonEpochDay == today;
        if (lesson != null) {
            overline.setText("Day " + next + " of 7");
            title.setText(lesson.title);
            goal.setText(lesson.goal);
            meta1.setText("≈ 10 min");
            meta2.setVisibility(due > 0 ? View.VISIBLE : View.GONE);
            meta2.setText(Math.min(due, 3) + (Math.min(due, 3) == 1 ? " review" : " reviews"));
            note.setVisibility(learnedToday ? View.VISIBLE : View.GONE);
            note.setText("You've learned something new today. Sleep helps lock in new movements — a short review is the best next step, but you can start early.");
            start.setText(learnedToday ? "Start Day " + next + " early" : "Start Day " + next);
            start.setOnClickListener(v -> {
                Haptics.confirm(v);
                Intent i = new Intent(this, LessonActivity.class);
                i.putExtra(LessonActivity.EXTRA_DAY, next);
                startActivity(i);
            });
            start.setVisibility(View.VISIBLE);
        } else {
            overline.setText("Week one complete");
            title.setText("Keep it alive");
            goal.setText("Short daily reviews bring shaky skills back soon and solid ones later, so you keep what you've built.");
            meta1.setText("7 of 7 days");
            meta2.setVisibility(View.GONE);
            note.setVisibility(View.GONE);
            start.setText("Start review");
            start.setOnClickListener(v -> startActivity(new Intent(this, LessonActivity.class)));
        }

        int strong = 0;
        for (ReviewScheduler.SkillState s : p.skills.values()) if (s.box >= 2) strong++;
        double recent = 0;
        int n = 0;
        for (int i = p.history.size() - 1; i >= 0 && n < 3; i--) {
            Progress.Session s = p.history.get(i);
            if (s.verifiedCount > 0) { recent += s.verifiedAvg; n++; }
        }
        stat(R.id.stat1, String.valueOf(p.history.size()), p.history.size() == 1 ? "Session" : "Sessions");
        stat(R.id.stat2, n == 0 ? "—" : Ui.pct(recent / n), "Accuracy");
        stat(R.id.stat3, strong + "/" + p.skills.size(), "Strong skills");

        TextView reviewSub = findViewById(R.id.reviewSub);
        MaterialButton reviewStart = findViewById(R.id.reviewStart);
        ImageView reviewIcon = findViewById(R.id.reviewIcon);
        if (p.skills.isEmpty()) {
            reviewSub.setText("Unlocks after Day 1");
            reviewIcon.setImageResource(R.drawable.ic_lock);
            reviewStart.setEnabled(false);
        } else {
            reviewSub.setText(due > 0 ? due + (due == 1 ? " skill due" : " skills due") + " · mixed set · 5–8 min"
                    : "Nothing due · optional mixed set");
            reviewIcon.setImageResource(R.drawable.ic_replay);
            reviewStart.setEnabled(true);
            reviewStart.setOnClickListener(v -> startActivity(new Intent(this, LessonActivity.class)));
        }

        findViewById(R.id.planCard).setVisibility(p.practicePlan.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.planText)).setText(p.practicePlan);
        ((TextView) findViewById(R.id.version)).setText("Version " + BuildConfig.VERSION_NAME + " · Offline · No account");

        if (!animated) {
            animated = true;
            Ui.stagger((LinearLayout) findViewById(R.id.content));
        }
    }
}
