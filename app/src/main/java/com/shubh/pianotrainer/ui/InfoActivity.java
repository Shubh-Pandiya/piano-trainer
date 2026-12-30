package com.shubh.pianotrainer.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public final class InfoActivity extends Activity {
    public static final String METHOD = "method";
    public static final String KEYBOARD = "keyboard";
    private static final String EXTRA = "topic";

    public static void open(Activity a, String topic) {
        a.startActivity(new Intent(a, InfoActivity.class).putExtra(EXTRA, topic));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        boolean method = METHOD.equals(getIntent().getStringExtra(EXTRA));
        ScrollView sv = new ScrollView(this);
        LinearLayout root = Ui.vertical(this);
        sv.addView(root);
        Ui.applyInsets(sv, Ui.dp(this, 16));
        root.addView(Ui.text(this, method ? "How this app teaches" : "Using a real keyboard", 24, true));
        root.addView(Ui.text(this, "\n" + (method ? METHOD_TEXT : KEYBOARD_TEXT), 15, false));
        setContentView(sv);
    }

    private static final String METHOD_TEXT =
            "This app is built to help you make fast, measurable progress in short sessions. It can't promise a timeline — "
            + "progress depends on regular practice, ideally on a real instrument too.\n\n"
            + "WELL-SUPPORTED GENERAL LEARNING EVIDENCE\n"
            + "(mostly from memory and skill-learning research, not piano specifically)\n\n"
            + "• Retrieval practice: recalling something from memory strengthens it more than re-reading it "
            + "(e.g. Roediger & Karpicke, 2006). → Quick quizzes, \"from memory\" runs and review warm-ups.\n\n"
            + "• Spacing: reviews spread over days beat the same practice crammed together (e.g. Cepeda et al., 2006 meta-analysis). "
            + "→ Each skill gets an expanding review schedule (1, 2, 4, 7, 14, 30 days); weak reviews come back sooner.\n\n"
            + "• Specific, timely feedback helps when it says what to change (Hattie & Timperley, 2007). → Every wrong note "
            + "tells you the target, the finger, and which way to move; timed runs report early/late tendencies.\n\n"
            + "• Interleaving: mixing problem types can improve later performance, though it feels harder and results vary "
            + "by task (e.g. Kornell & Bjork, 2008; reviews by Dunlosky et al., 2013 rate it moderate). → After new material, "
            + "sessions mix earlier skills with the new one.\n\n"
            + "• Planning when and where you'll practise (implementation intentions) helps people follow through "
            + "(Gollwitzer & Sheeran, 2006). → You're asked for your next practice time at the end of a session.\n\n"
            + "MUSIC- AND PIANO-SPECIFIC EVIDENCE (smaller, more limited)\n\n"
            + "• In a study of pianists learning a passage, how they practised (fixing errors, slowing down, getting it right "
            + "several times) predicted results better than how long they practised (Duke, Simmons & Cash, 2009).\n"
            + "• Sleep after practising a keyboard melody was linked to better performance the next day "
            + "(Simmons & Duke, 2006). → The app suggests one new lesson per day.\n"
            + "• Deliberate practice matters but explains only part of the differences between musicians "
            + "(Macnamara et al., 2014 meta-analysis).\n\n"
            + "COMMON TEACHING PRACTICE (sensible, less directly tested)\n\n"
            + "• Slow, accurate practice with gradual tempo increases. → Tempo goes up only after two accurate runs in a row, "
            + "and drops after a rough one.\n"
            + "• Learning hands separately, then together; chunking a melody into short phrases.\n"
            + "• Finger numbers and counting aloud (\"ta\", \"ta-a\") for rhythm.\n\n"
            + "WHAT THE APP CAN AND CAN'T CHECK\n\n"
            + "APP-CHECKED tasks use your taps on this screen: right key, right finger hint, and timing against the click "
            + "(after calibrating your phone's delay). The app can't see your hands, so it can't check posture or which finger you "
            + "actually used, and a touch screen is not a weighted piano key. SELF-CHECK tasks on a real keyboard are rated by you and "
            + "kept separate from app-checked scores.";

    private static final String KEYBOARD_TEXT =
            "No cable or Bluetooth connection is needed — the app shows you what to play, and you rate real-keyboard tasks yourself.\n\n"
            + "FINDING YOUR PLACE\n"
            + "• Black keys come in groups of 2 and 3. Every C is just left of a group of 2.\n"
            + "• Middle C is the C nearest the centre of the keyboard (on many keyboards it's near the brand name). "
            + "The app's keyboard runs from the C below middle C (C3) to the C above (C5).\n\n"
            + "SETTING UP\n"
            + "• Sit centred on middle C, at a height where your forearms are roughly level with the keys.\n"
            + "• Sit far enough back that your elbows are slightly in front of your body.\n"
            + "• Fingers curved as if holding a small ball; play on the fingertips; thumb on its side tip.\n"
            + "• Shoulders loose. Stop if anything hurts.\n\n"
            + "DIGITAL KEYBOARD TIPS\n"
            + "• Turn on a piano sound and switch off auto-accompaniment.\n"
            + "• Use the app's metronome (on real-keyboard steps) or the keyboard's own.\n"
            + "• Prop the phone on the music stand so you can read the step strip.\n\n"
            + "PRACTISING WELL\n"
            + "• Play slowly enough to be right. Speed comes from accurate repetitions.\n"
            + "• When a spot breaks, isolate those 2–3 notes, play them correctly 3 times, then put them back.\n"
            + "• Count aloud during long notes.\n"
            + "• Rate yourself honestly — ratings only shape your own practice notes.\n\n"
            + "On an acoustic piano or a keyboard with full-size weighted keys, keys feel heavier than the screen. That's expected; "
            + "keep the same curved-finger shape and let the arm's weight help.";
}
