package com.shubh.pianotrainer.core;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Untimed note-by-note checking with immediate, specific feedback. */
public final class SequenceChecker {
    public enum Result { CORRECT_PARTIAL, STEP_DONE, COMPLETE, WRONG, IGNORED }

    private final List<Step> steps;
    private final Set<Integer> pressed = new HashSet<>();
    private int index;
    private int errors;
    private int errorsOnStep;
    private String feedback = "";

    public SequenceChecker(List<Step> steps) {
        this.steps = steps;
    }

    public Result press(int midi) {
        if (isComplete()) return Result.IGNORED;
        Step s = steps.get(index);
        if (s.contains(midi)) {
            pressed.add(midi);
            if (pressed.size() < s.midis.length) {
                feedback = "Good — keep holding and add the other key" + (s.midis.length - pressed.size() > 1 ? "s" : "") + ".";
                return Result.CORRECT_PARTIAL;
            }
            pressed.clear();
            index++;
            errorsOnStep = 0;
            if (isComplete()) {
                feedback = "Done!";
                return Result.COMPLETE;
            }
            feedback = "";
            return Result.STEP_DONE;
        }
        errors++;
        errorsOnStep++;
        int target = firstUnpressed(s);
        String finger = s.fingerFor(target) > 0
                ? " with finger " + s.fingerFor(target) + (Step.isLeftHand(target) ? " (left hand)" : " (right hand)")
                : "";
        feedback = "You played " + Notes.name(midi) + ". Target is " + Notes.name(target) + finger
                + " — " + Notes.describeMove(target, midi) + ".";
        return Result.WRONG;
    }

    private int firstUnpressed(Step s) {
        for (int m : s.midis) if (!pressed.contains(m)) return m;
        return s.midis[0];
    }

    public boolean isComplete() {
        return index >= steps.size();
    }

    public int index() {
        return index;
    }

    public int errors() {
        return errors;
    }

    /** Consecutive misses on the current step; used to reveal a hint in recall mode. */
    public int errorsOnStep() {
        return errorsOnStep;
    }

    public String feedback() {
        return feedback;
    }

    /** Correct steps divided by all attempts (steps + wrong presses). */
    public double score() {
        int n = steps.size();
        return n == 0 ? 1.0 : (double) n / (n + errors);
    }
}
