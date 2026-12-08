package fshesa;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/**
 * Audio me javax.sound.sampled.
 * Të gjithë tingujt gjenerohen me kod (sintezë: valë sinus, katrore, zhurmë),
 * kështu loja nuk ka nevojë për asnjë skedar .wav të jashtëm.
 * Çdo efekt ruhet si Clip; motori i thithjes dhe muzika luhen në loop.
 */
public final class Sound {

    public enum Sfx { COLLECT, HIT, EXPLODE, POWERUP, UNLOAD, LEVEL, ALARM, GAMEOVER, SELECT, FULL }

    private static final float RATE = 22050f;
    private static final AudioFormat FORMAT = new AudioFormat(RATE, 16, 1, true, false);
    private static final int VOICES = 3; // sa kopje të njëjtit tingull mund të luhen njëkohësisht

    private final Map<Sfx, Clip[]> clips = new EnumMap<>(Sfx.class);
    private final Map<Sfx, Integer> next = new EnumMap<>(Sfx.class);
    private final Random rnd = new Random(7);
    private Clip suckLoop;
    private Clip music;
    private volatile boolean ready;
    private volatile boolean muted;
    private boolean sucking;

    /** Ngarkon tingujt në një thread të veçantë, që loja të hapet menjëherë. */
    public void initAsync() {
        Thread t = new Thread(this::init, "SoundLoader");
        t.setDaemon(true);
        t.start();
    }

    private void init() {
        try {
            for (Sfx s : Sfx.values()) {
                byte[] data = toBytes(generate(s));
                Clip[] arr = new Clip[VOICES];
                for (int i = 0; i < VOICES; i++) {
                    arr[i] = open(data);
                }
                clips.put(s, arr);
                next.put(s, 0);
            }
            suckLoop = open(toBytes(suckNoise()));
            music = open(toBytes(music()));
            ready = true;
            if (!muted) {
                music.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } catch (Throwable e) {
            // Nuk ka pajisje audio (p.sh. server pa zë) – loja vazhdon pa zë.
            ready = false;
        }
    }

    private static Clip open(byte[] data) throws Exception {
        Clip c = AudioSystem.getClip();
        c.open(FORMAT, data, 0, data.length);
        return c;
    }

    public void play(Sfx s) {
        if (!ready || muted) {
            return;
        }
        Clip[] arr = clips.get(s);
        int i = next.get(s);
        next.put(s, (i + 1) % VOICES);
        Clip c = arr[i];
        c.stop();
        c.setFramePosition(0);
        c.start();
    }

    /** Zhurma e motorit të thithjes – luhet në loop sa kohë mbahet SPACE. */
    public void setSucking(boolean on) {
        if (!ready || on == sucking) {
            return;
        }
        sucking = on;
        if (on && !muted) {
            suckLoop.setFramePosition(0);
            suckLoop.loop(Clip.LOOP_CONTINUOUSLY);
        } else {
            suckLoop.stop();
        }
    }

    public boolean toggleMute() {
        muted = !muted;
        if (ready) {
            if (muted) {
                music.stop();
                suckLoop.stop();
                sucking = false;
            } else {
                music.loop(Clip.LOOP_CONTINUOUSLY);
            }
        }
        return muted;
    }

    public boolean isMuted() {
        return muted;
    }

    // ------------------------------------------------------------------
    //  Sinteza e tingujve
    // ------------------------------------------------------------------

    private double[] generate(Sfx s) {
        return switch (s) {
            case COLLECT -> concat(sweep(620, 1250, 0.07, 1, 0.22), sweep(950, 1700, 0.08, 1, 0.18));
            case HIT -> mix(noise(0.28, 0.5, 900), sweep(140, 45, 0.3, 0, 0.6));
            case EXPLODE -> mix(noise(0.75, 0.6, 500), sweep(90, 30, 0.7, 0, 0.5));
            case POWERUP -> concat(tone(523, 0.06, 2, 0.25), tone(659, 0.06, 2, 0.25),
                    tone(784, 0.06, 2, 0.25), tone(1046, 0.16, 2, 0.25));
            case UNLOAD -> mix(mix(bell(784, 0.7, 0.22), bell(988, 0.7, 0.18)), bell(1175, 0.7, 0.16));
            case LEVEL -> concat(tone(523, 0.1, 1, 0.16), tone(659, 0.1, 1, 0.16), tone(784, 0.1, 1, 0.16),
                    tone(1046, 0.1, 1, 0.16), tone(1318, 0.1, 1, 0.16), tone(1568, 0.3, 1, 0.16));
            case ALARM -> concat(tone(880, 0.11, 1, 0.13), tone(660, 0.11, 1, 0.13),
                    tone(880, 0.11, 1, 0.13), tone(660, 0.11, 1, 0.13));
            case GAMEOVER -> concat(tone(523, 0.2, 2, 0.25), tone(440, 0.2, 2, 0.25),
                    tone(349, 0.2, 2, 0.25), tone(262, 0.5, 2, 0.25));
            case SELECT -> tone(1000, 0.04, 2, 0.2);
            case FULL -> concat(tone(330, 0.12, 1, 0.14), tone(247, 0.2, 1, 0.14));
        };
    }

    /** wave: 0 = sinus, 1 = katrore, 2 = trekëndësh. */
    private static double osc(double phase, int wave) {
        double p = phase - Math.floor(phase);
        return switch (wave) {
            case 1 -> p < 0.5 ? 1 : -1;
            case 2 -> 4 * Math.abs(p - 0.5) - 1;
            default -> Math.sin(p * Math.PI * 2);
        };
    }

    private static double[] tone(double freq, double dur, int wave, double vol) {
        return sweep(freq, freq, dur, wave, vol);
    }

    private static double[] sweep(double f0, double f1, double dur, int wave, double vol) {
        int n = (int) (dur * RATE);
        double[] out = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double f = f0 + (f1 - f0) * t;
            phase += f / RATE;
            double env = Math.min(1, i / (RATE * 0.005)) * (1 - t) * (1 - t * 0.3);
            out[i] = osc(phase, wave) * vol * env;
        }
        return out;
    }

    private static double[] bell(double freq, double dur, double vol) {
        int n = (int) (dur * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double env = Math.exp(-t * 6) * Math.min(1, i / (RATE * 0.003));
            out[i] = (Math.sin(2 * Math.PI * freq * t) + 0.3 * Math.sin(2 * Math.PI * freq * 2.01 * t)) * vol * env;
        }
        return out;
    }

    private double[] noise(double dur, double vol, double cutoff) {
        int n = (int) (dur * RATE);
        double[] out = new double[n];
        double y = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double c = cutoff * (1 - t * 0.8);
            double a = 1 - Math.exp(-2 * Math.PI * c / RATE); // filtër low-pass me një pol
            y += a * ((rnd.nextDouble() * 2 - 1) - y);
            out[i] = y * vol * 2.2 * (1 - t) * (1 - t);
        }
        return out;
    }

    private double[] suckNoise() {
        int n = (int) (RATE * 1.0);
        double[] out = new double[n];
        double y = 0, y2 = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            y += 0.18 * ((rnd.nextDouble() * 2 - 1) - y);
            y2 += 0.03 * ((rnd.nextDouble() * 2 - 1) - y2);
            double hum = Math.sin(2 * Math.PI * 110 * i / RATE) * 0.05 + Math.sin(2 * Math.PI * 220 * i / RATE) * 0.02;
            double lfo = 0.8 + 0.2 * Math.sin(2 * Math.PI * 4 * t);
            out[i] = (y * 0.28 + y2 * 0.6) * lfo + hum;
        }
        // fade i shkurtër në skaje që loop-i të mos kërcasë
        int f = 400;
        for (int i = 0; i < f; i++) {
            double k = (double) i / f;
            out[i] *= k;
            out[n - 1 - i] *= k;
        }
        return out;
    }

    /** Muzikë ambientale: akorde të buta (Am – F – C – G) dhe arpeggio. */
    private static double[] music() {
        double bar = 4.0; // sekonda për akord
        double[][] chords = {
                {220.00, 261.63, 329.63},  // Am
                {174.61, 220.00, 261.63},  // F
                {130.81, 196.00, 261.63},  // C
                {196.00, 246.94, 293.66},  // G
        };
        int n = (int) (RATE * bar * chords.length);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            int c = (int) (t / bar) % chords.length;
            double local = t - c * bar;
            double env = Math.min(1, local / 1.2) * Math.min(1, (bar - local) / 1.2);
            double v = 0;
            for (double f : chords[c]) {
                v += Math.sin(2 * Math.PI * f * t) * 0.6 + Math.sin(2 * Math.PI * f * 1.003 * t) * 0.4;
            }
            v *= 0.022 * env;
            // arpeggio – një notë çdo 0.5 s
            double step = 0.5;
            int k = (int) (local / step);
            double nt = local - k * step;
            double f = chords[c][k % 3] * 2;
            v += Math.sin(2 * Math.PI * f * t) * Math.exp(-nt * 7) * 0.035;
            // bas
            v += Math.sin(2 * Math.PI * chords[c][0] / 2 * t) * 0.03 * env;
            out[i] = v;
        }
        return out;
    }

    private static double[] concat(double[]... parts) {
        int len = 0;
        for (double[] p : parts) {
            len += p.length;
        }
        double[] out = new double[len];
        int pos = 0;
        for (double[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    private static double[] mix(double[] a, double[] b) {
        double[] out = new double[Math.max(a.length, b.length)];
        for (int i = 0; i < out.length; i++) {
            out[i] = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
        }
        return out;
    }

    private static byte[] toBytes(double[] samples) {
        byte[] out = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            int v = (int) (Math.max(-1, Math.min(1, samples[i])) * 32767);
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }
}
