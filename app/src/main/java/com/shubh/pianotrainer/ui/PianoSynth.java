package com.shubh.pianotrainer.ui;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import com.shubh.pianotrainer.core.Notes;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/** Offline piano-like tones and metronome clicks, synthesised once into WAV files and played via SoundPool. */
public final class PianoSynth {
    private static final int RATE = 44100;
    private static final String VERSION = "v1";
    private static PianoSynth instance;

    private final SoundPool pool;
    private final Map<Integer, Integer> noteIds = new HashMap<>();
    private int clickId;
    private int accentId;
    private final AtomicInteger pending = new AtomicInteger();
    private volatile boolean ready;

    public static synchronized PianoSynth get(Context c) {
        if (instance == null) instance = new PianoSynth(c.getApplicationContext());
        return instance;
    }

    private PianoSynth(Context c) {
        pool = new SoundPool.Builder()
                .setMaxStreams(12)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build())
                .build();
        pool.setOnLoadCompleteListener((p, id, status) -> {
            if (pending.decrementAndGet() == 0) ready = true;
        });
        File dir = new File(c.getCacheDir(), "tones-" + VERSION);
        new Thread(() -> load(dir), "synth").start();
    }

    public boolean isReady() {
        return ready;
    }

    private void load(File dir) {
        if (!dir.exists() && !dir.mkdirs()) return;
        try {
            pending.set(Notes.WIDE_HIGH - Notes.WIDE_LOW + 3);
            for (int m = Notes.WIDE_LOW; m <= Notes.WIDE_HIGH; m++) {
                File f = new File(dir, "n" + m + ".wav");
                if (!f.exists()) writeWav(f, tone(m));
                noteIds.put(m, pool.load(f.getAbsolutePath(), 1));
            }
            File click = new File(dir, "click.wav");
            if (!click.exists()) writeWav(click, click(1800, 0.45f));
            clickId = pool.load(click.getAbsolutePath(), 1);
            File accent = new File(dir, "accent.wav");
            if (!accent.exists()) writeWav(accent, click(2600, 0.7f));
            accentId = pool.load(accent.getAbsolutePath(), 1);
        } catch (IOException ignored) {
            // Sound is helpful but not essential; the app still works silently.
        }
    }

    public void play(int midi) {
        Integer id = noteIds.get(midi);
        if (id != null) pool.play(id, 1f, 1f, 1, 0, 1f);
    }

    public void click(boolean accent) {
        int id = accent ? accentId : clickId;
        if (id != 0) pool.play(id, 1f, 1f, 2, 0, 1f);
    }

    private static short[] tone(int midi) {
        double f = 440.0 * Math.pow(2, (midi - 69) / 12.0);
        int n = (int) (RATE * 1.6);
        double[] amps = {1.0, 0.55, 0.28, 0.14, 0.08, 0.04};
        double[] buf = new double[n];
        double peak = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double v = 0;
            for (int h = 0; h < amps.length; h++) {
                v += amps[h] * Math.sin(2 * Math.PI * f * (h + 1) * t) * Math.exp(-t * (2.2 + h * 1.3));
            }
            double attack = Math.min(1.0, t / 0.004);
            double release = i > n - 2000 ? (n - i) / 2000.0 : 1.0;
            buf[i] = v * attack * release;
            peak = Math.max(peak, Math.abs(buf[i]));
        }
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = (short) (buf[i] / peak * 0.5 * Short.MAX_VALUE);
        return out;
    }

    private static short[] click(double freq, float gain) {
        int n = RATE / 25;
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            out[i] = (short) (Math.sin(2 * Math.PI * freq * t) * Math.exp(-t * 90) * gain * Short.MAX_VALUE);
        }
        return out;
    }

    private static void writeWav(File f, short[] pcm) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + pcm.length * 2).put("WAVE".getBytes());
        b.put("fmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2)
                .putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes()).putInt(pcm.length * 2);
        for (short s : pcm) b.putShort(s);
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(b.array());
        }
        if (!tmp.renameTo(f)) throw new IOException("rename failed");
    }
}
