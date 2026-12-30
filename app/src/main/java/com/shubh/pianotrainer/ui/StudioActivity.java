package com.shubh.pianotrainer.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.activity.result.contract.ActivityResultContracts;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.divider.MaterialDivider;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.shubh.pianotrainer.R;
import com.shubh.pianotrainer.core.Sargam;
import java.io.File;
import java.io.IOException;

/** Song library, Indian-music reference and a private practice recorder. */
public final class StudioActivity extends BaseActivity {
    private static final String PREFS = "studio";
    private MediaRecorder recorder;
    private MediaPlayer playback;
    private File take, pending;
    private TextView status;
    private MaterialButton record, play, delete;
    private LinearLayout library;

    private final androidx.activity.result.ActivityResultLauncher<String> micPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) recordTake();
                else refresh("Microphone permission denied. Song practice still works with touch.");
            });

    static boolean sargamEnabled(Context c) {
        return c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("sargam", false);
    }

    static boolean hindiEnabled(Context c) {
        return c.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("hindi", false);
    }

    @Override
    protected int maxContentWidthDp() {
        return 1200;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        take = new File(getFilesDir(), "practice-take.m4a");
        pending = new File(getCacheDir(), "practice-in-progress.m4a");
        if (pending.exists() && !pending.delete()) android.util.Log.w("PianoStudio", "Could not remove interrupted recording");
        LinearLayout page = scrollScreen("Practice studio");
        boolean wide = isWide();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        row.setBaselineAligned(false);
        page.addView(row);
        LinearLayout left = column(row, wide, 1.45f);
        LinearLayout right = column(row, wide, 1f);
        if (wide) right.setPaddingRelative(Ui.dp(this, 20), 0, 0, 0);

        library = new LinearLayout(this);
        library.setOrientation(LinearLayout.VERTICAL);
        left.addView(library);
        buildLibrary();
        buildReference(right);
        buildRecorder(right);
        refresh(null);
    }

    private LinearLayout column(LinearLayout row, boolean wide, float weight) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        row.addView(column, new LinearLayout.LayoutParams(wide ? 0 : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, wide ? weight : 0));
        return column;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setTextAppearance(R.style.TextAppearance_PT_Overline);
        t.setTextColor(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary, 0));
        t.setText(s);
        t.setAccessibilityHeading(true);
        return t;
    }

    private void buildLibrary() {
        library.removeAllViews();
        boolean hindi = hindiEnabled(this);
        TextView intro = Ui.body(this, "Classic teaching pieces and traditional exercises, easiest first. Each is a simplified "
                + "right-hand arrangement with finger numbers and sargam, and works with touch or the piano mic.");
        intro.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), 0);
        library.addView(intro);
        PracticeSong.Level level = null;
        LinearLayout card = null;
        int n = 0;
        for (PracticeSong song : PracticeSong.values()) {
            n++;
            if (song.level != level) {
                level = song.level;
                TextView heading = label(level.label);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(this, 20);
                lp.setMarginStart(Ui.dp(this, 4));
                library.addView(heading, lp);
                card = Ui.section(this, library, "");
                card.findViewById(R.id.sectionTitle).setVisibility(View.GONE);
                ((ViewGroup.MarginLayoutParams) ((View) card.getParent()).getLayoutParams()).topMargin = Ui.dp(this, 8);
            } else {
                card.addView(new MaterialDivider(this));
            }
            View item = LayoutInflater.from(this).inflate(R.layout.item_song, card, false);
            ((TextView) item.findViewById(R.id.number)).setText(String.valueOf(n));
            ((TextView) item.findViewById(R.id.songTitle)).setText(song.title);
            TextView hi = item.findViewById(R.id.songHindi);
            if (hindi && song.hindi != null) {
                hi.setVisibility(View.VISIBLE);
                hi.setText(song.hindi);
            }
            ((TextView) item.findViewById(R.id.songMeta)).setText(song.focus + "\n" + song.source);
            MaterialButton go = item.findViewById(R.id.songPlay);
            go.setContentDescription("Practise " + song.title);
            go.setOnClickListener(v -> startActivity(new Intent(this, LessonActivity.class)
                    .putExtra(LessonActivity.EXTRA_SONG, song.name())));
            card.addView(item);
        }
    }

    private void buildReference(LinearLayout parent) {
        TextView heading = label("Indian music");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 20);
        lp.setMarginStart(Ui.dp(this, 4));
        parent.addView(heading, lp);
        LinearLayout card = Ui.section(this, parent, "Sargam");
        ((ViewGroup.MarginLayoutParams) ((View) card.getParent()).getLayoutParams()).topMargin = Ui.dp(this, 8);
        card.addView(Ui.body(this, "Sa is movable; this app sets Sa to C."));
        card.addView(sargamGrid());
        TextView alt = Ui.body(this, "Komal: re C♯ · ga E♭ · dha A♭ · ni B♭    Tivra: Mā F♯");
        alt.setTextAppearance(R.style.TextAppearance_PT_BodySmall);
        alt.setTextColor(MaterialColors.getColor(alt, com.google.android.material.R.attr.colorOnSurfaceVariant));
        alt.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        card.addView(alt);
        card.addView(toggle("Sargam on keys", "Label lesson keys Sa Re Ga instead of C D E", "sargam", null));
        card.addView(toggle("Hindi text", "Show हिन्दी titles and explanations", "hindi", this::buildLibrary));
        MaterialButton guide = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        guide.setText("Saptak, taal and thaat");
        guide.setIconResource(R.drawable.ic_school);
        guide.setOnClickListener(v -> showGuide());
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 8);
        card.addView(guide, glp);
    }

    private View sargamGrid() {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        grid.setPadding(0, Ui.dp(this, 12), 0, 0);
        int[] notes = {60, 62, 64, 65, 67, 69, 71};
        String[] names = {"C", "D", "E", "F", "G", "A", "B"};
        int container = MaterialColors.getColor(grid, com.google.android.material.R.attr.colorSurfaceContainerHighest);
        StringBuilder spoken = new StringBuilder("Sargam with Sa on C: ");
        for (int i = 0; i < notes.length; i++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(Ui.dp(this, 12));
            bg.setColor(container);
            cell.setBackground(bg);
            TextView s = new TextView(this);
            s.setGravity(Gravity.CENTER);
            s.setTextAppearance(R.style.TextAppearance_PT_TitleSmall);
            s.setText(Sargam.label(notes[i]));
            TextView w = new TextView(this);
            w.setGravity(Gravity.CENTER);
            w.setTextAppearance(R.style.TextAppearance_PT_LabelSmall);
            w.setTextColor(MaterialColors.getColor(w, com.google.android.material.R.attr.colorOnSurfaceVariant));
            w.setText(names[i]);
            cell.addView(s);
            cell.addView(w);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) lp.setMarginStart(Ui.dp(this, 6));
            grid.addView(cell, lp);
            spoken.append(names[i]).append(" ").append(Sargam.label(notes[i])).append(i < notes.length - 1 ? ", " : "");
        }
        grid.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        grid.setContentDescription(spoken);
        for (int i = 0; i < grid.getChildCount(); i++) grid.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        return grid;
    }

    private View toggle(String title, String hint, String key, Runnable onChange) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));
        MaterialSwitch sw = new MaterialSwitch(this);
        sw.setText(title);
        sw.setTextAppearance(R.style.TextAppearance_PT_TitleSmall);
        sw.setMinHeight(Ui.dp(this, 48));
        sw.setChecked(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(key, false));
        sw.setOnCheckedChangeListener((v, on) -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(key, on).apply();
            Haptics.tick(v);
            if (onChange != null) onChange.run();
        });
        box.addView(sw);
        TextView h = Ui.body(this, hint);
        h.setPadding(0, 0, Ui.dp(this, 64), 0);
        h.setTextAppearance(R.style.TextAppearance_PT_BodySmall);
        h.setTextColor(MaterialColors.getColor(h, com.google.android.material.R.attr.colorOnSurfaceVariant));
        h.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        sw.setContentDescription(title + ". " + hint);
        box.addView(h);
        return box;
    }

    private void buildRecorder(LinearLayout parent) {
        LinearLayout card = Ui.section(this, parent, "Practice take");
        ((ViewGroup.MarginLayoutParams) ((View) card.getParent()).getLayoutParams()).topMargin = Ui.dp(this, 16);
        card.addView(Ui.body(this, "Record up to 2 minutes and listen back. The take stays on this device and is never uploaded or scored."));
        status = new TextView(this);
        status.setTextAppearance(R.style.TextAppearance_PT_TitleSmall);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 8));
        card.addView(status);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(buttons);
        record = button(buttons, "Record", R.drawable.ic_mic, true, this::toggleRecording);
        play = button(buttons, "Play", R.drawable.ic_play_arrow, false, this::togglePlayback);
        delete = button(buttons, "Delete", R.drawable.ic_delete_outline, false, () -> new MaterialAlertDialogBuilder(this)
                .setTitle("Delete this take?").setMessage("This recording can't be recovered.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
                    stopPlayback();
                    refresh(take.delete() ? "Take deleted" : "Couldn't delete the take");
                }).show());
    }

    private MaterialButton button(LinearLayout parent, String label, int icon, boolean primary, Runnable action) {
        MaterialButton b = primary ? new MaterialButton(this)
                : new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(label);
        b.setIconResource(icon);
        b.setMinHeight(Ui.dp(this, 48));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        if (parent.getChildCount() > 0) lp.setMarginStart(Ui.dp(this, 8));
        parent.addView(b, lp);
        return b;
    }

    private void showGuide() {
        boolean hindi = hindiEnabled(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 24);
        col.setPadding(pad, Ui.dp(this, 8), pad, 0);
        String[][] topics = {
                {"Swar · notes", "Sa Re Ga Ma Pa Dha Ni are the seven notes. Re, Ga, Dha and Ni can be komal (flat); Ma can be tivra (sharp).",
                        "सा रे ग म प ध नि सात स्वर हैं। रे, ग, ध, नि कोमल और म तीव्र हो सकता है।"},
                {"Saptak · registers", "A saptak is one set of seven notes. Mandra is the lower, madhya the middle and taar the higher register.",
                        "मंद्र, मध्य और तार सप्तक स्वरों की नीची, बीच की और ऊँची ऊँचाइयाँ हैं।"},
                {"Taal · rhythm cycle", "A repeating cycle of beats (matras). Teentaal has 16 beats in four groups of four; the first beat is sam.",
                        "ताल मात्राओं का आवर्ती चक्र है। तीनताल में १६ मात्राएँ होती हैं; पहली मात्रा सम है।"},
                {"Thaat · parent scale", "A seven-note framework used to group raags. A raag is more than a scale: it has its own movement and emphasis.",
                        "थाट सात स्वरों का ढाँचा है। राग की पहचान उसकी चाल और स्वरों के प्रयोग से होती है।"}};
        for (String[] t : topics) {
            TextView h = new TextView(this);
            h.setTextAppearance(R.style.TextAppearance_PT_TitleSmall);
            h.setText(t[0]);
            h.setAccessibilityHeading(true);
            h.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
            col.addView(h);
            col.addView(Ui.body(this, t[1]));
            if (hindi) {
                TextView hi = Ui.body(this, t[2]);
                hi.setTextColor(MaterialColors.getColor(hi, com.google.android.material.R.attr.colorOnSurfaceVariant));
                hi.setPadding(0, Ui.dp(this, 4), 0, 0);
                col.addView(hi);
            }
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(col);
        new MaterialAlertDialogBuilder(this).setTitle("Indian music basics").setView(scroll)
                .setPositiveButton("Done", null).show();
    }

    private void refresh(String message) {
        boolean saved = take.isFile();
        record.setEnabled(recorder != null || !saved);
        record.setText(recorder == null ? "Record" : "Stop");
        record.setIconResource(recorder == null ? R.drawable.ic_mic : R.drawable.ic_check);
        play.setEnabled(saved && recorder == null);
        play.setText(playback == null ? "Play" : "Stop");
        play.setIconResource(playback == null ? R.drawable.ic_play_arrow : R.drawable.ic_pause);
        delete.setEnabled(saved && recorder == null);
        status.setText(message != null ? message : recorder != null ? "● Recording…"
                : playback != null ? "Playing your take" : saved ? "One take saved · delete it to record again" : "No recording yet");
    }

    private void toggleRecording() {
        if (recorder != null) {
            finishRecording();
        } else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            recordTake();
        } else {
            new MaterialAlertDialogBuilder(this).setTitle("Record a practice take")
                    .setMessage("Allow the microphone to save a recording on this device. Nothing is uploaded.")
                    .setNegativeButton("Cancel", null).setPositiveButton("Allow microphone",
                            (d, w) -> micPermission.launch(Manifest.permission.RECORD_AUDIO)).show();
        }
    }

    @SuppressWarnings("deprecation")
    private void recordTake() {
        if (recorder != null || take.exists() || isFinishing()) return;
        stopPlayback();
        recorder = android.os.Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(pending.getAbsolutePath());
            recorder.setMaxDuration(120_000);
            recorder.setOnInfoListener((r, what, extra) -> {
                if (recorder == r && what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) finishRecording();
            });
            recorder.setOnErrorListener((r, what, extra) -> {
                if (recorder == r) discardRecording("Recording stopped: the microphone became unavailable");
            });
            recorder.prepare();
            recorder.start();
            refresh(null);
        } catch (IOException | RuntimeException e) {
            discardRecording("Couldn't start recording. Check microphone access and storage.");
        }
    }

    private void finishRecording() {
        try {
            recorder.stop();
        } catch (RuntimeException e) {
            discardRecording("No usable take was saved. Record for at least a second.");
            return;
        }
        recorder.release();
        recorder = null;
        if (!pending.renameTo(take)) {
            discardRecording("Couldn't save this take");
            return;
        }
        refresh("Take saved on this device");
    }

    private void discardRecording(String message) {
        if (recorder != null) recorder.release();
        recorder = null;
        if (pending.exists() && !pending.delete()) android.util.Log.w("PianoStudio", "Could not remove temporary recording");
        refresh(message);
    }

    private void togglePlayback() {
        if (playback != null) {
            stopPlayback();
            refresh(null);
            return;
        }
        playback = new MediaPlayer();
        try {
            playback.setDataSource(take.getAbsolutePath());
            playback.setOnCompletionListener(p -> {
                stopPlayback();
                refresh(null);
            });
            playback.setOnErrorListener((p, what, extra) -> {
                stopPlayback();
                refresh("Couldn't play this take");
                return true;
            });
            playback.prepare();
            playback.start();
            refresh(null);
        } catch (IOException | RuntimeException e) {
            stopPlayback();
            refresh("Couldn't play this take");
        }
    }

    private void stopPlayback() {
        if (playback != null) playback.release();
        playback = null;
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPlayback();
        if (recorder != null) finishRecording();
        else refresh(null);
    }
}
