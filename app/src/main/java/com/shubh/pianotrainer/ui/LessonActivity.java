package com.shubh.pianotrainer.ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.shubh.pianotrainer.R;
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
public final class LessonActivity extends BaseActivity implements PianoView.Listener {
    @Override
    protected boolean allowsUpdatePrompt() {
        return false;
    }

    public static final String EXTRA_DAY = "day";
    public static final String EXTRA_FREE = "free";
    public static final String EXTRA_SONG = "song";
    private PracticeSong song;
    private MicInput mic;
    private int micGeneration, firstMicScores, firstMixedScores;
    private boolean usedMic, usedTouch;
    private MaterialButton useMic;
    private TextView micStatus;
    private final androidx.activity.result.ActivityResultLauncher<String> micPermission = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted && micEligible()) startMic();
                else showMicStatus("Microphone unavailable. You can still use the touch keyboard.");
            });

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler loadingHandler = new Handler(Looper.getMainLooper());
    private final Curriculum curriculum = new Curriculum();
    private Progress progress;
    private PianoSynth synth;
    private List<Exercise> plan = new ArrayList<>();
    private int pos;
    private int lessonDay;
    private boolean free;
    private long today;

    private enum Tone { NEUTRAL, GOOD, BAD, INFO }

    private TextView header, badge, title, body, feedbackText;
    private MaterialCardView feedbackCard;
    private ImageView feedbackIcon;
    private LinearProgressIndicator sessionProgress;
    private LinearLayout options, checklist;
    private HorizontalScrollView stripScroll;
    private StepStripView strip;
    private PianoView piano;
    private MaterialButton listenBtn, startBtn, nextBtn, metroBtn, slowerBtn, fasterBtn;
    private TextView tempoText, tempoGoal;
    private View tempoBox;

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
        song = PracticeSong.find(getIntent().getStringExtra(EXTRA_SONG));
        buildLayout();
        piano.setSargam(StudioActivity.sargamEnabled(this));
        strip.setSargam(StudioActivity.sargamEnabled(this) || song != null);
        piano.setRightHandOnly(song != null);
        strip.setRightHandOnly(song != null);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (findViewById(R.id.summary).getVisibility() == View.VISIBLE) saveSummaryAndFinish();
                else confirmExit();
            }
        });
        waitForSynth();
        if (free) {
            showFreePlay();
            return;
        }
        Lesson lesson = curriculum.lesson(lessonDay);
        plan = song == null ? SessionPlanner.build(curriculum, progress, today, lesson, new Random())
                : java.util.Collections.singletonList(song.exercise());
        if (plan.isEmpty()) {
            finish();
            return;
        }
        buildOutline();
        show(0);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopMic();
        stopAll();
    }

    /** Tones are synthesised once on a background thread; show a calm loading state until they are ready. */
    private void waitForSynth() {
        View loading = findViewById(R.id.loading);
        if (synth.isReady()) return;
        loading.setVisibility(View.VISIBLE);
        piano.setAlpha(0.35f);
        piano.setEnabled(false);
        loadingHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (synth.isReady()) {
                    loading.animate().alpha(0f).setDuration(200).withEndAction(() -> loading.setVisibility(View.GONE)).start();
                    piano.animate().alpha(1f).setDuration(250).start();
                    piano.setEnabled(true);
                } else {
                    loadingHandler.postDelayed(this, 100);
                }
            }
        }, 100);
    }

    private void buildLayout() {
        setContentView(R.layout.activity_lesson);
        Ui.insets(findViewById(R.id.root), true, true);
        Ui.insets(findViewById(R.id.summaryContent), true, true);
        header = findViewById(R.id.header);
        badge = findViewById(R.id.badge);
        title = findViewById(R.id.title);
        body = findViewById(R.id.body);
        useMic = findViewById(R.id.useMic);
        micStatus = findViewById(R.id.micStatus);
        useMic.setOnClickListener(v -> {
            if (mic != null) {
                stopMic();
                return;
            }
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startMic();
            } else {
                new MaterialAlertDialogBuilder(this).setTitle("Play on a real piano")
                        .setMessage("Allow the microphone to check single notes on this device. Lesson mic mode does not save or upload audio. You can keep using touch instead.")
                        .setNegativeButton("Use touch", null)
                        .setPositiveButton("Allow microphone", (d, w) -> micPermission.launch(android.Manifest.permission.RECORD_AUDIO))
                        .show();
            }
        });
        feedbackCard = findViewById(R.id.feedbackCard);
        feedbackIcon = findViewById(R.id.feedbackIcon);
        feedbackText = findViewById(R.id.feedbackText);
        sessionProgress = findViewById(R.id.progress);
        options = findViewById(R.id.options);
        checklist = findViewById(R.id.checklist);
        listenBtn = findViewById(R.id.listen);
        startBtn = findViewById(R.id.start);
        nextBtn = findViewById(R.id.next);
        metroBtn = findViewById(R.id.metronome);
        slowerBtn = findViewById(R.id.slower);
        fasterBtn = findViewById(R.id.faster);
        tempoText = findViewById(R.id.tempo);
        tempoGoal = findViewById(R.id.tempoGoal);
        tempoBox = findViewById(R.id.tempoBox);
        findViewById(R.id.close).setOnClickListener(v -> confirmExit());
        listenBtn.setOnClickListener(v -> demo());
        startBtn.setOnClickListener(v -> start());
        slowerBtn.setOnClickListener(v -> changeMetro(-6));
        fasterBtn.setOnClickListener(v -> changeMetro(6));
        metroBtn.setOnClickListener(v -> toggleMetronome());
        nextBtn.setOnClickListener(v -> next());

        stripScroll = findViewById(R.id.stripScroll);
        strip = new StepStripView(this);
        stripScroll.addView(strip);

        piano = new PianoView(this);
        piano.setListener(this);
        ((FrameLayout) findViewById(R.id.pianoHolder)).addView(piano, 0,
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        adaptToWindow();
    }

    @Override
    public void onConfigurationChanged(@androidx.annotation.NonNull android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        adaptToWindow();
    }

    /**
     * Landscape-first, tablet-aware layout: wide windows (e.g. a 13" tab) get a wider keyboard and a session
     * outline pane; portrait windows (large screens ignore the landscape request on Android 16+) cap the
     * keyboard height so instructions stay readable.
     */
    private void adaptToWindow() {
        android.content.res.Configuration c = getResources().getConfiguration();
        boolean portrait = c.screenHeightDp > c.screenWidthDp;
        updateKeyboardRange(c.screenWidthDp);
        View holder = findViewById(R.id.pianoHolder);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) holder.getLayoutParams();
        if (portrait) {
            lp.weight = 0;
            lp.height = Ui.dp(this, Math.min(c.screenHeightDp * 0.36f, 380));
        } else {
            lp.weight = 1.1f;
            lp.height = 0;
        }
        holder.setLayoutParams(lp);
        findViewById(R.id.outlineCard).setVisibility(!free && song == null && c.screenWidthDp >= 1000 ? View.VISIBLE : View.GONE);
        revealCurrentOutlineRow();
    }

    private void updateKeyboardRange(int widthDp) {
        // Find-all prompts and scoring use the same fixed set of keys on every device.
        boolean wide = widthDp >= 840 && (ex == null || ex.kind != Exercise.Kind.FIND);
        piano.setRange(wide ? Notes.WIDE_LOW : Notes.LOW, wide ? Notes.WIDE_HIGH : Notes.HIGH);
    }

    private final List<TextView> outlineRows = new ArrayList<>();
    private final Set<Integer> completed = new HashSet<>();

    private void buildOutline() {
        LinearLayout outline = findViewById(R.id.outline);
        for (int i = 0; i < plan.size(); i++) {
            TextView t = new TextView(this);
            t.setTextAppearance(R.style.TextAppearance_PT_BodyMedium);
            t.setText(plan.get(i).title);
            t.setMinHeight(Ui.dp(this, 40));
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setCompoundDrawablePadding(Ui.dp(this, 12));
            t.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
            outline.addView(t);
            outlineRows.add(t);
        }
    }

    private void updateOutline() {
        int onSurface = MaterialColors.getColor(piano, com.google.android.material.R.attr.colorOnSurface);
        int variant = MaterialColors.getColor(piano, com.google.android.material.R.attr.colorOnSurfaceVariant);
        int primary = MaterialColors.getColor(piano, androidx.appcompat.R.attr.colorPrimary);
        for (int i = 0; i < outlineRows.size(); i++) {
            TextView t = outlineRows.get(i);
            boolean cur = i == pos, doneRow = completed.contains(i);
            int icon = doneRow ? R.drawable.ic_check : cur ? R.drawable.ic_play_arrow
                    : plan.get(i).isAppVerified() ? R.drawable.ic_verified : plan.get(i).kind == Exercise.Kind.REAL ? R.drawable.ic_touch_app : R.drawable.ic_school;
            t.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
            int col = cur ? primary : doneRow ? onSurface : variant;
            t.setTextColor(col);
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(t, ColorStateList.valueOf(doneRow ? PianoView.GOOD : col));
            t.setTypeface(null, cur ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            if (cur) {
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setCornerRadius(Ui.dp(this, 12));
                g.setColor(MaterialColors.getColor(piano, com.google.android.material.R.attr.colorSecondaryContainer));
                t.setBackground(g);
            } else {
                t.setBackground(null);
            }
            t.setContentDescription((i + 1) + ". " + plan.get(i).title
                    + (cur ? ", current" : "") + (doneRow ? ", done" : ""));
        }
    }

    private void revealCurrentOutlineRow() {
        if (pos >= outlineRows.size() || findViewById(R.id.outlineCard).getVisibility() != View.VISIBLE) return;
        TextView row = outlineRows.get(pos);
        row.post(() -> {
            if (row.isShown() && pos < outlineRows.size() && outlineRows.get(pos) == row) {
                row.requestRectangleOnScreen(new android.graphics.Rect(0, 0, row.getWidth(), row.getHeight()), true);
            }
        });
    }

    /** Animated feedback banner: colour + icon + text, never colour alone. */
    private void feedback(Tone tone, CharSequence text) {
        if (text == null || text.length() == 0) {
            feedbackCard.setVisibility(View.GONE);
            feedbackText.setText("");
            return;
        }
        int bg, fg, icon;
        switch (tone) {
            case GOOD:
                bg = getColor(R.color.successContainer);
                fg = getColor(R.color.onSuccessContainer);
                icon = R.drawable.ic_check;
                break;
            case BAD:
                bg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorErrorContainer);
                fg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorOnErrorContainer);
                icon = R.drawable.ic_error_outline;
                break;
            case INFO:
                bg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorTertiaryContainer);
                fg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorOnTertiaryContainer);
                icon = R.drawable.ic_timer;
                break;
            default:
                bg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorSurfaceContainerHigh);
                fg = MaterialColors.getColor(feedbackCard, com.google.android.material.R.attr.colorOnSurface);
                icon = R.drawable.ic_info;
        }
        boolean wasHidden = feedbackCard.getVisibility() != View.VISIBLE;
        feedbackCard.setCardBackgroundColor(bg);
        feedbackCard.setStrokeWidth(0);
        feedbackText.setTextColor(fg);
        feedbackIcon.setImageResource(icon);
        feedbackIcon.setImageTintList(ColorStateList.valueOf(fg));
        feedbackText.setText(text);
        feedbackCard.setVisibility(View.VISIBLE);
        if (wasHidden) {
            feedbackCard.setAlpha(0f);
            feedbackCard.setTranslationY(Ui.dp(this, 6));
            feedbackCard.animate().alpha(1f).translationY(0).setDuration(180).start();
        } else if (tone == Tone.BAD) {
            feedbackCard.animate().cancel();
            feedbackCard.setTranslationX(0);
            feedbackCard.animate().translationX(Ui.dp(this, 5)).setDuration(45)
                    .withEndAction(() -> feedbackCard.animate().translationX(-Ui.dp(this, 4)).setDuration(60)
                            .withEndAction(() -> feedbackCard.animate().translationX(0).setDuration(60).start()).start()).start();
        }
    }

    private void showFreePlay() {
        header.setText("Free play");
        badge.setVisibility(View.GONE);
        sessionProgress.setVisibility(View.GONE);
        title.setText("Explore the keyboard");
        body.setText("Play anything. Try the C position, your pieces, or make up a tune. Use the metronome to practise steady time.");
        listenBtn.setVisibility(View.GONE);
        startBtn.setText("Note names");
        startBtn.setIconResource(R.drawable.ic_music_note);
        startBtn.setOnClickListener(v -> {
            piano.setShowNames(!piano.isShowingNames());
            Haptics.tick(v);
        });
        metroBpm = 72;
        nextBtn.setText("Done");
        nextBtn.setIconResource(R.drawable.ic_check);
        nextBtn.setOnClickListener(v -> finish());
        stripScroll.setVisibility(View.GONE);
        updateTempoText();
    }

    // ---------- exercise lifecycle ----------

    private void show(int i) {
        stopAll();
        pos = i;
        ex = plan.get(i);
        if (!micEligible()) stopMic();
        useMic.setVisibility(micEligible() ? View.VISIBLE : View.GONE);
        usedMic = usedTouch = false;
        updateKeyboardRange(getResources().getConfiguration().screenWidthDp);
        firstScore = null;
        done = false;
        checker = null;
        found.clear();
        findErrors = 0;
        played.clear();
        taps.clear();

        header.setText((song != null ? "Song practice" : lessonDay > 0 ? "Day " + lessonDay : "Review & mix")
                + "  ·  " + (i + 1) + " of " + plan.size());
        sessionProgress.setProgressCompat(Math.round(1000f * i / plan.size()), true);
        updateOutline();
        revealCurrentOutlineRow();
        if (ex.kind == Exercise.Kind.INFO) setBadge("Learn", R.drawable.ic_school, Tone.NEUTRAL);
        else if (ex.isAppVerified()) setBadge("App-checked", R.drawable.ic_verified, Tone.GOOD);
        else setBadge("Self-check", R.drawable.ic_touch_app, Tone.INFO);
        title.setText(ex.title + (ex.recall && !ex.title.toLowerCase(java.util.Locale.ROOT).contains("memory") ? " · from memory" : ""));
        body.setText(ex.text);
        if (ex.kind == Exercise.Kind.PLAY && !micEligible()) {
            body.append("\nUse touch for this exercise. Piano mic checks single notes only.");
        }
        feedback(Tone.NEUTRAL, "");
        View texts = findViewById(R.id.texts);
        texts.setAlpha(0f);
        texts.setTranslationX(Ui.dp(this, 20));
        texts.animate().alpha(1f).translationX(0).setDuration(240).start();
        ((androidx.core.widget.NestedScrollView) findViewById(R.id.textScroll)).scrollTo(0, 0);
        options.removeAllViews();
        checklist.removeAllViews();
        piano.clearMarks();
        piano.clearTargets();
        piano.setShowNames(ex.kind == Exercise.Kind.INFO || ex.kind == Exercise.Kind.TAP_BEAT || ex.showLabels);
        findViewById(R.id.pianoHolder).setVisibility(ex.kind == Exercise.Kind.QUIZ || ex.kind == Exercise.Kind.REAL ? View.GONE : View.VISIBLE);

        boolean hasSteps = ex.steps != null;
        stripScroll.setVisibility(hasSteps ? View.VISIBLE : View.GONE);
        if (hasSteps) {
            strip.setSteps(ex.steps, ex.recall);
            stripScroll.scrollTo(0, 0);
        }
        listenBtn.setVisibility(hasSteps && !ex.recall ? View.VISIBLE : View.GONE);
        listenBtn.setEnabled(mic == null);
        startBtn.setVisibility(View.GONE);
        startBtn.setOnClickListener(v -> start());
        boolean showMetro = ex.kind == Exercise.Kind.REAL;
        metroBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        slowerBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        fasterBtn.setVisibility(showMetro ? View.VISIBLE : View.GONE);
        tempoBox.setVisibility(View.GONE);
        startBtn.setIconResource(R.drawable.ic_play_arrow);
        nextBtn.setText(i == plan.size() - 1 ? "Finish" : getString(R.string.next));

        switch (ex.kind) {
            case INFO:
                done = true;
                break;
            case FIND:
                feedback(Tone.NEUTRAL, "Found 0 of " + ex.targets.length);
                break;
            case QUIZ:
                buildQuiz();
                break;
            case PLAY:
                if (ex.timed) {
                    startBtn.setVisibility(View.VISIBLE);
                    startBtn.setText(R.string.start);
                    showTempo(progress.tempoFor(ex), "goal " + ex.targetBpm);
                    if (!ex.recall) piano.setTargets(ex.steps.get(0));
                } else {
                    beginUntimed();
                }
                break;
            case TAP_BEAT:
                startBtn.setVisibility(View.VISIBLE);
                startBtn.setText(R.string.start);
                showTempo(ex.startBpm, "BPM");
                break;
            case REAL:
                metroBpm = ex.startBpm;
                updateTempoText();
                buildReal();
                break;
        }
        refreshNext();
    }

    private void setBadge(String s, int icon, Tone tone) {
        int bg, fg;
        if (tone == Tone.GOOD) {
            bg = getColor(R.color.successContainer);
            fg = getColor(R.color.onSuccessContainer);
        } else if (tone == Tone.INFO) {
            bg = MaterialColors.getColor(badge, com.google.android.material.R.attr.colorTertiaryContainer);
            fg = MaterialColors.getColor(badge, com.google.android.material.R.attr.colorOnTertiaryContainer);
        } else {
            bg = MaterialColors.getColor(badge, com.google.android.material.R.attr.colorSecondaryContainer);
            fg = MaterialColors.getColor(badge, com.google.android.material.R.attr.colorOnSecondaryContainer);
        }
        badge.setText(s);
        badge.setTextColor(fg);
        badge.setBackgroundTintList(ColorStateList.valueOf(bg));
        badge.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        badge.setCompoundDrawableTintList(ColorStateList.valueOf(fg));
    }

    private void showTempo(int bpm, String caption) {
        tempoBox.setVisibility(View.VISIBLE);
        tempoText.setText(String.valueOf(bpm));
        tempoGoal.setText(caption);
        tempoBox.setContentDescription(bpm + " beats per minute, " + caption);
    }

    private void refreshNext() {
        if (done && !free && !completed.contains(pos)) {
            completed.add(pos);
            updateOutline();
        }
        nextBtn.setEnabled(done && !running);
        useMic.setEnabled(!running);
    }

    private void next() {
        stopAll();
        if (pos + 1 < plan.size()) show(pos + 1);
        else finishSession();
    }

    /** Called with each completed attempt; the first attempt is what counts for spaced review (it reflects retention). */
    private void scored(double score, int bpm) {
        if (ex.isAppVerified()) {
            progress.recordAttempt(ex.id, score, bpm);
            setBadge(usedMic ? usedTouch ? "Mixed input" : "Mic-verified" : "App-checked",
                    R.drawable.ic_verified, Tone.GOOD);
        }
        if (firstScore == null) {
            firstScore = score;
            if (ex.isAppVerified()) {
                verified.add(score);
                if (usedMic && !usedTouch) firstMicScores++;
                if (usedMic && usedTouch) firstMixedScores++;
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
        if (mic == null) synth.play(midi);
        acceptKey(midi, uptimeMs, false);
    }

    private boolean micEligible() {
        return free || ex != null && (ex.kind == Exercise.Kind.FIND || ex.kind == Exercise.Kind.TAP_BEAT
                || ex.kind == Exercise.Kind.PLAY && ex.steps.stream().allMatch(s -> s.midis.length == 1));
    }

    private void showMicStatus(String status) {
        micStatus.setVisibility(View.VISIBLE);
        micStatus.setText(status);
    }

    private void startMic() {
        if (!micEligible() || mic != null || running) return;
        stopAll();
        int generation = ++micGeneration;
        useMic.setText("Stop piano mic");
        listenBtn.setEnabled(false);
        metroBtn.setEnabled(false);
        showMicStatus("Calibrating room noise · stay quiet");
        mic = new MicInput(new MicInput.Listener() {
            @Override
            public void frame(String status, int onset, long timestamp) {
                runOnUiThread(() -> {
                    if (generation != micGeneration) return;
                    showMicStatus(status);
                    if (onset >= 0) {
                        piano.flash(onset, PianoView.RH);
                        acceptKey(onset, timestamp, true);
                    }
                });
            }

            @Override
            public void failed() {
                runOnUiThread(() -> {
                    if (generation != micGeneration) return;
                    stopMic();
                    showMicStatus("Could not start or read the microphone. Touch is ready.");
                });
            }
        });
    }

    private void stopMic() {
        ++micGeneration;
        if (mic == null) return;
        mic.stop();
        mic = null;
        useMic.setText("Use piano mic");
        micStatus.setVisibility(View.GONE);
        listenBtn.setEnabled(true);
        metroBtn.setEnabled(true);
    }

    private void acceptKey(int midi, long uptimeMs, boolean fromMic) {
        if (free || ex == null) return;
        switch (ex.kind) {
            case FIND:
                usedMic |= fromMic;
                usedTouch |= !fromMic;
                onFind(midi);
                break;
            case PLAY:
                if (ex.timed) {
                    if (running && uptimeMs >= t0 - TimedEvaluator.beatMs(runBpm) / 2) {
                        usedMic |= fromMic;
                        usedTouch |= !fromMic;
                        played.add(new TimedEvaluator.Played(midi, uptimeMs - t0 - (fromMic ? 0 : progress.latencyMs)));
                    }
                } else {
                    usedMic |= fromMic;
                    usedTouch |= !fromMic;
                    onUntimed(midi);
                }
                break;
            case TAP_BEAT:
                if (running && uptimeMs >= t0 - TimedEvaluator.beatMs(runBpm) / 2) {
                    usedMic |= fromMic;
                    usedTouch |= !fromMic;
                    taps.add(uptimeMs - t0);
                }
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
            feedback(Tone.GOOD, "Yes — " + Notes.name(midi) + ". Found " + found.size() + " of " + ex.targets.length);
            if (found.size() == ex.targets.length) {
                double s = (double) ex.targets.length / (ex.targets.length + findErrors);
                feedback(Tone.GOOD, "All found! Accuracy " + Ui.pct(s) + (findErrors == 0 ? " — perfect." : " (" + findErrors + " wrong tap" + (findErrors == 1 ? "" : "s") + ")."));
                Haptics.confirm(piano);
                scored(s, 0);
            }
        } else {
            findErrors++;
            piano.flash(midi, PianoView.BAD);
            String want = Notes.letter(ex.targets[0]);
            Haptics.reject(piano);
            feedback(Tone.BAD, "That's " + Notes.letter(midi) + ", not " + want + ". " + hintFor(want));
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
            MaterialButton b = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(ex.options[i]);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setMinHeight(Ui.dp(this, 52));
            b.setAllCaps(false);
            b.setOnClickListener(v -> {
                boolean right = choice == ex.answer;
                if (firstScore == null) scored(right ? 1.0 : 0.0, 0);
                if (right) {
                    Haptics.confirm(v);
                    feedback(Tone.GOOD, "Correct! " + ex.explanation);
                    b.setIconResource(R.drawable.ic_check);
                    b.setStrokeColor(ColorStateList.valueOf(PianoView.GOOD));
                    b.setIconTint(ColorStateList.valueOf(PianoView.GOOD));
                    for (int k = 0; k < options.getChildCount(); k++) options.getChildAt(k).setEnabled(k == choice);
                    b.setClickable(false);
                } else {
                    Haptics.reject(v);
                    feedback(Tone.BAD, "Not quite — try again.");
                    b.setIconResource(R.drawable.ic_close);
                    b.setEnabled(false);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(this, 4);
            options.addView(b, lp);
        }
    }

    // ---------- untimed PLAY ----------

    private void beginUntimed() {
        usedMic = usedTouch = false;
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
                Haptics.reject(piano);
                feedback(Tone.BAD, checker.feedback() + (ex.recall && checker.errorsOnStep() >= 2 ? " (Hint shown.)" : ""));
                break;
            case CORRECT_PARTIAL:
                piano.flash(midi, PianoView.GOOD);
                feedback(Tone.GOOD, checker.feedback());
                break;
            case STEP_DONE:
                piano.flash(midi, PianoView.GOOD);
                if (feedbackCard.getVisibility() == View.VISIBLE) feedback(Tone.GOOD, "Good — keep going.");
                break;
            case COMPLETE:
                piano.flash(midi, PianoView.GOOD);
                double s = checker.score();
                Haptics.confirm(piano);
                feedback(s >= 0.85 ? Tone.GOOD : Tone.NEUTRAL, "Complete! Accuracy " + Ui.pct(s) + " (" + checker.errors() + " wrong note" + (checker.errors() == 1 ? "" : "s") + "). "
                        + (s >= 0.85 ? "Solid." : "Try once more for a cleaner run — or move on."));
                scored(s, 0);
                startBtn.setVisibility(View.VISIBLE);
                startBtn.setText("Again");
                startBtn.setIconResource(R.drawable.ic_replay);
                startBtn.setOnClickListener(v -> {
                    startBtn.setOnClickListener(x -> start());
                    feedback(Tone.NEUTRAL, "");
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
        usedMic = usedTouch = false;
        runBpm = ex.kind == Exercise.Kind.TAP_BEAT ? ex.startBpm : progress.tempoFor(ex);
        long beat = TimedEvaluator.beatMs(runBpm);
        int beats = ex.kind == Exercise.Kind.TAP_BEAT ? ex.beats : (int) Math.ceil(Step.totalBeats(ex.steps));
        played.clear();
        taps.clear();
        piano.clearMarks();
        running = true;
        refreshNext();
        startBtn.setEnabled(false);
        feedback(Tone.INFO, "Listen to the count-in… 1  2  3  4");
        if (mic != null) feedback(Tone.INFO, "Watch the count-in · mic mode uses silent beats");
        long startAt = SystemClock.uptimeMillis() + 400;
        t0 = startAt + 4 * beat;
        for (int i = 0; i < 4; i++) {
            final int n = i;
            handler.postAtTime(() -> {
                if (mic == null) synth.click(n == 0);
                Haptics.tick(piano);
                feedback(Tone.INFO, "Count-in: " + (n + 1));
            }, startAt + i * beat);
        }
        for (int k = 0; k < beats; k++) {
            final int n = k;
            handler.postAtTime(() -> {
                if (mic == null) synth.click(n % 4 == 0);
                if (mic != null) feedback(Tone.INFO, "Play · beat " + (n + 1) + " of " + beats);
                else if (n == 0) feedback(Tone.INFO, ex.kind == Exercise.Kind.TAP_BEAT ? "Tap with the clicks!" : "Play!");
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
        startBtn.setText("Again");
        startBtn.setIconResource(R.drawable.ic_replay);
        strip.setCurrent(-1);
        piano.clearTargets();
        if (ex.kind == Exercise.Kind.TAP_BEAT) {
            TimedEvaluator.BeatReport r = TimedEvaluator.evaluateBeat(runBpm, ex.beats, taps);
            String extra = "";
            if (r.calibrationUsable && !usedMic) {
                progress.latencyMs = r.medianOffsetMs;
                extra = r.medianOffsetMs >= 0
                        ? " Timing calibrated: your taps land about " + r.medianOffsetMs + " ms late on this device. Future scores will allow for that."
                        : " Timing calibrated: your taps land about " + (-r.medianOffsetMs) + " ms early on this device. Future scores will allow for that.";
            } else if (!usedMic && firstScore == null) {
                extra = " Try again for a steadier run so the app can calibrate your device's delay.";
            }
            feedback(r.score >= 0.85 ? Tone.GOOD : Tone.NEUTRAL, r.feedback + extra);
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
            if (r.score >= 0.85) Haptics.confirm(piano);
            feedback(r.score >= 0.85 ? Tone.GOOD : r.score < 0.6 ? Tone.BAD : Tone.NEUTRAL,
                    "Score " + Ui.pct(r.score) + " at " + runBpm + " BPM. " + r.feedback + " " + tempoMsg);
            showTempo(ladder.bpm, "goal " + ex.targetBpm);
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
        TextView hint = Ui.body(this, "Tick what you actually did, then rate it honestly. Self-ratings are kept separate from app-checked scores.");
        hint.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        checklist.addView(hint);
        for (String item : ex.checklist) {
            MaterialCheckBox cb = new MaterialCheckBox(this);
            cb.setText(item);
            cb.setMinHeight(Ui.dp(this, 48));
            cb.setOnCheckedChangeListener((v, on) -> Haptics.tick(v));
            checklist.addView(cb);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"Solid", "Some slips", "Struggled", "Skip — no keyboard"};
        double[] values = {1.0, 0.7, 0.4, -1};
        for (int i = 0; i < labels.length; i++) {
            final double v = values[i];
            final String label = labels[i];
            MaterialButton b = new MaterialButton(this, null, i == 3 ? android.R.attr.borderlessButtonStyle
                    : com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(label);
            b.setOnClickListener(x -> {
                stopMetronome();
                int checked = 0;
                for (int k = 0; k < checklist.getChildCount(); k++) {
                    View c = checklist.getChildAt(k);
                    if (c instanceof MaterialCheckBox && ((MaterialCheckBox) c).isChecked()) checked++;
                }
                Haptics.confirm(x);
                if (v < 0) {
                    feedback(Tone.NEUTRAL, "Skipped — try it next time you're at a keyboard.");
                    done = true;
                    refreshNext();
                } else {
                    feedback(Tone.INFO, "Self-check recorded: " + label + " (" + checked + "/" + ex.checklist.length + " items ticked).");
                    scored(v, metroBpm);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 8));
            row.addView(b, lp);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(row);
        checklist.addView(hs);
    }

    private void toggleMetronome() {
        if (metronomeOn) stopMetronome();
        else {
            metronomeOn = true;
            metroBtn.setText("Stop");
            metroBtn.setIconResource(R.drawable.ic_pause);
            tick(SystemClock.uptimeMillis() + 100, 0);
        }
    }

    private void tick(long at, int n) {
        handler.postAtTime(() -> {
            if (!metronomeOn) return;
            synth.click(n % 4 == 0);
            if (n % 4 == 0) tempoBox.animate().scaleX(1.12f).scaleY(1.12f).setDuration(70)
                    .withEndAction(() -> tempoBox.animate().scaleX(1f).scaleY(1f).setDuration(120).start()).start();
            tick(at + TimedEvaluator.beatMs(metroBpm), n + 1);
        }, at);
    }

    private void stopMetronome() {
        metronomeOn = false;
        if (metroBtn != null) {
            metroBtn.setText(R.string.metronome);
            metroBtn.setIconResource(R.drawable.ic_timer);
        }
    }

    private void changeMetro(int d) {
        metroBpm = Math.max(40, Math.min(160, metroBpm + d));
        Haptics.tick(tempoBox);
        updateTempoText();
    }

    private void updateTempoText() {
        showTempo(metroBpm, "BPM");
    }

    private void stopAll() {
        handler.removeCallbacksAndMessages(null);
        running = false;
        stopMetronome();
        if (startBtn != null) startBtn.setEnabled(true);
        if (useMic != null) useMic.setEnabled(true);
    }

    // ---------- session end ----------

    private void confirmExit() {
        if (free) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Leave this session?")
                .setMessage("Scores so far are saved, but the session won't count as complete and review scheduling won't update.")
                .setPositiveButton("Leave", (d, w) -> finish())
                .setNegativeButton("Stay", null)
                .show();
    }

    private void finishSession() {
        stopAll();
        stopMic();
        if (song != null) {
            new MaterialAlertDialogBuilder(this).setTitle(song.title + " · complete")
                    .setMessage(Ui.pct(avg(verified)) + " accuracy · " + (firstMicScores > 0
                            ? "Mic-verified" : firstMixedScores > 0 ? "Mixed mic and touch" : "Touch-verified"))
                    .setPositiveButton("Back to studio", (d, w) -> finish())
                    .setOnCancelListener(d -> finish()).show();
            return;
        }
        double vAvg = avg(verified);
        double sAvg = avg(selfChecked);
        Lesson lesson = curriculum.lesson(lessonDay);
        if (lesson != null) {
            for (String s : lesson.newSkills) if (!skillScores.containsKey(s) && !progress.skills.containsKey(s)) {
                progress.skills.put(s, ReviewScheduler.introduce(today));
            }
        }
        LinearLayout reviews = findViewById(R.id.sumReviews);
        reviews.removeAllViews();
        for (Map.Entry<String, List<Double>> e : skillScores.entrySet()) {
            ReviewScheduler.SkillState st = progress.skills.get(e.getKey());
            double a = avg(e.getValue());
            // Same-day practice of a brand-new skill isn't yet retrieval from memory, so its first review is always tomorrow.
            st = st == null ? ReviewScheduler.introduce(today) : ReviewScheduler.update(st, a, today);
            progress.skills.put(e.getKey(), st);
            long in = st.dueDay - today;
            Ui.row(this, reviews, Curriculum.skillName(e.getKey()) + " · " + Ui.pct(a), in == 1 ? "Tomorrow" : "In " + in + " days");
        }
        if (skillScores.isEmpty()) reviews.addView(Ui.body(this, "New skills from today come back tomorrow."));
        if (lessonDay > progress.lessonsCompleted) {
            progress.lessonsCompleted = lessonDay;
            progress.lastLessonEpochDay = today;
        }
        progress.history.add(new Progress.Session(today, lessonDay, vAvg, verified.size(), sAvg, selfChecked.size()));
        Store.save(this, progress);

        sessionProgress.setProgressCompat(1000, true);
        ((TextView) findViewById(R.id.sumTitle)).setText(lessonDay > 0 ? "Day " + lessonDay + " complete" : "Review complete");
        ((TextView) findViewById(R.id.sumBody)).setText(vAvg >= 0.85 ? "Excellent, accurate work. Tomorrow's review will lock it in."
                : "Good session. Mistakes now are what make tomorrow's review stick.");
        LinearLayout rings = findViewById(R.id.rings);
        rings.removeAllViews();
        ScoreRingView r1 = new ScoreRingView(this);
        r1.setScore((float) vAvg, "App-checked · " + verified.size(), PianoView.RH);
        rings.addView(r1);
        if (firstMicScores + firstMixedScores > 0) {
            rings.addView(Ui.body(this, "Mic-verified: " + firstMicScores + " · Mixed input: " + firstMixedScores));
        }
        if (!selfChecked.isEmpty()) {
            ScoreRingView r2 = new ScoreRingView(this);
            r2.setScore((float) sAvg, "Self-checked · " + selfChecked.size(), getColor(R.color.brass));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.dp(this, 24));
            rings.addView(r2, lp);
        }
        TextInputEditText plan = findViewById(R.id.planInput);
        plan.setText(progress.practicePlan);
        findViewById(R.id.sumDone).setOnClickListener(v -> saveSummaryAndFinish());

        View summary = findViewById(R.id.summary);
        findViewById(R.id.root).setVisibility(View.GONE);
        summary.setVisibility(View.VISIBLE);
        summary.setAlpha(0f);
        summary.animate().alpha(1f).setDuration(300).start();
        View trophy = findViewById(R.id.trophy);
        trophy.setScaleX(0.4f);
        trophy.setScaleY(0.4f);
        trophy.animate().scaleX(1f).scaleY(1f).setStartDelay(150).setDuration(450)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
        Haptics.confirm(summary);
        summary.announceForAccessibility(((TextView) findViewById(R.id.sumTitle)).getText());
    }

    private void saveSummaryAndFinish() {
        TextInputEditText plan = findViewById(R.id.planInput);
        progress.practicePlan = plan.getText() == null ? "" : plan.getText().toString().trim();
        Store.save(this, progress);
        finish();
    }

    private static double avg(List<Double> l) {
        if (l.isEmpty()) return 0;
        double s = 0;
        for (double d : l) s += d;
        return s / l.size();
    }
}
