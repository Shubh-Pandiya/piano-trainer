package com.shubh.pianotrainer.core;

import java.util.List;

/** One short activity inside a session. Immutable; built with the static factories. */
public final class Exercise {
    public enum Kind { INFO, FIND, QUIZ, PLAY, TAP_BEAT, REAL }

    public final String id;
    public final Kind kind;
    public final String skillId;
    public final String title;
    public final String text;

    public int[] targets = new int[0];
    public boolean showLabels;
    public String[] options = new String[0];
    public int answer;
    public String explanation = "";
    public List<Step> steps;
    public boolean timed;
    public boolean recall;
    public int startBpm = 60;
    public int targetBpm = 60;
    public int beats = 8;
    public String[] checklist = new String[0];

    private Exercise(String id, Kind kind, String skillId, String title, String text) {
        this.id = id;
        this.kind = kind;
        this.skillId = skillId;
        this.title = title;
        this.text = text;
    }

    /** True when the app itself measures the result (as opposed to the learner self-rating). */
    public boolean isAppVerified() {
        return kind == Kind.FIND || kind == Kind.QUIZ || kind == Kind.PLAY || kind == Kind.TAP_BEAT;
    }

    public boolean isScored() {
        return kind != Kind.INFO;
    }

    public static Exercise info(String id, String title, String text) {
        return new Exercise(id, Kind.INFO, null, title, text);
    }

    public static Exercise infoDemo(String id, String title, String text, String notation, int bpm) {
        Exercise e = new Exercise(id, Kind.INFO, null, title, text);
        e.steps = Step.parse(notation);
        e.startBpm = e.targetBpm = bpm;
        e.showLabels = true;
        return e;
    }

    public static Exercise find(String id, String skill, String title, String text, int[] targets, boolean showLabels) {
        Exercise e = new Exercise(id, Kind.FIND, skill, title, text);
        e.targets = targets;
        e.showLabels = showLabels;
        return e;
    }

    public static Exercise quiz(String id, String skill, String question, String[] options, int answer, String explanation) {
        Exercise e = new Exercise(id, Kind.QUIZ, skill, "Quick recall", question);
        e.options = options;
        e.answer = answer;
        e.explanation = explanation;
        return e;
    }

    public static Exercise play(String id, String skill, String title, String text, String notation) {
        Exercise e = new Exercise(id, Kind.PLAY, skill, title, text);
        e.steps = Step.parse(notation);
        e.showLabels = true;
        return e;
    }

    public static Exercise timed(String id, String skill, String title, String text, String notation, int startBpm, int targetBpm) {
        Exercise e = play(id, skill, title, text, notation);
        e.timed = true;
        e.startBpm = startBpm;
        e.targetBpm = targetBpm;
        return e;
    }

    /** Play from memory: no key highlights or note names after the first note. */
    public Exercise asRecall() {
        this.recall = true;
        this.showLabels = false;
        return this;
    }

    public static Exercise tapBeat(String id, String skill, String title, String text, int bpm, int beats) {
        Exercise e = new Exercise(id, Kind.TAP_BEAT, skill, title, text);
        e.startBpm = e.targetBpm = bpm;
        e.beats = beats;
        return e;
    }

    public static Exercise real(String id, String skill, String title, String text, int bpm, String... checklist) {
        Exercise e = new Exercise(id, Kind.REAL, skill, title, text);
        e.startBpm = e.targetBpm = bpm;
        e.checklist = checklist;
        return e;
    }
}
