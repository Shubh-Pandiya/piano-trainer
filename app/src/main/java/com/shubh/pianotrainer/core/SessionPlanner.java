package com.shubh.pianotrainer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Builds one session: spaced-retrieval warm-up of due skills → the day's new material → an interleaved mix
 * of earlier and new skills → real-keyboard transfer.
 */
public final class SessionPlanner {
    private SessionPlanner() {}

    public static List<String> dueSkills(Progress p, long today) {
        List<Map.Entry<String, ReviewScheduler.SkillState>> entries = new ArrayList<>(p.skills.entrySet());
        Collections.sort(entries, (a, b) -> Long.compare(a.getValue().dueDay, b.getValue().dueDay));
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, ReviewScheduler.SkillState> e : entries) {
            if (ReviewScheduler.isDue(e.getValue(), today)) out.add(e.getKey());
        }
        return out;
    }

    public static List<Exercise> build(Curriculum c, Progress p, long today, Lesson lesson, Random rnd) {
        List<Exercise> out = new ArrayList<>();
        int maxWarmup = lesson == null ? 4 : 3;
        Set<String> warmSkills = new LinkedHashSet<>();
        for (String s : dueSkills(p, today)) {
            if (warmSkills.size() >= maxWarmup) break;
            if (lesson != null && lesson.newSkills.contains(s)) continue;
            Exercise e = c.review(s, rnd);
            if (e != null) {
                out.add(e);
                warmSkills.add(s);
            }
        }

        List<Exercise> real = new ArrayList<>();
        if (lesson != null) {
            for (Exercise e : lesson.exercises) {
                if (e.kind == Exercise.Kind.REAL) real.add(e);
                else out.add(e);
            }
        }

        Set<String> pool = new LinkedHashSet<>(p.skills.keySet());
        if (lesson != null) pool.addAll(lesson.newSkills);
        List<String> candidates = new ArrayList<>();
        for (String s : pool) if (!warmSkills.contains(s)) candidates.add(s);
        int k = lesson == null ? 4 : lesson.day == 7 ? 5 : 2;
        if (pool.size() >= 2) {
            Collections.shuffle(candidates, rnd);
            List<String> pick = new ArrayList<>(candidates.subList(0, Math.min(k, candidates.size())));
            if (lesson != null && !lesson.newSkills.isEmpty()) {
                // Make sure the mix actually interleaves something new with something older.
                String newest = lesson.newSkills.get(lesson.newSkills.size() - 1);
                if (!pick.contains(newest) && candidates.contains(newest)) {
                    if (pick.size() >= k) pick.remove(pick.size() - 1);
                    pick.add(0, newest);
                }
            }
            for (String s : pick) {
                Exercise e = c.review(s, rnd);
                if (e != null) out.add(e);
            }
        }

        if (lesson == null && !p.skills.isEmpty()) {
            List<String> pieces = new ArrayList<>();
            for (String s : p.skills.keySet()) pieces.add(Curriculum.skillName(s));
            real.add(Exercise.real("practice-real", null, "Real-keyboard review",
                    "Pick any 2–3 of these and play them on a real instrument: " + String.join(", ", pieces) + ".", 60,
                    "Played my chosen items once slowly with the metronome.",
                    "Fixed one weak spot by repeating just that spot correctly 3 times.",
                    "Played each item once through without stopping."));
        }
        out.addAll(real);
        return out;
    }
}
