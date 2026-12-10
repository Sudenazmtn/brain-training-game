package braintraining.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.util.HashMap;
import java.util.Map;

/**
 * Basit ses çalar. Ses dosyası kullanmaz: notaları sinüs dalgası olarak kendisi üretir.
 *
 * Bilgisayarda ses aygıtı yoksa (ya da açılamazsa) sessizce devre dışı kalır;
 * oyun sesiz de çalışmaya devam eder.
 *
 * <pre>
 *   TonePlayer player = new TonePlayer();
 *   player.playNote(0);     // Do
 *   player.playError();     // kısa, kalın "yanlış" sesi
 * </pre>
 */
public class TonePlayer {

    /** Kulağa hoş gelen, birbirinden kolay ayırt edilen notalar (Do majör pentatonik). */
    private static final double[] NOTE_FREQUENCIES = {
        261.63, // Do
        293.66, // Re
        329.63, // Mi
        392.00, // Sol
        440.00, // La
        523.25, // ince Do
        587.33, // ince Re
        659.25, // ince Mi
        783.99  // ince Sol
    };

    private static final String[] NOTE_NAMES = {
        "Do", "Re", "Mi", "Sol", "La", "Do²", "Re²", "Mi²", "Sol²"
    };

    private static final float SAMPLE_RATE = 44_100f;
    private static final int NOTE_MS = 320;
    private static final int ERROR_MS = 380;
    private static final double ERROR_FREQUENCY = 140.0;
    private static final double VOLUME = 0.35;

    private final Map<String, Clip> clips = new HashMap<>();
    private boolean available = true;
    private boolean muted;

    public static int noteCount() {
        return NOTE_FREQUENCIES.length;
    }

    public static String noteName(int index) {
        return NOTE_NAMES[index];
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /** Ses aygıtı çalışıyor mu? */
    public boolean isAvailable() {
        return available;
    }

    public void playNote(int index) {
        play(NOTE_FREQUENCIES[index % NOTE_FREQUENCIES.length], NOTE_MS, false);
    }

    public void playError() {
        play(ERROR_FREQUENCY, ERROR_MS, true);
    }

    /** Notaları önceden hazırlar; ilk çalışta gecikme olmaz. */
    public void preload(int noteCount) {
        for (int i = 0; i < noteCount; i++) {
            clipFor(NOTE_FREQUENCIES[i], NOTE_MS, false);
        }
        clipFor(ERROR_FREQUENCY, ERROR_MS, true);
    }

    // ------------------------------------------------------------------ çalma

    private void play(double frequency, int durationMs, boolean harsh) {
        if (muted || !available) {
            return;
        }
        Clip clip = clipFor(frequency, durationMs, harsh);
        if (clip == null) {
            return;
        }
        clip.stop();
        clip.flush();
        clip.setFramePosition(0);
        clip.start();
    }

    private Clip clipFor(double frequency, int durationMs, boolean harsh) {
        if (!available) {
            return null;
        }
        String key = frequency + "/" + durationMs + "/" + harsh;
        Clip clip = clips.get(key);
        if (clip != null) {
            return clip;
        }
        try {
            byte[] samples = synthesize(frequency, durationMs, harsh);
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            clip = AudioSystem.getClip();
            clip.open(format, samples, 0, samples.length);
            clips.put(key, clip);
            return clip;
        } catch (Exception | LinkageError e) {
            // Ses aygıtı yok ya da kullanılamıyor: oyun sessiz devam etsin.
            available = false;
            return null;
        }
    }

    /**
     * Verilen frekansta 16 bit, mono bir ses üretir.
     * Başta kısa bir yükselme, sonda yumuşak bir sönme vardır; böylece "tık" sesi çıkmaz.
     * "harsh" sesler (yanlış cevap) kare dalgaya yakındır, daha sert duyulur.
     */
    private static byte[] synthesize(double frequency, int durationMs, boolean harsh) {
        int sampleCount = (int) (SAMPLE_RATE * durationMs / 1000);
        int attack = (int) (SAMPLE_RATE * 0.01);
        int fadeOut = (int) (SAMPLE_RATE * 0.01);
        byte[] data = new byte[sampleCount * 2];

        for (int i = 0; i < sampleCount; i++) {
            double t = i / SAMPLE_RATE;
            double phase = 2 * Math.PI * frequency * t;

            double wave;
            if (harsh) {
                wave = Math.signum(Math.sin(phase)) * 0.6 + Math.sin(phase * 0.5) * 0.4;
            } else {
                wave = Math.sin(phase) * 0.8 + Math.sin(phase * 2) * 0.2;
            }

            double envelope = i < attack
                    ? (double) i / attack
                    : Math.exp(-3.0 * (i - attack) / (sampleCount - attack));
            int remaining = sampleCount - 1 - i;
            if (remaining < fadeOut) {
                envelope *= (double) remaining / fadeOut;   // en sonda tam sıfıra in
            }

            short value = (short) (wave * envelope * VOLUME * Short.MAX_VALUE);
            data[2 * i] = (byte) (value & 0xFF);
            data[2 * i + 1] = (byte) ((value >> 8) & 0xFF);
        }
        return data;
    }
}
