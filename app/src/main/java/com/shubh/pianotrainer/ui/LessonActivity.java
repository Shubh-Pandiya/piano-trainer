package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.shubh.pianotrainer.core.Curriculum;
import com.shubh.pianotrainer.core.Exercise;
import com.shubh.pianotrainer.core.Lesson;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.Progress;
import com.shubh.pianotrainer.core.ReviewScheduler;
import com.shubh.pianotrainer.core.SequenceChecker;
import com.shubh.pianotrainer.core.SessionPlanner;
import com.shubh.pianotrainer.core.Step;
import com.shubh.pianotrainer.core.TempoLadder;
import com.shubh.pianotrainer.core.TimedEvaluator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Runs one session (lesson day, review/practice, or free play) one short exercise at a time. */
public final class LessonActivity extends Activity implements PianoView.Listener {
    public static final String EXTRA_DAY = "day";
    public static final String EXTRA_FREE = "free";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Curriculum curriculum = new Curriculum();
    private Progress progress;
    private PianoSynth synth;
    private List<Exercise> plan = new ArrayList<>();
    private int pos;
    private int lessonDay;
    private boolean free;
    private long today;

    private TextView header, badge, title, body, feedback;
    private LinearLayout options, checklist;
    private HorizontalScrollView stripScroll;
    private StepStripView strip;
    private PianoView piano;
    private Button listenBtn, startBtn, nextBtn, metroBtn, slowerBtn, fasterBtn;
    private TextView tempoText;

    // Per-exercise state
    private Exercise ex;
    private Double firstScore;
    private boolean done;
    private SequenceChecker checker;
    private final Set<Integer> found = new HashSet<>();
    private int findErrors;
    private boolean running;
    private long t0;
    private int runBpm;
    private final List<TimedEvaluator.Played> played = new ArrayList<>();
    private final List<Long> taps = new ArrayList<>();
    private boolean metronomeOn;
    private int metroBpm = 60;

    // Session accumulators
    private final Map<String, List<Double>> skillScores = new LinkedHashMap<>();
    private final List<Double> verified = new ArrayList<>();
    private final List<Double> selfChecked = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        synth = PianoSynth.get(this);
        progress = Store.load(this);
        today = Store.today();
        free = getIntent().getBooleanExtra(EXTRA_FREE, false);
        lessonDay = getIntent().getIntExtra(EXTRA_DAY, 0);
        buildLayout();
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::confirmExit);
        }
        if (free) {
            showFreePlay();
            return;
        }
        Lesson lesson = curriculum.lesson(lessonDay);
        plan = SessionPlanner.build(curriculum, progress, today, lesson, new Random());
        if (plan.isEmpty()) {
            finish();
            return;
        }
        show(0);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAll();
    }

    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override
    public void onBackPressed() {
        confirmExit(); // Android 11–12 only; 13+ uses the OnBackInvokedCallback registered in onCreate.
    }

    private void buildLayout() {
        LinearLayout root = Ui.vertical(this);
        Ui.applyInsets(root, Ui.dp(this, 6));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        header = Ui.text(this, "", 13, false);
        top.addView(header, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        listenBtn = Ui.button(this, "▶ Listen", v -> demo());
        startBtn = Ui.button(this, "Start", v -> start());
        slowerBtn = Ui.button(this, "−", v -> changeMetro(-6));
        fasterBtn = Ui.button(this, "+", v -> changeMetro(6));
        tempoText = Ui.text(this, "", 12, false);
        tempoText.setGravity(Gravity.CENTER);
        tempoText.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        metroBtn = Ui.button(this, "Metronome", v -> toggleMetronome());
        nextBtn = Ui.button(this, "Next →", v -> next());
        top.addView(listenBtn);
        top.addView(startBtn);
        top.addView(slowerBtn, new LinearLayout.LayoutParams(Ui.dp(this, 48), ViewGroup.LayoutParams.WRAP_CONTENT));
        top.addView(tempoText);
        top.addView(fasterBtn, new LinearLayout.LayoutParams(Ui.dp(this, 48), ViewGroup.LayoutParams.WRAP_CONTENT));
        top.addView(metroBtn);
        top.addView(nextBtn);
        badge = Ui.text(this, "", 11, true);
        badge.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.leftMargin = Ui.dp(this, 6);
        top.addView(badge, blp);
        Button close = Ui.button(this, "✕", v -> confirmExit());
        close.setContentDescription("Exit session");
        top.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(top);

        ScrollView scroll = new ScrollView(this);
        LinearLayout texts = Ui.vertical(this);
        title = Ui.text(this, "", 18, true);
        body = Ui.text(this, "", 14, false);
        feedback = Ui.text(this, "", 14, true);
        feedback.setPadding(0, Ui.dp(this, 6), 0, 0);
        options = Ui.vertical(this);
        checklist = Ui.vertical(this);
        texts.addView(title);
        texts.addView(body);
        texts.addView(feedback);
        texts.addView(options);
        texts.addView(checklist);
        scroll.addView(texts);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        stripScroll = new HorizontalScrollView(this);
        strip = new StepStripView(this);
        stripScroll.addView(strip);
        root.addView(stripScroll);

        piano = new PianoView(this);
        piano.setListener(this);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.15f);
        plp.topMargin = Ui.dp(this, 4);
        root.addView(piano, plp);
        setContentView(root);
    }

    private void showFreePlay() {
        header.setText("Free play");
        badge.setText("");
        title.setText("Explore the keyboard");
        body.setText("Play anything. Try the C position, your pieces, or make up a tune. Use the metronome to practise steady time.");
        listenBtn.setVisibility(View.GONE);
        startBtn.setText("Names on/off");
        startBtn.setOnClickListener(v -> {
            piano.setShowNames(!piano.isShowingNames());
        });
        nextBtn.setText("Done");
        nextBtn.setOnClickListener(v -> finish());
        stripScroll.setVisibility(View.GONE);
        updateTempoText();
    }

    // ---------- exercise lifecycle ----------

    private void show(int i) {
        stopAll();
        pos = i;
        ex = plan.get(i);
        firstScore = null;
        done = false;
        checker = null;
        found.clear();
        findErrors = 0;
        played.clear();
        taps.clear();

        header.setText((lessonDay > 0 ? "Day " + lessonDay : "Review & mix") + "  ·  " + (i + 1) + " of " + plan.size());
        if (ex.kind == Exercise.Kind.INFO) setBadge("LEARN", Color.GRAY);
        else if (ex.isAppVerified()) setBadge("APP-CHECKED", PianoView.GOOD);
        else setBadge("SELF-CHECK", PianoView.LH);
        title.setText(ex.title + (ex.recall ? "  (from memory)" : ""));
        body.setText(ex.text);
        feedback.setText("");
        feedback.setTextColor(body.getCurrentTextColor());
        options.removeAllViews();
        checklist.removeAllViews();
        piano.clearMarks();
        piano.clearTargets();
        piano.setShowNames(ex.kind == Exercise.Kind.INFO || ex.kind == Exercise.Kind.TAP_BEAT || ex.showLabels);
        piano.setVisibility(ex.kind == Exercise.Kind.QUIZ || ex.kind == Exercise.Kind.REAL ? View.GONE : View.VISIBLE);

        boolean hasSteps = ex.steps != null;
        stripScroll.setVisibility(hasSteps ? View.VISIBLE : View.GONE);
        if (hasSteps) {
            strip.setSteps(ex.steps, ex.recall);
            stripScroll.scrollTo(0, 0);
        }
        listenBtn.setVisibility(hasSteps && !ex.recall ? View.VISIBLE : View.GONE);
        startBtn.setVisibility(View.GONE);
        startBtn.setOnClickListener(v -> start());
        boolean showMetro = ex.kind == Exercise.Kind.REAL;
        metroBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        slowerBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        fasterBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        tempoText.setVisibility(View.GONE);
        nextBtn.setText(i == plan.size() - 1 ? "Finish" : "Next →");

        switch (ex.kind) {
            case INFO:
                done = true;
                break;
            case FIND:
                feedback.setText("Found 0 of " + ex.targets.length);
                break;
            case QUIZ:
                buildQuiz();
                break;
            case PLAY:
                if (ex.timed) {
                    startBtn.setVisibility(View.VISIBLE);
                    startBtn.setText("▶ Start");
                    tempoText.setVisibility(View.VISIBLE);
                    tempoText.setText(progress.tempoFor(ex) + " BPM  (goal " + ex.targetBpm + ")");
                    if (!ex.recall) piano.setTargets(ex.steps.get(0));
                } else {
                    beginUntimed();
                }
                break;
            case TAP_BEAT:
                startBtn.setVisibility(View.VISIBLE);
                startBtn.setText("Start");
                tempoText.setVisibility(View.VISIBLE);
                tempoText.setText(ex.startBpm + " BPM");
                break;
            case REAL:
                metroBpm = ex.startBpm;
                tempoText.setVisibility(View.VISIBLE);
                updateTempoText();
                buildReal();
                break;
        }
        refreshNext();
    }

    private void setBadge(String s, int color) {
        badge.setText(s);
        badge.setTextColor(Color.WHITE);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(Ui.dp(this, 10));
        badge.setBackground(bg);
    }

    private void refreshNext() {
        nextBtn.setEnabled(done && !running);
    }

    private void next() {
        stopAll();
        if (pos + 1 < plan.size()) show(pos + 1);
        else finishSession();
    }

    /** Called with each completed attempt; the first attempt is what counts for spaced review (it reflects retention). */
    private void scored(double score, int bpm) {
        if (ex.isAppVerified()) progress.recordAttempt(ex.id, score, bpm);
        if (firstScore == null) {
            firstScore = score;
            if (ex.isAppVerified()) {
                verified.add(score);
                if (ex.skillId != null) {
                    List<Double> l = skillScores.get(ex.skillId);
                    if (l == null) skillScores.put(ex.skillId, l = new ArrayList<>());
                    l.add(score);
                }
            } else {
                selfChecked.add(score);
            }
        }
        done = true;
        Store.save(this, progress);
        refreshNext();
    }

    // ---------- keyboard input ----------

    @Override
    public void onKeyDown(int midi, long uptimeMs) {
        synth.play(midi);
        if (free || ex == null) return;
        switch (ex.kind) {
            case FIND:
                onFind(midi);
                break;
            case PLAY:
                if (ex.timed) {
                    if (running && uptimeMs >= t0 - TimedEvaluator.beatMs(runBpm) / 2) {
                        played.add(new TimedEvaluator.Played(midi, uptimeMs - t0 - progress.latencyMs));
                    }
                } else {
                    onUntimed(midi);
                }
                break;
            case TAP_BEAT:
                if (running && uptimeMs >= t0 - TimedEvaluator.beatMs(runBpm) / 2) taps.add(uptimeMs - t0);
                break;
            default:
                break;
        }
    }

    // ---------- FIND ----------

    private void onFind(int midi) {
        if (done && firstScore != null && found.size() == ex.targets.length) return;
        boolean isTarget = false;
        for (int t : ex.targets) if (t == midi) isTarget = true;
        if (isTarget) {
            if (found.add(midi)) piano.mark(midi, PianoView.GOOD);
            feedback.setText("Yes — " + Notes.name(midi) + ". Found " + found.size() + " of " + ex.targets.length);
            if (found.size() == ex.targets.length) {
                double s = (double) ex.targets.length / (ex.targets.length + findErrors);
                feedback.setText("All found! Accuracy " + Ui.pct(s) + (findErrors == 0 ? " — perfect." : " (" + findErrors + " wrong tap" + (findErrors == 1 ? "" : "s") + ")."));
                scored(s, 0);
            }
        } else {
            findErrors++;
            piano.flash(midi, PianoView.BAD);
            String want = Notes.letter(ex.targets[0]);
            feedback.setText("That's " + Notes.letter(midi) + ", not " + want + ". Hint: " + hintFor(want));
        }
    }

    private static String hintFor(String letter) {
        switch (letter) {
            case "C": return "C is just left of a group of 2 black keys.";
            case "D": return "D sits between the 2 black keys.";
            case "E": return "E is just right of the 2 black keys.";
            case "F": return "F is just left of the 3 black keys.";
            case "G": return "G is between the 1st and 2nd of the 3 black keys.";
            case "A": return "A is between the 2nd and 3rd of the 3 black keys.";
            default: return "B is just right of the 3 black keys.";
        }
    }

    // ---------- QUIZ ----------

    private void buildQuiz() {
        for (int i = 0; i < ex.options.length; i++) {
            final int choice = i;
            Button b = Ui.button(this, ex.options[i], null);
            b.setOnClickListener(v -> {
                boolean right = choice == ex.answer;
                if (firstScore == null) scored(right ? 1.0 : 0.0, 0);
                if (right) {
                    feedback.setText("Correct! " + ex.explanation);
                    feedback.setTextColor(PianoView.GOOD);
                    for (int k = 0; k < options.getChildCount(); k++) options.getChildAt(k).setEnabled(false);
                } else {
                    feedback.setText("Not quite — try again.");
                    feedback.setTextColor(PianoView.BAD);
                    b.setEnabled(false);
                }
            });
            options.addView(b);
        }
    }

    // ---------- untimed PLAY ----------

    private void beginUntimed() {
        checker = new SequenceChecker(ex.steps);
        piano.clearMarks();
        highlightUntimed();
        startBtn.setVisibility(View.GONE);
    }

    private void highlightUntimed() {
        if (checker.isComplete()) {
            piano.clearTargets();
            strip.setCurrent(-1);
            return;
        }
        int i = checker.index();
        strip.setCurrent(i);
        stripScroll.smoothScrollTo((int) Math.max(0, strip.xOf(i) - Ui.dp(this, 80)), 0);
        boolean hint = !ex.recall || i == 0 || checker.errorsOnStep() >= 2;
        if (hint) piano.setTargets(ex.steps.get(i));
        else piano.clearTargets();
    }

    private void onUntimed(int midi) {
        if (checker == null || checker.isComplete()) return;
        SequenceChecker.Result r = checker.press(midi);
        switch (r) {
            case WRONG:
                piano.flash(midi, PianoView.BAD);
                feedback.setTextColor(PianoView.BAD);
                feedback.setText(checker.feedback() + (ex.recall && checker.errorsOnStep() >= 2 ? " (Hint shown.)" : ""));
                break;
            case CORRECT_PARTIAL:
                piano.flash(midi, PianoView.GOOD);
                feedback.setTextColor(PianoView.GOOD);
                feedback.setText(checker.feedback());
                break;
            case STEP_DONE:
                piano.flash(midi, PianoView.GOOD);
                feedback.setText("");
                break;
            case COMPLETE:
                piano.flash(midi, PianoView.GOOD);
                double s = checker.score();
                feedback.setTextColor(s >= 0.85 ? PianoView.GOOD : body.getCurrentTextColor());
                feedback.setText("Complete! Accuracy " + Ui.pct(s) + " (" + checker.errors() + " wrong note" + (checker.errors() == 1 ? "" : "s") + "). "
                        + (s >= 0.85 ? "Solid." : "Try once more for a cleaner run — or move on."));
                scored(s, 0);
                startBtn.setVisibility(View.VISIBLE);
                startBtn.setText("↻ Again");
                startBtn.setOnClickListener(v -> {
                    startBtn.setOnClickListener(x -> start());
                    feedback.setText("");
                    beginUntimed();
                });
                break;
            default:
                break;
        }
        highlightUntimed();
    }

    // ---------- timed PLAY and TAP_BEAT ----------

    private void start() {
        if (ex == null || running) return;
        stopAll();
        runBpm = ex.kind == Exercise.Kind.TAP_BEAT ? ex.startBpm : progress.tempoFor(ex);
        long beat = TimedEvaluator.beatMs(runBpm);
        int beats = ex.kind == Exercise.Kind.TAP_BEAT ? ex.beats : (int) Math.ceil(Step.totalBeats(ex.steps));
        played.clear();
        taps.clear();
        piano.clearMarks();
        running = true;
        refreshNext();
        startBtn.setEnabled(false);
        feedback.setTextColor(body.getCurrentTextColor());
        feedback.setText("Listen to the count-in… 1  2  3  4");
        long startAt = SystemClock.uptimeMillis() + 400;
        t0 = startAt + 4 * beat;
        for (int i = 0; i < 4; i++) {
            final int n = i;
            handler.postAtTime(() -> {
                synth.click(n == 0);
                feedback.setText("Count-in: " + (n + 1));
            }, startAt + i * beat);
        }
        for (int k = 0; k < beats; k++) {
            final int n = k;
            handler.postAtTime(() -> {
                synth.click(n % 4 == 0);
                if (n == 0) feedback.setText(ex.kind == Exercise.Kind.TAP_BEAT ? "Tap with the clicks!" : "Play!");
            }, t0 + k * beat);
        }
        if (ex.kind == Exercise.Kind.PLAY) {
            double t = 0;
            for (int i = 0; i < ex.steps.size(); i++) {
                final int idx = i;
                handler.postAtTime(() -> {
                    strip.setCurrent(idx);
                    stripScroll.smoothScrollTo((int) Math.max(0, strip.xOf(idx) - Ui.dp(this, 80)), 0);
                    if (!ex.recall) piano.setTargets(ex.steps.get(idx));
                }, t0 + Math.round(t * beat));
                t += ex.steps.get(i).beats;
            }
        }
        handler.postAtTime(this::finishTimed, t0 + beats * beat);
    }

    private void finishTimed() {
        running = false;
        startBtn.setEnabled(true);
        startBtn.setText("↻ Again");
        strip.setCurrent(-1);
        piano.clearTargets();
        if (ex.kind == Exercise.Kind.TAP_BEAT) {
            TimedEvaluator.BeatReport r = TimedEvaluator.evaluateBeat(runBpm, ex.beats, taps);
            String extra = "";
            if (r.calibrationUsable) {
                progress.latencyMs = r.medianOffsetMs;
                extra = " Timing calibrated: this device adds about " + r.medianOffsetMs + " ms, which future scores will allow for.";
            } else if (firstScore == null) {
                extra = " Try again for a steadier run so the app can calibrate your device's delay.";
            }
            feedback.setText(r.feedback + extra);
            scored(r.score, runBpm);
        } else {
            TimedEvaluator.Report r = TimedEvaluator.evaluate(ex.steps, runBpm, played);
            Integer streak = progress.tempoStreak.get(ex.id);
            TempoLadder ladder = new TempoLadder(runBpm, streak == null ? 0 : streak)
                    .record(r.score, Math.max(40, ex.startBpm - 12), ex.targetBpm);
            progress.tempo.put(ex.id, ladder.bpm);
            progress.tempoStreak.put(ex.id, ladder.streak);
            String tempoMsg = ladder.bpm > runBpm ? "Two accurate runs — tempo up to " + ladder.bpm + " BPM."
                    : ladder.bpm < runBpm ? "Slowing to " + ladder.bpm + " BPM so you can play it accurately."
                    : r.score >= TempoLadder.ADVANCE && runBpm < ex.targetBpm ? "One more accurate run to speed up."
                    : runBpm >= ex.targetBpm && r.score >= TempoLadder.ADVANCE ? "Goal tempo reached!" : "";
            feedback.setTextColor(r.score >= 0.85 ? PianoView.GOOD : body.getCurrentTextColor());
            feedback.setText("Score " + Ui.pct(r.score) + " at " + runBpm + " BPM. " + r.feedback + " " + tempoMsg);
            tempoText.setText(ladder.bpm + " BPM  (goal " + ex.targetBpm + ")");
            if (!ex.recall) piano.setTargets(ex.steps.get(0));
            scored(r.score, runBpm);
        }
    }

    // ---------- demo / listen ----------

    private void demo() {
        if (ex == null || ex.steps == null || running) return;
        stopAll();
        int bpm = ex.kind == Exercise.Kind.INFO ? ex.startBpm : Math.max(ex.startBpm, 72);
        long beat = TimedEvaluator.beatMs(bpm);
        long at = SystemClock.uptimeMillis() + 200;
        double t = 0;
        for (int i = 0; i < ex.steps.size(); i++) {
            final Step s = ex.steps.get(i);
            final int idx = i;
            handler.postAtTime(() -> {
                for (int m : s.midis) synth.play(m);
                strip.setCurrent(idx);
                piano.setTargets(s);
            }, at + Math.round(t * beat));
            t += s.beats;
        }
        handler.postAtTime(() -> {
            strip.setCurrent(ex.kind == Exercise.Kind.PLAY && !ex.timed && checker != null ? checker.index() : -1);
            if (ex.kind == Exercise.Kind.PLAY && !ex.timed && checker != null) highlightUntimed();
            else piano.clearTargets();
        }, at + Math.round(t * beat));
    }

    // ---------- REAL (self-check) ----------

    private void buildReal() {
        TextView hint = Ui.text(this, "\nCheck what you actually did, then rate it honestly. Self-ratings are kept separate "
                + "from app-checked scores.", 13, false);
        checklist.addView(hint);
        for (String item : ex.checklist) {
            CheckBox cb = new CheckBox(this);
            cb.setText(item);
            checklist.addView(cb);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"Solid", "Some slips", "Struggled", "Skip (no keyboard)"};
        double[] values = {1.0, 0.7, 0.4, -1};
        for (int i = 0; i < labels.length; i++) {
            final double v = values[i];
            final String label = labels[i];
            row.addView(Ui.button(this, labels[i], x -> {
                stopMetronome();
                int checked = 0;
                for (int k = 0; k < checklist.getChildCount(); k++) {
                    View c = checklist.getChildAt(k);
                    if (c instanceof CheckBox && ((CheckBox) c).isChecked()) checked++;
                }
                if (v < 0) {
                    feedback.setText("Skipped — try it next time you're at a keyboard.");
                    done = true;
                    refreshNext();
                } else {
                    feedback.setText("Self-check recorded: " + label + " (" + checked + "/" + ex.checklist.length + " items ticked).");
                    scored(v, metroBpm);
                }
            }));
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.addView(row);
        checklist.addView(hs);
    }

    private void toggleMetronome() {
        if (metronomeOn) stopMetronome();
        else {
            metronomeOn = true;
            metroBtn.setText("Stop metronome");
            tick(SystemClock.uptimeMillis() + 100, 0);
        }
    }

    private void tick(long at, int n) {
        handler.postAtTime(() -> {
            if (!metronomeOn) return;
            synth.click(n % 4 == 0);
            tick(at + TimedEvaluator.beatMs(metroBpm), n + 1);
        }, at);
    }

    private void stopMetronome() {
        metronomeOn = false;
        if (metroBtn != null) metroBtn.setText("Metronome");
    }

    private void changeMetro(int d) {
        metroBpm = Math.max(40, Math.min(160, metroBpm + d));
        updateTempoText();
    }

    private void updateTempoText() {
        tempoText.setVisibility(View.VISIBLE);
        tempoText.setText(metroBpm + " BPM");
    }

    private void stopAll() {
        handler.removeCallbacksAndMessages(null);
        running = false;
        stopMetronome();
        if (startBtn != null) startBtn.setEnabled(true);
    }

    // ---------- session end ----------

    private void confirmExit() {
        if (free) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Leave this session?")
                .setMessage("Scores so far are saved, but the session won't count as complete and review scheduling won't update.")
                .setPositiveButton("Leave", (d, w) -> finish())
                .setNegativeButton("Stay", null)
                .show();
    }

    private void finishSession() {
        StringBuilder sb = new StringBuilder();
        double vAvg = avg(verified);
        double sAvg = avg(selfChecked);
        sb.append("App-checked: ").append(verified.size()).append(" tasks, average ").append(Ui.pct(vAvg)).append('\n');
        sb.append("Self-checked: ").append(selfChecked.size()).append(selfChecked.isEmpty() ? "" : ", average " + Ui.pct(sAvg)).append("\n\n");

        Lesson lesson = curriculum.lesson(lessonDay);
        if (lesson != null) {
            for (String s : lesson.newSkills) if (!skillScores.containsKey(s) && !progress.skills.containsKey(s)) {
                progress.skills.put(s, ReviewScheduler.introduce(today));
            }
        }
        sb.append("Next reviews:\n");
        for (Map.Entry<String, List<Double>> e : skillScores.entrySet()) {
            ReviewScheduler.SkillState st = progress.skills.get(e.getKey());
            double a = avg(e.getValue());
            // Same-day practice of a brand-new skill isn't yet retrieval from memory, so its first review is always tomorrow.
            st = st == null ? ReviewScheduler.introduce(today) : ReviewScheduler.update(st, a, today);
            progress.skills.put(e.getKey(), st);
            long in = st.dueDay - today;
            sb.append("• ").append(Curriculum.skillName(e.getKey())).append(": ").append(Ui.pct(a))
                    .append(" → review ").append(in == 1 ? "tomorrow" : "in " + in + " days").append('\n');
        }
        if (lessonDay > progress.lessonsCompleted) {
            progress.lessonsCompleted = lessonDay;
            progress.lastLessonEpochDay = today;
        }
        progress.history.add(new Progress.Session(today, lessonDay, vAvg, verified.size(), sAvg, selfChecked.size()));
        Store.save(this, progress);

        EditText plan = new EditText(this);
        plan.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        plan.setHint("e.g. After breakfast, on the sofa, 10 minutes");
        plan.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        plan.setText(progress.practicePlan);
        LinearLayout box = Ui.vertical(this);
        int p = Ui.dp(this, 20);
        box.setPadding(p, 0, p, 0);
        box.addView(Ui.text(this, sb.toString() + "\nWhen and where will you do your next short session?", 14, false));
        box.addView(plan);
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle(lessonDay > 0 ? "Day " + lessonDay + " complete" : "Review complete")
                .setView(sv)
                .setCancelable(false)
                .setPositiveButton("Save & close", (d, w) -> {
                    progress.practicePlan = plan.getText().toString().trim();
                    Store.save(this, progress);
                    finish();
                })
                .show();
    }

    private static double avg(List<Double> l) {
        if (l.isEmpty()) return 0;
        double s = 0;
        for (double d : l) s += d;
        return s / l.size();
    }
}
