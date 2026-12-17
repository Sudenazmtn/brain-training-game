package braintraining.games.rotation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Birbirine kenarından yapışık karelerden oluşan bir şekil (polyomino), Tetris
 * parçaları gibi. Hücreler (x, y) tam sayı koordinatlarıyla tutulur.
 *
 * Oyunda yalnızca "aynadaki görüntüsü kendisinden farklı" şekiller kullanılır.
 * Simetrik bir şekil (ör. kare ya da T) aynada da aynı göründüğü için "Aynı mı,
 * ayna mı?" sorusunun cevabı olmazdı.
 */
final class Shape {

    private final int[][] cells;   // cells[i] = {x, y}

    private Shape(int[][] cells) {
        this.cells = cells;
    }

    /**
     * Rastgele, aynada farklı görünen (kiral) bir şekil üretir.
     * Tek bir kareden başlar, her adımda mevcut karelerden birinin boş bir komşusunu ekler.
     */
    static Shape random(int size, Random random) {
        while (true) {
            List<int[]> grown = new ArrayList<>();
            grown.add(new int[] {0, 0});
            while (grown.size() < size) {
                int[] base = grown.get(random.nextInt(grown.size()));
                int[] step = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
                int[] next = {base[0] + step[0], base[1] + step[1]};
                if (!contains(grown, next)) {
                    grown.add(next);
                }
            }
            Shape shape = new Shape(grown.toArray(new int[0][])).normalized();
            if (shape.isChiral() && !shape.isStraightLine()) {
                return shape;
            }
        }
    }

    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    int size() {
        return cells.length;
    }

    int[] cell(int i) {
        return cells[i];
    }

    /** Aynadaki görüntüsü: soldan sağa çevrilmiş hali. */
    Shape mirrored() {
        int[][] flipped = new int[cells.length][];
        for (int i = 0; i < cells.length; i++) {
            flipped[i] = new int[] {-cells[i][0], cells[i][1]};
        }
        return new Shape(flipped).normalized();
    }

    /** 90° döndürülmüş hali (yalnızca karşılaştırma için kullanılır). */
    private Shape rotated90() {
        int[][] turned = new int[cells.length][];
        for (int i = 0; i < cells.length; i++) {
            turned[i] = new int[] {-cells[i][1], cells[i][0]};
        }
        return new Shape(turned).normalized();
    }

    /**
     * Aynadaki görüntüsü, şeklin hiçbir döndürülmüş haline eşit değilse şekil kiraldir
     * (sağ el ve sol eldiven gibi). Oyun yalnızca böyle şekillerle çalışır.
     */
    boolean isChiral() {
        String mirror = mirrored().key();
        Shape turned = this;
        for (int i = 0; i < 4; i++) {
            if (turned.key().equals(mirror)) {
                return false;
            }
            turned = turned.rotated90();
        }
        return true;
    }

    private boolean isStraightLine() {
        boolean sameX = true;
        boolean sameY = true;
        for (int[] c : cells) {
            sameX &= c[0] == cells[0][0];
            sameY &= c[1] == cells[0][1];
        }
        return sameX || sameY;
    }

    /** Şeklin ağırlık merkezi; şekil bu noktanın etrafında döndürülür. */
    double centerX() {
        double sum = 0;
        for (int[] c : cells) {
            sum += c[0] + 0.5;
        }
        return sum / cells.length;
    }

    double centerY() {
        double sum = 0;
        for (int[] c : cells) {
            sum += c[1] + 0.5;
        }
        return sum / cells.length;
    }

    /** Merkezden en uzak köşenin uzaklığı (hücre biriminde); şekil her açıda bu çembere sığar. */
    double radius() {
        double cx = centerX();
        double cy = centerY();
        double max = 0;
        for (int[] c : cells) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    max = Math.max(max, Math.hypot(c[0] + dx - cx, c[1] + dy - cy));
                }
            }
        }
        return max;
    }

    /** En küçük x ve y sıfır olacak şekilde kaydırılmış, hücreleri sıralanmış hali. */
    private Shape normalized() {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        for (int[] c : cells) {
            minX = Math.min(minX, c[0]);
            minY = Math.min(minY, c[1]);
        }
        int[][] shifted = new int[cells.length][];
        for (int i = 0; i < cells.length; i++) {
            shifted[i] = new int[] {cells[i][0] - minX, cells[i][1] - minY};
        }
        Arrays.sort(shifted, (a, b) -> a[1] != b[1] ? Integer.compare(a[1], b[1]) : Integer.compare(a[0], b[0]));
        return new Shape(shifted);
    }

    /** Şeklin metin hali; iki şekil aynı yerde aynı hücrelere sahipse anahtarları eşittir. */
    private String key() {
        StringBuilder text = new StringBuilder();
        for (int[] c : cells) {
            text.append(c[0]).append(',').append(c[1]).append(';');
        }
        return text.toString();
    }

    private static boolean contains(List<int[]> list, int[] cell) {
        for (int[] c : list) {
            if (c[0] == cell[0] && c[1] == cell[1]) {
                return true;
            }
        }
        return false;
    }
}
