package com.shubh.pianotrainer.ui;

import android.annotation.SuppressLint;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.SystemClock;
import com.shubh.pianotrainer.core.Notes;
import com.shubh.pianotrainer.core.PitchDetector;

final class MicInput {
    interface Listener {
        void frame(String status, int onset, long timestamp);
        void failed();
    }

    private static final int HOP = PitchDetector.WINDOW / 2;
    private volatile boolean active = true;

    MicInput(Listener listener) {
        new Thread(() -> capture(listener), "piano-mic").start();
    }

    void stop() { active = false; }

    @SuppressLint("MissingPermission")
    private void capture(Listener listener) {
        AudioRecord audio = null;
        try {
            int minimum = AudioRecord.getMinBufferSize(PitchDetector.RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            if (!active) return;
            if (minimum <= 0) throw new IllegalStateException("Recording format unsupported");
            audio = new AudioRecord(MediaRecorder.AudioSource.MIC, PitchDetector.RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(minimum, PitchDetector.WINDOW * 4));
            if (!active) return;
            audio.startRecording();
            if (audio.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
                throw new IllegalStateException("Microphone did not start");
            }
            PitchDetector pitch = new PitchDetector();
            short[] frame = new short[PitchDetector.WINDOW];
            int last = -1, candidate = -1, count = 0, quiet = 0, calibration = 16;
            long first = 0, lastOnset = 0;
            boolean newAttack = false;
            double floor = 0, previousLevel = 0;
            while (active) {
                System.arraycopy(frame, HOP, frame, 0, HOP);
                int n = audio.read(frame, HOP, HOP, AudioRecord.READ_BLOCKING);
                if (n != HOP) throw new IllegalStateException("Microphone read interrupted");
                long now = SystemClock.uptimeMillis();
                double level = PitchDetector.rms(frame);
                if (calibration > 0) {
                    floor += level / 16;
                    if (--calibration == 0) listener.frame(floor > 0.025
                            ? "Room is loud · move closer to the piano and recalibrate"
                            : "Ready · play one note, e.g. A4 for a tuning check", -1, now);
                    continue;
                }
                boolean audible = level > Math.max(0.004, floor * 2.8);
                double hz = audible ? pitch.frequency(frame) : 0;
                double note = hz > 0 ? PitchDetector.midi(hz) : -1;
                int midi = (int) Math.round(note);
                if (midi < Notes.WIDE_LOW || midi > Notes.WIDE_HIGH || Math.abs(note - midi) > 0.4) {
                    candidate = -1;
                    if (++quiet == 3) {
                        last = -1;
                        listener.frame(audible ? "No clear note · play one key and reduce room noise"
                                : "Listening · play one note", -1, now);
                    }
                    previousLevel = level;
                    continue;
                }
                quiet = 0;
                boolean attack = midi == last && now - lastOnset > 150 && level > previousLevel * 1.8;
                if (candidate != midi || attack) {
                    candidate = midi;
                    first = now - 32;
                    count = 1;
                    newAttack = attack;
                } else if (count < 2 && ++count == 2 && (last != midi || newAttack)) {
                    last = midi;
                    lastOnset = now;
                    long cents = Math.round((note - midi) * 100);
                    listener.frame(Notes.name(midi) + " · " + (cents > 0 ? "+" : "") + cents + " cents", midi, first);
                }
                previousLevel = level;
            }
        } catch (IllegalStateException | IllegalArgumentException | SecurityException e) {
            if (active) listener.failed();
        } finally {
            if (audio != null) audio.release();
        }
    }
}
