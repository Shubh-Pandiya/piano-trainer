package com.shubh.pianotrainer.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Week-one content. All melodies are original, simple exercises written for this app.
 * Keyboard range is C3–C5; right-hand C position is C4–G4 (fingers 1–5), left-hand C position is C3–G3 (fingers 5–1).
 */
public final class Curriculum {

    public static final Map<String, String> SKILL_NAMES = new LinkedHashMap<>();
    static {
        SKILL_NAMES.put("geo-c", "Finding C");
        SKILL_NAMES.put("fingers", "Finger numbers");
        SKILL_NAMES.put("rh-cde", "Right hand C-D-E");
        SKILL_NAMES.put("beat", "Steady beat");
        SKILL_NAMES.put("geo-names", "White-key names");
        SKILL_NAMES.put("rh-c-pos", "Right-hand C position");
        SKILL_NAMES.put("rhythm-long", "Half & whole notes");
        SKILL_NAMES.put("lh-c-pos", "Left-hand C position");
        SKILL_NAMES.put("melody-1", "Morning Steps");
        SKILL_NAMES.put("chord-c", "C major chord");
        SKILL_NAMES.put("hands-alt", "Echo Walk (hands take turns)");
        SKILL_NAMES.put("hands-together", "Little Lantern (hands together)");
    }

    static final String CDE = "C4/1:1 D4/2:1 E4/3:1 D4/2:1 C4/1:2";
    static final String FIVE = "C4/1 D4/2 E4/3 F4/4 G4/5 F4/4 E4/3 D4/2 C4/1:2";
    static final String FIVE_TIMED = "C4/1:1 D4/2:1 E4/3:1 F4/4:1 G4/5:1 F4/4:1 E4/3:1 D4/2:1 C4/1:1";
    static final String LONG_RH = "C4/1:1 D4/2:1 E4/3:2 F4/4:1 E4/3:1 D4/2:2 C4/1:4";
    static final String LH_WALK = "C3/5 D3/4 E3/3 F3/2 G3/1 F3/2 E3/3 D3/4 C3/5:2";
    static final String LH_TIMED = "C3/5:1 D3/4:1 E3/3:1 F3/2:1 G3/1:2 E3/3:2 C3/5:4";
    static final String MORNING_A = "C4/1:1 E4/3:1 D4/2:1 F4/4:1 E4/3:1 G4/5:1 F4/4:2";
    static final String MORNING_B = "E4/3:1 D4/2:1 C4/1:1 D4/2:1 E4/3:2 C4/1:2";
    static final String MORNING = MORNING_A + " " + MORNING_B;
    static final String CHORDS = "C4/1+E4/3+G4/5:2 C3/5+E3/3+G3/1:2 C4/1+E4/3+G4/5:2 C3/5+E3/3+G3/1:2";
    static final String ECHO = "E4/3:1 F4/4:1 G4/5:2 G3/1:1 F3/2:1 E3/3:2 D4/2:1 E4/3:1 F4/4:2 F3/2:1 E3/3:1 D3/4:2 "
            + "E4/3:1 D4/2:1 C4/1:2 E3/3:1 D3/4:1 C3/5:2";
    static final String LANTERN_LH = "C3/5:4 G3/1:4 C3/5:4 G3/1:4 C3/5:4 C3/5:4";
    static final String LANTERN = "C3/5+E4/3:1 G4/5:1 F4/4:1 D4/2:1 G3/1+E4/3:2 C4/1:2 C3/5+D4/2:1 F4/4:1 E4/3:1 C4/1:1 "
            + "G3/1+D4/2:4 C3/5+E4/3:1 D4/2:1 E4/3:1 G4/5:1 C3/5+C4/1:4";

    private final List<Lesson> lessons;

    public Curriculum() {
        List<Lesson> l = new ArrayList<>();
        l.add(day1());
        l.add(day2());
        l.add(day3());
        l.add(day4());
        l.add(day5());
        l.add(day6());
        l.add(day7());
        lessons = Collections.unmodifiableList(l);
    }

    public List<Lesson> lessons() {
        return lessons;
    }

    public Lesson lesson(int day) {
        return day >= 1 && day <= lessons.size() ? lessons.get(day - 1) : null;
    }

    public static String skillName(String id) {
        String n = SKILL_NAMES.get(id);
        return n == null ? id : n;
    }

    private static Lesson lesson(int day, String title, String goal, String[] skills, Exercise... ex) {
        return new Lesson(day, title, goal, Arrays.asList(skills), Arrays.asList(ex));
    }

    private Lesson day1() {
        return lesson(1, "Find your way around", "Find any C, know your finger numbers, play C-D-E, and feel a steady beat.",
                new String[]{"geo-c", "fingers", "rh-cde", "beat"},
                Exercise.info("d1-welcome", "How sessions work",
                        "Each session is about 10 minutes of short, active tasks. Most tasks are checked by the app "
                                + "(marked “App-checked”); real-keyboard tasks are rated by you (marked “Self-check”).\n\n"
                                + "Mistakes are useful information — the feedback tells you exactly what to change.\n\n"
                                + "Posture: sit tall, forearms roughly level with the keys, shoulders loose, fingers gently curved "
                                + "as if holding a small ball."),
                Exercise.info("d1-geo", "Black keys are your map",
                        "Black keys come in groups of 2 and 3. Every C is the white key just LEFT of a group of 2 black keys.\n\n"
                                + "Middle C is the C nearest the middle of a keyboard. On this screen it's marked with a small dot."),
                Exercise.find("d1-find-c", "geo-c", "Find every C",
                        "Tap every C on the keyboard (there are 3). Note names are hidden — use the groups of 2 black keys.",
                        Notes.allOf("C"), false),
                Exercise.info("d1-fingers", "Finger numbers",
                        "Both hands use the same numbers: thumb = 1, index = 2, middle = 3, ring = 4, pinky = 5.\n\n"
                                + "Try it now: wiggle each finger of each hand while saying its number out loud."),
                Exercise.quiz("d1-q1", "fingers", "Which finger is number 1?",
                        new String[]{"Pinky", "Thumb", "Index"}, 1, "Thumb = 1 on both hands."),
                Exercise.quiz("d1-q2", "fingers", "Your finger 3 is your…",
                        new String[]{"Index finger", "Middle finger", "Ring finger"}, 1, "Count from the thumb: 1, 2, 3 = middle."),
                Exercise.quiz("d1-q3", "fingers", "Your left-hand finger 5 is your…",
                        new String[]{"Pinky", "Thumb", "Ring finger"}, 0, "Pinky = 5 on both hands."),
                Exercise.infoDemo("d1-cde-demo", "Listen first",
                        "Tap LISTEN to hear C-D-E-D-C. Then rest your right thumb on middle C, finger 2 on D, finger 3 on E.",
                        CDE, 72),
                Exercise.play("d1-cde", "rh-cde", "Play C-D-E-D-C",
                        "Right hand, fingers 1-2-3-2-1. The lit key shows the next note; the number is the finger to use.", CDE),
                Exercise.play("d1-cde-recall", "rh-cde", "Now from memory",
                        "Same pattern with no hints. Pulling it from memory is what makes it stick.", CDE).asRecall(),
                Exercise.tapBeat("d1-beat", "beat", "Feel the beat",
                        "After 4 count-in clicks, tap any key exactly on each of the next 8 clicks. This trains a steady pulse "
                                + "and also measures your phone's touch/sound delay so later timing scores are fair.", 60, 8),
                Exercise.real("d1-real", "rh-cde", "Transfer to a real keyboard",
                        "Use any piano or keyboard (no connection needed). No instrument today? Tap SKIP — don't rate a mime as real practice.",
                        60,
                        "Find every C using the groups of 2 black keys.",
                        "Find middle C (near the centre; often under the brand name). Sit with it in front of you.",
                        "Right thumb on middle C: play C-D-E-D-C three times, saying the finger numbers aloud.",
                        "Fingers stayed curved and the wrist stayed level."));
    }

    private Lesson day2() {
        return lesson(2, "Five fingers, five notes", "Name every white key and play the right-hand C position in time.",
                new String[]{"geo-names", "rh-c-pos"},
                Exercise.info("d2-names", "The musical alphabet",
                        "White keys repeat A B C D E F G.\n\n• D sits between the 2 black keys.\n• E is just right of the 2 black keys.\n"
                                + "• F is just left of the 3 black keys.\n• G and A are inside the group of 3.\n• B is the last white key before the next C."),
                Exercise.find("d2-find-d", "geo-names", "Find every D", "Tap every D (there are 2). Names are hidden.", Notes.allOf("D"), false),
                Exercise.find("d2-find-f", "geo-names", "Find every F", "Tap every F (there are 2).", Notes.allOf("F"), false),
                Exercise.quiz("d2-q1", "geo-names", "Which white key is directly LEFT of a group of 3 black keys?",
                        new String[]{"C", "F", "G"}, 1, "F is left of the 3-group, just like C is left of the 2-group."),
                Exercise.find("d2-find-a", "geo-names", "Find every A", "Tap every A (there are 2).", Notes.allOf("A"), false),
                Exercise.play("d2-five", "rh-c-pos", "Right-hand C position",
                        "Thumb on middle C, one finger per key up to G (finger 5). Walk up and back down.", FIVE),
                Exercise.infoDemo("d2-quarter", "One note per beat",
                        "A quarter note lasts 1 beat — say \"ta\". In the strip above the keyboard, each box is sized by its beats. "
                                + "Timed tasks begin with 4 count-in clicks. Tap LISTEN.", "C4/1:1 C4/1:1 C4/1:1 C4/1:1", 60),
                Exercise.timed("d2-five-timed", "rh-c-pos", "Five-finger walk with the click",
                        "One note per click. Accuracy first: the tempo goes up only after two accurate runs in a row.",
                        FIVE_TIMED, 60, 96),
                Exercise.real("d2-real", "rh-c-pos", "Transfer to a real keyboard", "Use the metronome button here if you like.", 60,
                        "Say every white key name aloud from one C up to the next C.",
                        "Right hand in C position, thumb on middle C.",
                        "Play C-D-E-F-G-F-E-D-C at 60 BPM, one note per click, three times.",
                        "Thumb stayed on its side tip (no collapsing) and the wrist stayed level."));
    }

    private Lesson day3() {
        return lesson(3, "Long notes & left hand", "Hold 2- and 4-beat notes and play the left-hand C position.",
                new String[]{"rhythm-long", "lh-c-pos"},
                Exercise.infoDemo("d3-long", "Notes that last longer",
                        "Half note = 2 beats (\"ta-a\"). Whole note = 4 beats (\"ta-a-a-a\"). Count \"1 2 3 4\" while holding. "
                                + "The app checks when each note STARTS; on a real piano, also keep the key down for the full count.",
                        "C4/1:1 D4/2:1 E4/3:2 C4/1:4", 72),
                Exercise.timed("d3-long-rh", "rhythm-long", "Long-note steps",
                        "Right hand. Wait out the long notes — the next note comes only after the full count.", LONG_RH, 60, 90),
                Exercise.quiz("d3-q1", "rhythm-long", "How many beats does a half note last?",
                        new String[]{"1", "2", "4"}, 1, "Half note = 2 beats; whole note = 4."),
                Exercise.info("d3-lh", "Left-hand C position",
                        "Left pinky (5) on the C BELOW middle C, then one finger per key up to G with the thumb (1). "
                                + "Going up, the left hand counts DOWN: 5-4-3-2-1."),
                Exercise.play("d3-lh-walk", "lh-c-pos", "Left-hand walk", "Up and back down: fingers 5-4-3-2-1-2-3-4-5.", LH_WALK),
                Exercise.timed("d3-lh-timed", "lh-c-pos", "Left hand with the click", "Mix of 1-, 2- and 4-beat notes.", LH_TIMED, 60, 90),
                Exercise.real("d3-real", "lh-c-pos", "Transfer to a real keyboard", "Count aloud — it is the fastest way to steady rhythm.", 60,
                        "Left hand in C position (pinky on the C below middle C).",
                        "Play C-D-E-F-G and back with the metronome at 60 BPM.",
                        "Right hand: C D E(2) F E D(2) C(4), counting \"1 2 3 4\" aloud and holding the long notes.",
                        "Long notes were held for their full count."));
    }

    private Lesson day4() {
        return lesson(4, "Your first melody: Morning Steps", "Learn a 4-bar melody in chunks, then play it in time and from memory.",
                new String[]{"melody-1"},
                Exercise.infoDemo("d4-demo", "Listen: Morning Steps",
                        "An original melody for this app. It climbs in small zig-zags (up two, down one) then walks home. "
                                + "We'll learn it in two chunks, then join them.", MORNING, 80),
                Exercise.play("d4-ms-a", "melody-1", "Chunk 1", "Right-hand C position.", MORNING_A),
                Exercise.play("d4-ms-b", "melody-1", "Chunk 2", "Same hand position.", MORNING_B),
                Exercise.play("d4-ms-full", "melody-1", "Join the chunks", "The whole melody, untimed.", MORNING),
                Exercise.timed("d4-ms-timed", "melody-1", "Morning Steps in time",
                        "Tip: if one spot keeps breaking, practise just those 2–3 notes slowly until they're right, then put them back.",
                        MORNING, 60, 100),
                Exercise.play("d4-ms-recall", "melody-1", "From memory", "No hints after the first note.", MORNING).asRecall(),
                Exercise.real("d4-real", "melody-1", "Transfer to a real keyboard", "", 60,
                        "Play Morning Steps from memory once.",
                        "Play it again with the metronome at 60 BPM.",
                        "Found one weak spot and repeated just that spot 3 times correctly.",
                        "Played the whole melody once more without stopping."));
    }

    private Lesson day5() {
        return lesson(5, "First chord & Echo Walk", "Play C major chords in both hands and let the hands take turns.",
                new String[]{"chord-c", "hands-alt"},
                Exercise.info("d5-chord", "The C major chord",
                        "Press C, E and G together. Right hand uses fingers 1-3-5; left hand uses 5-3-1. "
                                + "Here, put three fingers down at once — the app accepts the chord when all three keys are pressed."),
                Exercise.play("d5-chords", "chord-c", "Chords, right then left", "Right-hand chord, then left-hand chord, twice.", CHORDS),
                Exercise.quiz("d5-q1", "chord-c", "Right-hand fingers for the C chord (C-E-G)?",
                        new String[]{"1-2-3", "1-3-5", "1-4-5"}, 1, "Skip a key each time: 1-3-5."),
                Exercise.infoDemo("d5-echo-demo", "Listen: Echo Walk",
                        "The right hand plays a short call; the left hand answers in the low C position. Taking turns builds "
                                + "hand independence before playing together.", ECHO, 80),
                Exercise.play("d5-echo", "hands-alt", "Echo Walk", "Untimed. Blue = right hand, orange = left hand.", ECHO),
                Exercise.timed("d5-echo-timed", "hands-alt", "Echo Walk in time", "Keep the pulse when the hands swap.", ECHO, 60, 96),
                Exercise.real("d5-real", "hands-alt", "Transfer to a real keyboard", "", 60,
                        "C chord in the right hand (1-3-5), then the left hand (5-3-1), 4 times each.",
                        "All three keys sounded together, not rolled.",
                        "Echo Walk with the metronome at 60 BPM.",
                        "Kept the beat steady when the hands swapped."));
    }

    private Lesson day6() {
        return lesson(6, "Hands together: Little Lantern", "Coordinate both hands: left hand holds, right hand moves.",
                new String[]{"hands-together"},
                Exercise.infoDemo("d6-intro", "Listen: Little Lantern",
                        "An original piece for this app. The left hand only plays a long C or G at the start of each bar; "
                                + "the right hand plays the tune. Where two notes start together, press them at the same time.",
                        LANTERN, 76),
                Exercise.play("d6-lh", "hands-together", "Left hand part alone", "Just the long bass notes (C-G-C-G-C-C).", LANTERN_LH),
                Exercise.play("d6-ht", "hands-together", "Hands together, slowly", "Untimed. Take your time on the two-note starts.", LANTERN),
                Exercise.timed("d6-ht-timed", "hands-together", "Little Lantern in time", "Starts slow on purpose.", LANTERN, 54, 90),
                Exercise.real("d6-real", "hands-together", "Transfer to a real keyboard", "", 54,
                        "Right hand alone, then left hand alone, once each.",
                        "Hands together slowly at 54 BPM; hold each left-hand note for its full 4 beats.",
                        "If it fell apart: went back to hands separately for one round, then tried again.",
                        "Played it through once without stopping (slips are OK)."));
    }

    private Lesson day7() {
        return lesson(7, "Week-one checkpoint", "Mixed review of everything and your three pieces from memory.",
                new String[]{},
                Exercise.info("d7-intro", "Mixed practice",
                        "Today mixes skills instead of practising one at a time (interleaving). Mixed practice usually feels harder "
                                + "and scores can dip — that's expected, and it tends to help you remember better later."),
                Exercise.timed("d4-ms-timed", "melody-1", "Morning Steps — from memory, in time", "", MORNING, 60, 100).asRecall(),
                Exercise.timed("d5-echo-timed", "hands-alt", "Echo Walk — from memory, in time", "", ECHO, 60, 96).asRecall(),
                Exercise.timed("d6-ht-timed", "hands-together", "Little Lantern — in time", "", LANTERN, 54, 90),
                Exercise.real("d7-real", "hands-together", "Real-keyboard recital", "Record yourself on your phone, then listen back.", 60,
                        "Played Morning Steps, Echo Walk and Little Lantern through without stopping.",
                        "Listened back to the recording and noted one thing to improve.",
                        "Posture check: curved fingers, level wrists, loose shoulders."),
                Exercise.info("d7-next", "What's next",
                        "Week one is done. Keep opening the app for short daily REVIEW sessions — the app schedules what to "
                                + "revisit (soon for shaky skills, later for solid ones). Check Progress to compare your first and best scores. "
                                + "A lesson or two with a teacher is a great way to check posture."));
    }

    /** A fresh review exercise that tests the skill by retrieval, reusing timed exercise ids so tempo ladders continue. */
    public Exercise review(String skill, Random rnd) {
        switch (skill) {
            case "geo-c":
                return Exercise.find("rev-geo-c", skill, "Review: every C", "Tap all 3 Cs. No names.", Notes.allOf("C"), false);
            case "geo-names": {
                String[] letters = {"D", "E", "F", "G", "A", "B"};
                String l = letters[rnd.nextInt(letters.length)];
                int[] t = Notes.allOf(l);
                return Exercise.find("rev-geo-names", skill, "Review: every " + l, "Tap every " + l + " (there are " + t.length + ").", t, false);
            }
            case "fingers": {
                Exercise[] q = {
                        Exercise.quiz("rev-fingers", skill, "Which finger is number 4?", new String[]{"Ring", "Middle", "Pinky"}, 0, "4 = ring finger."),
                        Exercise.quiz("rev-fingers", skill, "In the LEFT-hand C position, which finger plays C?", new String[]{"1 (thumb)", "3", "5 (pinky)"}, 2,
                                "Left pinky (5) on C, thumb (1) on G."),
                        Exercise.quiz("rev-fingers", skill, "Finger 2 is the…", new String[]{"Thumb", "Index", "Middle"}, 1, "2 = index.")};
                return q[rnd.nextInt(q.length)];
            }
            case "rh-cde":
                return Exercise.play("rev-rh-cde", skill, "Review: C-D-E-D-C", "From memory, right hand.", CDE).asRecall();
            case "beat":
                return Exercise.tapBeat("rev-beat", skill, "Review: steady beat", "Tap any key on each click after the count-in.", 72, 8);
            case "rh-c-pos":
                return Exercise.timed("d2-five-timed", skill, "Review: five-finger walk", "From memory, with the click.", FIVE_TIMED, 60, 96).asRecall();
            case "rhythm-long":
                return Exercise.timed("d3-long-rh", skill, "Review: long-note steps", "Hold the long notes for their full count.", LONG_RH, 60, 90);
            case "lh-c-pos":
                return Exercise.timed("d3-lh-timed", skill, "Review: left-hand C position", "From memory.", LH_TIMED, 60, 90).asRecall();
            case "melody-1":
                return Exercise.timed("d4-ms-timed", skill, "Review: Morning Steps", "From memory, in time.", MORNING, 60, 100).asRecall();
            case "chord-c":
                return Exercise.play("rev-chord-c", skill, "Review: C chords", "Right-hand then left-hand C chords, no hints.", CHORDS).asRecall();
            case "hands-alt":
                return Exercise.timed("d5-echo-timed", skill, "Review: Echo Walk", "From memory, in time.", ECHO, 60, 96).asRecall();
            case "hands-together":
                return Exercise.timed("d6-ht-timed", skill, "Review: Little Lantern", "In time.", LANTERN, 54, 90);
            default:
                return null;
        }
    }
}
