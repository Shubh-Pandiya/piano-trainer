package com.shubh.pianotrainer.core;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class CoreLogicTest {

    @Test
    public void wrongNoteFeedbackIsSpecific() {
        SequenceChecker c = new SequenceChecker(Step.parse("C4/1 D4/2"));
        assertEquals(SequenceChecker.Result.STEP_DONE, c.press(60));
        assertEquals(SequenceChecker.Result.WRONG, c.press(64));
        assertTrue(c.feedback(), c.feedback().contains("Target is D4 with finger 2"));
        assertTrue(c.feedback(), c.feedback().contains("move 1 white key to the left"));
        assertEquals(SequenceChecker.Result.COMPLETE, c.press(62));
        assertEquals(2.0 / 3.0, c.score(), 1e-9);
    }

    @Test
    public void chordStepNeedsAllKeys() {
        SequenceChecker c = new SequenceChecker(Step.parse("C4/1+E4/3+G4/5:2"));
        assertEquals(SequenceChecker.Result.CORRECT_PARTIAL, c.press(64));
        assertEquals(SequenceChecker.Result.CORRECT_PARTIAL, c.press(60));
        assertEquals(SequenceChecker.Result.COMPLETE, c.press(67));
        assertEquals(1.0, c.score(), 1e-9);
    }

    @Test
    public void timedEvaluatorSeparatesTimingFromPitch() {
        List<Step> steps = Step.parse("C4/1:1 D4/2:1 E4/3:2 C4/1:1");
        List<TimedEvaluator.Played> played = Arrays.asList(
                new TimedEvaluator.Played(60, 20),     // on time
                new TimedEvaluator.Played(62, 1400),   // 400ms late at 60 BPM: right key, off beat
                new TimedEvaluator.Played(65, 2000));  // wrong key where E4 was due; final C4 missed
        TimedEvaluator.Report r = TimedEvaluator.evaluate(steps, 60, played);
        assertEquals(4, r.expected);
        assertEquals(1, r.onTime);
        assertEquals(1, r.offTime);
        assertEquals(1, r.wrong);
        assertEquals(2, r.missed);
        assertEquals((1 + 0.5) / 5.0, r.score, 1e-9);
        assertTrue(r.feedback, r.feedback.contains("Note 2 (D4) was 400 ms late"));
    }

    @Test
    public void perfectTimedRunScoresOne() {
        List<Step> steps = Step.parse("C3/5+E4/3:1 G4/5:1");
        List<TimedEvaluator.Played> played = Arrays.asList(
                new TimedEvaluator.Played(64, 5), new TimedEvaluator.Played(48, 30), new TimedEvaluator.Played(67, 980));
        TimedEvaluator.Report r = TimedEvaluator.evaluate(steps, 60, played);
        assertEquals(1.0, r.score, 1e-9);
        assertTrue(r.feedback.contains("Clean run"));
    }

    @Test
    public void beatTappingMeasuresLatencyAndSteadiness() {
        List<Long> taps = new ArrayList<>();
        for (int i = 0; i < 8; i++) taps.add(i * 1000L + 80 + (i % 2 == 0 ? 10 : -10));
        TimedEvaluator.BeatReport r = TimedEvaluator.evaluateBeat(60, 8, taps);
        assertEquals(90, r.medianOffsetMs);
        assertTrue(r.calibrationUsable);
        assertEquals(1.0, r.score, 1e-9);
    }

    @Test
    public void spacedReviewExpandsOnSuccessAndResetsOnFailure() {
        ReviewScheduler.SkillState s = ReviewScheduler.introduce(100);
        assertEquals(101, s.dueDay);
        s = ReviewScheduler.update(s, 0.95, 101);
        assertEquals(1, s.box);
        assertEquals(103, s.dueDay);
        s = ReviewScheduler.update(s, 0.9, 103);
        assertEquals(107, s.dueDay);
        s = ReviewScheduler.update(s, 0.7, 107);
        assertEquals(2, s.box);
        s = ReviewScheduler.update(s, 0.3, 111);
        assertEquals(0, s.box);
        assertEquals(112, s.dueDay);
    }

    @Test
    public void tempoRisesOnlyAfterTwoAccurateRuns() {
        TempoLadder t = new TempoLadder(60, 0);
        t = t.record(0.95, 48, 96);
        assertEquals(60, t.bpm);
        t = t.record(0.92, 48, 96);
        assertEquals(66, t.bpm);
        t = t.record(0.5, 48, 96);
        assertEquals(60, t.bpm);
        t = new TempoLadder(96, 1).record(1.0, 48, 96);
        assertEquals(96, t.bpm);
    }

    @Test
    public void progressRoundTrips() {
        Progress p = new Progress();
        p.lessonsCompleted = 3;
        p.latencyMs = 85;
        p.practicePlan = "After dinner\tat the piano\nline2";
        p.skills.put("geo-c", new ReviewScheduler.SkillState(2, 10, 14));
        p.tempo.put("d2-five-timed", 72);
        p.tempoStreak.put("d2-five-timed", 1);
        p.recordAttempt("d2-five-timed", 0.6, 60);
        p.recordAttempt("d2-five-timed", 0.95, 72);
        p.history.add(new Progress.Session(10, 1, 0.8, 9, 0.7, 1));
        Progress q = Progress.parse(p.serialize());
        assertEquals(3, q.lessonsCompleted);
        assertEquals(85, q.latencyMs);
        assertEquals(p.practicePlan, q.practicePlan);
        assertEquals(14, q.skills.get("geo-c").dueDay);
        assertEquals(72, (int) q.tempo.get("d2-five-timed"));
        assertEquals(0.6, q.firstScore.get("d2-five-timed"), 1e-9);
        assertEquals(72, (int) q.bestBpm.get("d2-five-timed"));
        assertEquals(1, q.history.size());
        assertEquals(0, Progress.parse("garbage").lessonsCompleted);
    }

    @Test
    public void curriculumIsCoherentAndPlayableOnScreen() {
        Curriculum c = new Curriculum();
        assertEquals(7, c.lessons().size());
        for (Lesson l : c.lessons()) {
            assertEquals(Exercise.Kind.REAL, lastScoredKind(l));
            for (Exercise e : l.exercises) {
                if (e.steps != null) {
                    for (Step s : e.steps) {
                        for (int i = 0; i < s.midis.length; i++) {
                            assertTrue(e.id, s.midis[i] >= Notes.LOW && s.midis[i] <= Notes.HIGH);
                            if (e.kind == Exercise.Kind.PLAY) assertTrue(e.id + " needs finger numbers", s.fingers[i] >= 1 && s.fingers[i] <= 5);
                        }
                    }
                }
                if (e.kind == Exercise.Kind.QUIZ) assertTrue(e.answer < e.options.length);
            }
            for (String skill : l.newSkills) assertNotNull(skill, c.review(skill, new Random(1)));
        }
    }

    private static Exercise.Kind lastScoredKind(Lesson l) {
        Exercise.Kind k = null;
        for (Exercise e : l.exercises) if (e.isScored()) k = e.kind;
        return k;
    }

    @Test
    public void sessionStartsWithDueReviewsAndInterleavesBeforeTransfer() {
        Curriculum c = new Curriculum();
        Progress p = new Progress();
        long today = 200;
        p.skills.put("geo-c", new ReviewScheduler.SkillState(0, 199, 200));
        p.skills.put("fingers", new ReviewScheduler.SkillState(3, 199, 206));
        p.skills.put("beat", new ReviewScheduler.SkillState(0, 199, 200));
        List<Exercise> s = SessionPlanner.build(c, p, today, c.lesson(2), new Random(7));
        assertEquals("rev-geo-c", s.get(0).id);
        assertEquals("rev-beat", s.get(1).id);
        assertEquals(Exercise.Kind.REAL, s.get(s.size() - 1).kind);
        int lastLessonIdx = -1;
        for (int i = 0; i < s.size(); i++) if ("d2-five-timed".equals(s.get(i).id) && !s.get(i).recall) lastLessonIdx = i;
        boolean mixedAfter = false;
        for (int i = lastLessonIdx + 1; i < s.size() - 1; i++) if (s.get(i).skillId != null) mixedAfter = true;
        assertTrue("interleaved block expected after the new material", mixedAfter);
    }

    @Test
    public void practiceSessionWithoutSkillsIsEmpty() {
        assertTrue(SessionPlanner.build(new Curriculum(), new Progress(), 5, null, new Random(1)).isEmpty());
    }
}
