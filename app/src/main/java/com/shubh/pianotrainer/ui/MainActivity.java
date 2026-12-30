package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.shubh.pianotrainer.BuildConfig;
import com.shubh.pianotrainer.core.Curriculum;
import com.shubh.pianotrainer.core.Lesson;
import com.shubh.pianotrainer.core.Progress;
import com.shubh.pianotrainer.core.SessionPlanner;
import com.shubh.pianotrainer.update.UpdateManager;

public final class MainActivity extends Activity {
    private final Curriculum curriculum = new Curriculum();
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        PianoSynth.get(this); // start synthesising tones early
        ScrollView sv = new ScrollView(this);
        content = Ui.vertical(this);
        sv.addView(content);
        Ui.applyInsets(sv, Ui.dp(this, 16));
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        UpdateManager.checkIfDue(this, this::render);
    }

    private void render() {
        if (isFinishing() || isDestroyed()) return;
        content.removeAllViews();
        Progress p = Store.load(this);
        long today = Store.today();

        content.addView(Ui.text(this, "Piano Trainer", 28, true));
        content.addView(Ui.text(this, "Short, active sessions with instant feedback. Works offline, no account.\n", 14, false));

        UpdateManager.Available up = UpdateManager.cachedAvailable(this);
        if (up != null) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, "Update available: " + up.versionName, 16, true));
            c.addView(Ui.button(this, "Review update", v -> startActivity(new Intent(this, UpdateActivity.class))));
            content.addView(c);
        }

        int next = p.lessonsCompleted + 1;
        int due = SessionPlanner.dueSkills(p, today).size();
        LinearLayout today1 = Ui.card(this);
        Lesson lesson = curriculum.lesson(next);
        if (lesson != null) {
            today1.addView(Ui.text(this, "Day " + next + " of 7 · " + lesson.title, 18, true));
            today1.addView(Ui.text(this, lesson.goal + "\nAbout 10 minutes" + (due > 0 ? " · includes " + Math.min(due, 3) + " quick review(s)" : "") + ".", 14, false));
            boolean learnedToday = p.lastLessonEpochDay == today;
            if (learnedToday) {
                today1.addView(Ui.text(this, "\nYou've already learned something new today. Sleep helps consolidate new motor skills, "
                        + "so a short review is the best next step — but you can start early if you like.", 13, false));
            }
            Button start = Ui.button(this, learnedToday ? "Start Day " + next + " early" : "Start Day " + next, v -> {
                Intent i = new Intent(this, LessonActivity.class);
                i.putExtra(LessonActivity.EXTRA_DAY, next);
                startActivity(i);
            });
            today1.addView(start);
        } else {
            today1.addView(Ui.text(this, "Week one complete 🎉", 18, true));
            today1.addView(Ui.text(this, "Keep skills alive with short daily review sessions. The app brings back shaky skills soon "
                    + "and solid ones later.", 14, false));
        }
        content.addView(today1);

        LinearLayout rev = Ui.card(this);
        rev.addView(Ui.text(this, "Review & mix", 18, true));
        if (p.skills.isEmpty()) {
            rev.addView(Ui.text(this, "Unlocks after Day 1.", 14, false));
        } else {
            rev.addView(Ui.text(this, due > 0 ? due + " skill(s) due for review, plus a mixed set. About 5–8 minutes."
                    : "Nothing due today. An optional mixed set keeps skills fresh.", 14, false));
            rev.addView(Ui.button(this, "Start review", v -> startActivity(new Intent(this, LessonActivity.class))));
        }
        content.addView(rev);

        if (!p.practicePlan.isEmpty()) {
            LinearLayout plan = Ui.card(this);
            plan.addView(Ui.text(this, "Your plan", 14, true));
            plan.addView(Ui.text(this, p.practicePlan, 15, false));
            content.addView(plan);
        }

        content.addView(wide(Ui.button(this, "Free play keyboard", v -> {
            Intent i = new Intent(this, LessonActivity.class);
            i.putExtra(LessonActivity.EXTRA_FREE, true);
            startActivity(i);
        })));
        content.addView(wide(Ui.button(this, "Progress", v -> startActivity(new Intent(this, ProgressActivity.class)))));
        content.addView(wide(Ui.button(this, "Using a real keyboard", v -> InfoActivity.open(this, InfoActivity.KEYBOARD))));
        content.addView(wide(Ui.button(this, "How this app teaches (and the evidence)", v -> InfoActivity.open(this, InfoActivity.METHOD))));
        content.addView(wide(Ui.button(this, "App updates", v -> startActivity(new Intent(this, UpdateActivity.class)))));
        content.addView(wide(Ui.button(this, "Reset progress", v -> new AlertDialog.Builder(this)
                .setTitle("Reset all progress?")
                .setMessage("This erases lessons, scores and review schedules on this phone. It can't be undone.")
                .setPositiveButton("Reset", (d, w) -> {
                    Store.reset(this);
                    render();
                })
                .setNegativeButton("Cancel", null)
                .show())));
        TextView ver = Ui.text(this, "\nVersion " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")", 12, false);
        content.addView(ver);
    }

    private Button wide(Button b) {
        b.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
    }
}
