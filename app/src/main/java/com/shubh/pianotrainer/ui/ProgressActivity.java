package com.shubh.pianotrainer.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Curriculum;
import com.shubh.pianotrainer.core.Exercise;
import com.shubh.pianotrainer.core.Lesson;
import com.shubh.pianotrainer.core.Progress;
import com.shubh.pianotrainer.core.ReviewScheduler;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class ProgressActivity extends BaseActivity {
    @Override
    protected int railItem() {
        return R.id.nav_progress;
    }

    @Override
    protected int maxContentWidthDp() {
        return 1100;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = scrollScreen("Progress");
        Progress p = Store.load(this);
        long today = Store.today();

        if (p.history.isEmpty()) {
            Ui.empty(this, root, R.drawable.ic_insights, "Your progress lives here",
                    "Finish Day 1 to see accuracy trends, tempo gains and when each skill comes back for review.");
            LinearLayout week = Ui.section(this, root, "Week one");
            addWeek(week, p);
            Ui.stagger(root);
            return;
        }

        LinearLayout stats = new LinearLayout(this);
        int vCount = 0, sCount = 0;
        for (Progress.Session s : p.history) {
            vCount += s.verifiedCount;
            sCount += s.selfCount;
        }
        stat(stats, String.valueOf(p.lessonsCompleted) + "/7", "Lessons", false);
        stat(stats, String.valueOf(vCount), "App-checked", true);
        stat(stats, String.valueOf(sCount), "Self-checked", true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        root.addView(stats, slp);

        LinearLayout colA = root, colB = root;
        if (isWide()) {
            LinearLayout row = new LinearLayout(this);
            row.setBaselineAligned(false);
            colA = new LinearLayout(this);
            colA.setOrientation(LinearLayout.VERTICAL);
            colB = new LinearLayout(this);
            colB.setOrientation(LinearLayout.VERTICAL);
            row.addView(colA, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            blp.setMarginStart(Ui.dp(this, 16));
            row.addView(colB, blp);
            root.addView(row);
        }
        LinearLayout trend = Ui.section(this, colA, "Accuracy trend");
        trend.addView(Ui.body(this, "App-checked average per session. Dips on new material are normal — that's the hard, useful kind of practice."));
        List<Double> vals = new ArrayList<>();
        for (Progress.Session s : p.history) if (s.verifiedCount > 0) vals.add(s.verifiedAvg);
        TrendChartView chart = new TrendChartView(this);
        chart.setValues(vals);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 160));
        clp.topMargin = Ui.dp(this, 12);
        trend.addView(chart, clp);

        addWeek(Ui.section(this, colA, "Week one"), p);

        LinearLayout skills = Ui.section(this, colB, "Skills & spaced review");
        skills.addView(Ui.body(this, "Strength grows (0–5) each time you recall a skill well; a weak review brings it back sooner."));
        for (Map.Entry<String, ReviewScheduler.SkillState> e : p.skills.entrySet()) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_skill, skills, false);
            String name = Curriculum.skillName(e.getKey());
            long in = e.getValue().dueDay - today;
            String when = in <= 0 ? "Due now" : in == 1 ? "Tomorrow" : "In " + in + " days";
            ((TextView) row.findViewById(R.id.name)).setText(name);
            ((LinearProgressIndicator) row.findViewById(R.id.bar)).setProgress(e.getValue().box);
            ((TextView) row.findViewById(R.id.chip)).setText(when);
            row.setContentDescription(name + ", strength " + e.getValue().box + " of 5, review " + when.toLowerCase(java.util.Locale.getDefault()));
            skills.addView(row);
        }

        Curriculum c = new Curriculum();
        Map<String, String> titles = new HashMap<>();
        for (Lesson l : c.lessons()) for (Exercise ex : l.exercises) titles.putIfAbsent(ex.id, ex.title);
        for (String s : Curriculum.SKILL_NAMES.keySet()) {
            Exercise r = c.review(s, new Random(0));
            if (r != null) titles.putIfAbsent(r.id, r.title);
        }
        for (PracticeSong song : PracticeSong.values()) titles.put(song.id(), song.title);
        LinearLayout ex = Ui.section(this, colA, "First try → best");
        ex.addView(Ui.body(this, "App-checked scores and tempo."));
        for (String id : p.firstScore.keySet()) {
            int fb = p.firstBpm.getOrDefault(id, 0), bb = p.bestBpm.getOrDefault(id, 0);
            Ui.row(this, ex, titles.getOrDefault(id, id), Ui.pct(p.firstScore.get(id)) + (fb > 0 ? " · " + fb : "")
                    + "  →  " + Ui.pct(p.bestScore.getOrDefault(id, 0.0)) + (bb > 0 ? " · " + bb + " BPM" : ""));
        }

        LinearLayout hist = Ui.section(this, colB, "Recent sessions");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("EEE d MMM");
        for (int i = p.history.size() - 1; i >= Math.max(0, p.history.size() - 14); i--) {
            Progress.Session s = p.history.get(i);
            Ui.row(this, hist, LocalDate.ofEpochDay(s.day).format(f) + " · " + (s.lessonDay > 0 ? "Day " + s.lessonDay : "Review"),
                    (s.verifiedCount > 0 ? Ui.pct(s.verifiedAvg) : "—") + (s.selfCount > 0 ? " · " + s.selfCount + " self" : ""));
        }
        TextView cal = Ui.body(this, "Timing calibration: " + (p.latencyMs == 0 ? "not yet measured" : p.latencyMs + " ms") + " · Stored only on this phone");
        cal.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), 0, 0);
        root.addView(cal);
        Ui.stagger(root);
    }

    private void addWeek(LinearLayout card, Progress p) {
        WeekPathView w = new WeekPathView(this);
        w.setDone(Math.min(7, p.lessonsCompleted), false);
        card.addView(w, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 44)));
    }

    private void stat(LinearLayout parent, String value, String label, boolean margin) {
        View s = LayoutInflater.from(this).inflate(R.layout.item_stat, parent, false);
        ((TextView) s.findViewById(R.id.value)).setText(value);
        ((TextView) s.findViewById(R.id.label)).setText(label);
        s.setContentDescription(label + ": " + value);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        if (margin) lp.setMarginStart(Ui.dp(this, 10));
        parent.addView(s, lp);
    }
}
