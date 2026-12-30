package com.shubh.pianotrainer.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All learner state. Stored on-device only, as a simple line-based text format. */
public final class Progress {

    public static final class Session {
        public long day;
        public int lessonDay; // 0 = review/practice session
        public double verifiedAvg;
        public int verifiedCount;
        public double selfAvg;
        public int selfCount;

        public Session(long day, int lessonDay, double verifiedAvg, int verifiedCount, double selfAvg, int selfCount) {
            this.day = day;
            this.lessonDay = lessonDay;
            this.verifiedAvg = verifiedAvg;
            this.verifiedCount = verifiedCount;
            this.selfAvg = selfAvg;
            this.selfCount = selfCount;
        }
    }

    public int lessonsCompleted;
    public long lastLessonEpochDay = -1;
    public long latencyMs;
    public String practicePlan = "";
    public final Map<String, ReviewScheduler.SkillState> skills = new LinkedHashMap<>();
    public final Map<String, Integer> tempo = new LinkedHashMap<>();
    public final Map<String, Integer> tempoStreak = new LinkedHashMap<>();
    public final Map<String, Double> firstScore = new LinkedHashMap<>();
    public final Map<String, Double> bestScore = new LinkedHashMap<>();
    public final Map<String, Integer> firstBpm = new LinkedHashMap<>();
    public final Map<String, Integer> bestBpm = new LinkedHashMap<>();
    public final List<Session> history = new ArrayList<>();

    /** Records one app-verified attempt for long-term "first vs best" progress tracking. */
    public void recordAttempt(String exerciseId, double score, int bpm) {
        if (!firstScore.containsKey(exerciseId)) {
            firstScore.put(exerciseId, score);
            firstBpm.put(exerciseId, bpm);
        }
        Double best = bestScore.get(exerciseId);
        if (best == null || score > best + 1e-9 || (Math.abs(score - best) < 1e-9 && bpm > bestBpm.getOrDefault(exerciseId, 0))) {
            bestScore.put(exerciseId, score);
            bestBpm.put(exerciseId, bpm);
        } else if (score >= 0.9 && bpm > bestBpm.getOrDefault(exerciseId, 0)) {
            bestBpm.put(exerciseId, bpm);
        }
    }

    public int tempoFor(Exercise e) {
        return tempo.getOrDefault(e.id, e.startBpm);
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder("v1\n");
        sb.append("lessons\t").append(lessonsCompleted).append('\n');
        sb.append("lastLesson\t").append(lastLessonEpochDay).append('\n');
        sb.append("latency\t").append(latencyMs).append('\n');
        sb.append("plan\t").append(escape(practicePlan)).append('\n');
        for (Map.Entry<String, ReviewScheduler.SkillState> e : skills.entrySet()) {
            ReviewScheduler.SkillState s = e.getValue();
            sb.append("skill\t").append(e.getKey()).append('\t').append(s.box).append('\t').append(s.lastDay).append('\t').append(s.dueDay).append('\n');
        }
        for (String k : tempo.keySet()) {
            sb.append("tempo\t").append(k).append('\t').append(tempo.get(k)).append('\t').append(tempoStreak.getOrDefault(k, 0)).append('\n');
        }
        for (String k : firstScore.keySet()) {
            sb.append("score\t").append(k).append('\t').append(firstScore.get(k)).append('\t').append(firstBpm.getOrDefault(k, 0))
                    .append('\t').append(bestScore.getOrDefault(k, 0.0)).append('\t').append(bestBpm.getOrDefault(k, 0)).append('\n');
        }
        for (Session s : history) {
            sb.append("session\t").append(s.day).append('\t').append(s.lessonDay).append('\t').append(s.verifiedAvg).append('\t')
                    .append(s.verifiedCount).append('\t').append(s.selfAvg).append('\t').append(s.selfCount).append('\n');
        }
        return sb.toString();
    }

    public static Progress parse(String text) {
        Progress p = new Progress();
        if (text == null || !text.startsWith("v1")) return p;
        for (String line : text.split("\n")) {
            String[] f = line.split("\t", -1);
            try {
                switch (f[0]) {
                    case "lessons": p.lessonsCompleted = Integer.parseInt(f[1]); break;
                    case "lastLesson": p.lastLessonEpochDay = Long.parseLong(f[1]); break;
                    case "latency": p.latencyMs = Long.parseLong(f[1]); break;
                    case "plan": p.practicePlan = unescape(f[1]); break;
                    case "skill":
                        p.skills.put(f[1], new ReviewScheduler.SkillState(Integer.parseInt(f[2]), Long.parseLong(f[3]), Long.parseLong(f[4])));
                        break;
                    case "tempo":
                        p.tempo.put(f[1], Integer.parseInt(f[2]));
                        p.tempoStreak.put(f[1], Integer.parseInt(f[3]));
                        break;
                    case "score":
                        p.firstScore.put(f[1], Double.parseDouble(f[2]));
                        p.firstBpm.put(f[1], Integer.parseInt(f[3]));
                        p.bestScore.put(f[1], Double.parseDouble(f[4]));
                        p.bestBpm.put(f[1], Integer.parseInt(f[5]));
                        break;
                    case "session":
                        p.history.add(new Session(Long.parseLong(f[1]), Integer.parseInt(f[2]), Double.parseDouble(f[3]),
                                Integer.parseInt(f[4]), Double.parseDouble(f[5]), Integer.parseInt(f[6])));
                        break;
                    default:
                        break;
                }
            } catch (RuntimeException ignored) {
                // Skip a corrupt line rather than losing all progress.
            }
        }
        return p;
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
