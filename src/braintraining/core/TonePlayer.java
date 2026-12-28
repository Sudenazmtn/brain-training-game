package braintraining.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Basit ses çalar. Ses dosyası kullanmaz: notaları sinüs dalgası olarak kendisi üretir.
 *
 * Bilgisayarda ses aygıtı yoksa (ya da açılamazsa) sessizce devre dışı kalır;
 * oyun sesiz de çalışmaya devam eder.
 *
 * <pre>
 *   TonePlayer player = new TonePlayer();
 *   player.playNote(0);     // Do
 *   player.playCorrect();   // kısa, yükselen "doğru" sesi
 *   player.playError();     // kısa, kalın "yanlış" sesi
 *   player.playPour();      // sıvı dökülürken "glu glu" sesi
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
    private static final double[] CORRECT_FREQUENCIES = {659.25, 783.99};   // ince Mi, ince Sol
    private static final int CORRECT_FIRST_MS = 70;
    private static final int CORRECT_SECOND_MS = 150;
    private static final double VOLUME = 0.35;
    private static final int POUR_BUBBLES = 3;
    private static final int BUBBLE_MS = 70;
    private static final int BUBBLE_GAP_MS = 75;

    /** Hazırlanan sesler bütün oyunlarda ortaktır; böylece ses aygıtında gereksiz yer açılmaz. */
    private static final Map<String, Clip> clips = new HashMap<>();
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

    /** Doğru cevap sesi: art arda iki kısa, ince nota. */
    public void playCorrect() {
        playClip("correct", TonePlayer::synthesizeCorrect);
    }

    /** Bölümün son doğru hamlesi: en ince nota. */
    public void playComplete() {
        playNote(noteCount() - 1);
    }

    public void playError() {
        play(ERROR_FREQUENCY, ERROR_MS, true);
    }

    /** Sıvı dökme sesi: art arda yükselen birkaç kısa "baloncuk". */
    public void playPour() {
        playClip("pour", TonePlayer::synthesizePour);
    }

    /** Yalnızca doğru, yanlış ve bitiş seslerini önceden hazırlar. */
    public void preloadAnswerSounds() {
        double last = NOTE_FREQUENCIES[noteCount() - 1];
        clipFor("correct", TonePlayer::synthesizeCorrect);
        clipFor(toneKey(ERROR_FREQUENCY, ERROR_MS, true), () -> synthesize(ERROR_FREQUENCY, ERROR_MS, true));
        clipFor(toneKey(last, NOTE_MS, false), () -> synthesize(last, NOTE_MS, false));
    }

    /** Notaları önceden hazırlar; ilk çalışta gecikme olmaz. */
    public void preload(int noteCount) {
        for (int i = 0; i < noteCount; i++) {
            double frequency = NOTE_FREQUENCIES[i];
            clipFor(toneKey(frequency, NOTE_MS, false), () -> synthesize(frequency, NOTE_MS, false));
        }
        clipFor(toneKey(ERROR_FREQUENCY, ERROR_MS, true), () -> synthesize(ERROR_FREQUENCY, ERROR_MS, true));
        clipFor("pour", TonePlayer::synthesizePour);
    }

    // ------------------------------------------------------------------ çalma

    private void play(double frequency, int durationMs, boolean harsh) {
        playClip(toneKey(frequency, durationMs, harsh), () -> synthesize(frequency, durationMs, harsh));
    }

    private void playClip(String key, Supplier<byte[]> samples) {
        if (muted || !available) {
            return;
        }
        Clip clip = clipFor(key, samples);
        if (clip == null) {
            return;
        }
        clip.stop();
        clip.flush();
        clip.setFramePosition(0);
        clip.start();
    }

    private static String toneKey(double frequency, int durationMs, boolean harsh) {
        return frequency + "/" + durationMs + "/" + harsh;
    }

    /** Sesi bir kez üretip saklar; sonraki çalışlarda hazır olanı kullanır. */
    private Clip clipFor(String key, Supplier<byte[]> sampleSource) {
        if (!available) {
            return null;
        }
        Clip clip = clips.get(key);
        if (clip != null) {
            return clip;
        }
        try {
            byte[] samples = sampleSource.get();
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

            writeSample(data, i, wave * envelope * VOLUME);
        }
        return data;
    }

    /** "Doğru" sesi: ikincisi biraz daha ince ve uzun iki nota, arada boşluk olmadan. */
    private static byte[] synthesizeCorrect() {
        byte[] first = synthesize(CORRECT_FREQUENCIES[0], CORRECT_FIRST_MS, false);
        byte[] second = synthesize(CORRECT_FREQUENCIES[1], CORRECT_SECOND_MS, false);
        byte[] data = new byte[first.length + second.length];
        System.arraycopy(first, 0, data, 0, first.length);
        System.arraycopy(second, 0, data, first.length, second.length);
        return data;
    }

    /**
     * "Glu glu" sesi: her baloncuk kısa bir sinüs, frekansı hızla yükselir.
     * Baloncuklar art arda gelir ve her biri bir öncekinden biraz incedir.
     */
    private static byte[] synthesizePour() {
        int totalMs = (POUR_BUBBLES - 1) * BUBBLE_GAP_MS + BUBBLE_MS;
        int sampleCount = (int) (SAMPLE_RATE * totalMs / 1000);
        int bubbleSamples = (int) (SAMPLE_RATE * BUBBLE_MS / 1000);
        double[] mix = new double[sampleCount];

        for (int b = 0; b < POUR_BUBBLES; b++) {
            int offset = (int) (SAMPLE_RATE * b * BUBBLE_GAP_MS / 1000);
            double startFrequency = 260 + 50 * b;
            double phase = 0;
            for (int i = 0; i < bubbleSamples && offset + i < sampleCount; i++) {
                double progress = (double) i / bubbleSamples;
                double frequency = startFrequency * Math.pow(2.2, progress);   // yükselen ton
                phase += 2 * Math.PI * frequency / SAMPLE_RATE;
                double envelope = Math.sin(Math.PI * progress);                  // yumuşak başla, yumuşak bit
                mix[offset + i] += Math.sin(phase) * envelope;
            }
        }

        byte[] data = new byte[sampleCount * 2];
        for (int i = 0; i < sampleCount; i++) {
            writeSample(data, i, Math.max(-1, Math.min(1, mix[i])) * VOLUME);
        }
        return data;
    }

    /** -1..1 arasındaki değeri 16 bit örnek olarak yazar. */
    private static void writeSample(byte[] data, int index, double value) {
        short sample = (short) (value * Short.MAX_VALUE);
        data[2 * index] = (byte) (sample & 0xFF);
        data[2 * index + 1] = (byte) ((sample >> 8) & 0xFF);
    }
}
