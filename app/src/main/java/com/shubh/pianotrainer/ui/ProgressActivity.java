package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.shubh.pianotrainer.core.Curriculum;
import com.shubh.pianotrainer.core.Exercise;
import com.shubh.pianotrainer.core.Lesson;
import com.shubh.pianotrainer.core.Progress;
import com.shubh.pianotrainer.core.ReviewScheduler;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class ProgressActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Progress p = Store.load(this);
        long today = Store.today();
        Curriculum c = new Curriculum();
        ScrollView sv = new ScrollView(this);
        LinearLayout root = Ui.vertical(this);
        sv.addView(root);
        Ui.applyInsets(sv, Ui.dp(this, 16));

        root.addView(Ui.text(this, "Progress", 26, true));
        root.addView(Ui.text(this, "Everything here is stored only on this phone.\n", 13, false));

        LinearLayout sum = Ui.card(this);
        int vCount = 0, sCount = 0;
        for (Progress.Session s : p.history) {
            vCount += s.verifiedCount;
            sCount += s.selfCount;
        }
        sum.addView(Ui.text(this, "Lessons completed: " + p.lessonsCompleted + " of 7\nSessions: " + p.history.size()
                + "\nApp-checked tasks: " + vCount + "\nSelf-checked real-keyboard tasks: " + sCount
                + "\nTiming calibration: " + (p.latencyMs == 0 ? "not yet measured" : p.latencyMs + " ms"), 15, false));
        root.addView(sum);

        LinearLayout skills = Ui.card(this);
        skills.addView(Ui.text(this, "Skills & spaced review", 18, true));
        skills.addView(Ui.text(this, "Strength grows (0–5) each time you recall a skill well; a weak review brings it back sooner.\n", 13, false));
        if (p.skills.isEmpty()) skills.addView(Ui.text(this, "No skills yet — start Day 1.", 14, false));
        for (Map.Entry<String, ReviewScheduler.SkillState> e : p.skills.entrySet()) {
            long in = e.getValue().dueDay - today;
            String when = in <= 0 ? "due now" : in == 1 ? "tomorrow" : "in " + in + " days";
            skills.addView(Ui.text(this, "• " + Curriculum.skillName(e.getKey()) + " — strength " + e.getValue().box + "/5, review " + when, 14, false));
        }
        root.addView(skills);

        Map<String, String> titles = new HashMap<>();
        for (Lesson l : c.lessons()) for (Exercise ex : l.exercises) titles.putIfAbsent(ex.id, ex.title);
        for (String s : Curriculum.SKILL_NAMES.keySet()) {
            Exercise r = c.review(s, new Random(0));
            if (r != null) titles.putIfAbsent(r.id, r.title);
        }
        LinearLayout ex = Ui.card(this);
        ex.addView(Ui.text(this, "First try → best (app-checked)", 18, true));
        if (p.firstScore.isEmpty()) ex.addView(Ui.text(this, "Scores appear after your first session.", 14, false));
        for (String id : p.firstScore.keySet()) {
            int fb = p.firstBpm.getOrDefault(id, 0), bb = p.bestBpm.getOrDefault(id, 0);
            String line = "• " + titles.getOrDefault(id, id) + ": " + Ui.pct(p.firstScore.get(id)) + (fb > 0 ? " @" + fb : "")
                    + " → " + Ui.pct(p.bestScore.getOrDefault(id, 0.0)) + (bb > 0 ? " @" + bb + " BPM" : "");
            ex.addView(Ui.text(this, line, 14, false));
        }
        root.addView(ex);

        LinearLayout hist = Ui.card(this);
        hist.addView(Ui.text(this, "Recent sessions", 18, true));
        if (p.history.isEmpty()) hist.addView(Ui.text(this, "None yet.", 14, false));
        for (int i = p.history.size() - 1; i >= Math.max(0, p.history.size() - 14); i--) {
            Progress.Session s = p.history.get(i);
            hist.addView(Ui.text(this, "• " + LocalDate.ofEpochDay(s.day) + " — " + (s.lessonDay > 0 ? "Day " + s.lessonDay : "Review")
                    + ": app-checked " + Ui.pct(s.verifiedAvg) + " (" + s.verifiedCount + ")"
                    + (s.selfCount > 0 ? ", self-checked " + s.selfCount : ""), 14, false));
        }
        root.addView(hist);
        setContentView(sv);
    }
}
