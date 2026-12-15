package braintraining.games.watersort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Şişelerin ve içlerindeki renkli sıvı katmanlarının modeli. Çizimle ilgilenmez.
 *
 * Her şişe alttan üste doğru renk numaralarından oluşan bir yığındır
 * ({@code bottles[i][0]} en alttaki katman). Bir dökme işlemi, kaynak şişenin
 * en üstündeki aynı renkli katmanları, hedefte yer olduğu kadar taşır.
 */
final class Puzzle {

    private final int capacity;
    private final int[][] bottles;
    private final int[] sizes;

    private Puzzle(int bottleCount, int capacity) {
        this.capacity = capacity;
        this.bottles = new int[bottleCount][capacity];
        this.sizes = new int[bottleCount];
    }

    /**
     * Rastgele karıştırılmış yeni bir bulmaca dağıtır. Her renkten {@code capacity}
     * katman vardır; ilk {@code colorCount} şişe dolu, kalan {@code emptyCount} şişe boştur.
     * Başlangıçta zaten tamamlanmış (tek renkli dolu) bir şişe olmaz.
     */
    static Puzzle deal(int colorCount, int emptyCount, int capacity, Random random) {
        List<Integer> layers = new ArrayList<>();
        for (int color = 0; color < colorCount; color++) {
            for (int k = 0; k < capacity; k++) {
                layers.add(color);
            }
        }
        while (true) {
            Collections.shuffle(layers, random);
            Puzzle puzzle = new Puzzle(colorCount + emptyCount, capacity);
            for (int i = 0; i < colorCount; i++) {
                for (int k = 0; k < capacity; k++) {
                    puzzle.bottles[i][k] = layers.get(i * capacity + k);
                }
                puzzle.sizes[i] = capacity;
            }
            if (!puzzle.hasCompleteBottle()) {
                return puzzle;
            }
        }
    }

    Puzzle copy() {
        Puzzle copy = new Puzzle(bottles.length, capacity);
        for (int i = 0; i < bottles.length; i++) {
            copy.bottles[i] = bottles[i].clone();
        }
        System.arraycopy(sizes, 0, copy.sizes, 0, sizes.length);
        return copy;
    }

    // ------------------------------------------------------------------ sorgular

    int getBottleCount() { return bottles.length; }
    int getCapacity() { return capacity; }
    int getSize(int bottle) { return sizes[bottle]; }
    boolean isEmpty(int bottle) { return sizes[bottle] == 0; }

    /** Şişedeki {@code index}. katmanın rengi (0 en alttaki). */
    int getColor(int bottle, int index) {
        return bottles[bottle][index];
    }

    int topColor(int bottle) {
        return bottles[bottle][sizes[bottle] - 1];
    }

    /** Şişenin üstünde art arda kaç tane aynı renkli katman olduğu. */
    int topRunLength(int bottle) {
        int size = sizes[bottle];
        if (size == 0) {
            return 0;
        }
        int color = bottles[bottle][size - 1];
        int run = 1;
        while (run < size && bottles[bottle][size - 1 - run] == color) {
            run++;
        }
        return run;
    }

    /** Şişe dolu ve tek renkten mi oluşuyor. */
    boolean isComplete(int bottle) {
        return sizes[bottle] == capacity && topRunLength(bottle) == capacity;
    }

    /** Bütün şişeler ya boş ya da tek renkle dolu mu (oyun kazanıldı mı). */
    boolean isSolved() {
        for (int i = 0; i < bottles.length; i++) {
            if (!isEmpty(i) && !isComplete(i)) {
                return false;
            }
        }
        return true;
    }

    boolean canPour(int from, int to) {
        if (from == to || isEmpty(from) || sizes[to] == capacity) {
            return false;
        }
        return isEmpty(to) || topColor(to) == topColor(from);
    }

    /** Durumu ilerletecek (anlamlı) en az bir hamle var mı. */
    boolean hasUsefulMove() {
        for (int from = 0; from < bottles.length; from++) {
            for (int to = 0; to < bottles.length; to++) {
                if (isUsefulPour(from, to)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Kurallara uygun ve işe yarayan bir dökme mi. Tamamlanmış şişeyi boşaltmak ya da
     * tek renkli bir şişeyi boş şişeye aktarmak kurallara uygundur ama hiçbir şeyi değiştirmez.
     */
    boolean isUsefulPour(int from, int to) {
        if (!canPour(from, to) || isComplete(from)) {
            return false;
        }
        return !(isEmpty(to) && topRunLength(from) == sizes[from]);
    }

    // ------------------------------------------------------------------ değişiklikler

    /** Dökme işlemini yapar ve kaç katman taşındığını döndürür. */
    int pour(int from, int to) {
        if (!canPour(from, to)) {
            return 0;
        }
        int amount = Math.min(topRunLength(from), capacity - sizes[to]);
        moveLayers(from, to, amount);
        return amount;
    }

    /** Bir dökme işlemini geri alır: aynı sayıda katmanı hedeften kaynağa geri taşır. */
    void undoPour(int from, int to, int amount) {
        moveLayers(to, from, amount);
    }

    private void moveLayers(int from, int to, int amount) {
        for (int k = 0; k < amount; k++) {
            bottles[to][sizes[to]++] = bottles[from][--sizes[from]];
        }
    }

    private boolean hasCompleteBottle() {
        for (int i = 0; i < bottles.length; i++) {
            if (isComplete(i)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Çözücünün aynı durumu iki kez incelememesi için durumun anahtarı. Şişelerin
     * sırası önemsiz olduğundan şişeler sıralanarak yazılır.
     */
    String key() {
        String[] parts = new String[bottles.length];
        for (int i = 0; i < bottles.length; i++) {
            char[] chars = new char[sizes[i]];
            for (int k = 0; k < sizes[i]; k++) {
                chars[k] = (char) ('a' + bottles[i][k]);
            }
            parts[i] = new String(chars);
        }
        Arrays.sort(parts);
        return String.join("|", parts);
    }

    /** Tek renkli bloklarının toplam sayısı; çözülmüş durumda renk sayısına eşittir. */
    int segmentCount() {
        int segments = 0;
        for (int i = 0; i < bottles.length; i++) {
            for (int k = 0; k < sizes[i]; k++) {
                if (k == 0 || bottles[i][k] != bottles[i][k - 1]) {
                    segments++;
                }
            }
        }
        return segments;
    }
}
