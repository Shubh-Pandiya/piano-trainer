package com.shubh.pianotrainer.core;

/**
 * Expanding-interval (Leitner-style) spaced review. Strong recall moves a skill to a longer interval;
 * weak recall brings it back to tomorrow.
 */
public final class ReviewScheduler {
    public static final int[] INTERVAL_DAYS = {1, 2, 4, 7, 14, 30};
    public static final double PROMOTE = 0.85;
    public static final double KEEP = 0.6;

    private ReviewScheduler() {}

    public static final class SkillState {
        public int box;
        public long lastDay;
        public long dueDay;

        public SkillState(int box, long lastDay, long dueDay) {
            this.box = box;
            this.lastDay = lastDay;
            this.dueDay = dueDay;
        }
    }

    public static SkillState introduce(long today) {
        return new SkillState(0, today, today + INTERVAL_DAYS[0]);
    }

    public static SkillState update(SkillState s, double score, long today) {
        int box = s.box;
        if (score >= PROMOTE) box = Math.min(box + 1, INTERVAL_DAYS.length - 1);
        else if (score < KEEP) box = 0;
        return new SkillState(box, today, today + INTERVAL_DAYS[box]);
    }

    public static boolean isDue(SkillState s, long today) {
        return s.dueDay <= today;
    }
}
