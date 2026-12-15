package braintraining.games.watersort;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Bir bulmacanın çözülebilir olup olmadığını bulan ve kaç hamlede çözülebileceğini
 * hesaplayan çözücü (A* arama).
 *
 * Bulunan hamle sayısı oyunda "en kısa çözüm" olarak kullanılır; yıldızlar ve hamle
 * sınırı buna göre hesaplanır. Tahmin fonksiyonu gerçek kalan hamleden hiçbir zaman
 * fazla olmadığı için A* gerçekten en kısa çözümü bulur.
 */
final class PuzzleSolver {

    /** İncelenecek en fazla durum; aşılırsa bulmaca "çözülemedi" sayılır. */
    private static final int MAX_STATES = 400_000;

    private PuzzleSolver() {
    }

    /** En az kaç hamlede çözülebildiği; çözüm bulunamazsa -1. */
    static int solve(Puzzle start, int colorCount) {
        Map<String, Integer> bestCost = new HashMap<>();
        PriorityQueue<Node> open = new PriorityQueue<>();
        open.add(new Node(start, 0, estimate(start, colorCount)));
        bestCost.put(start.key(), 0);

        int expanded = 0;
        while (!open.isEmpty() && expanded < MAX_STATES) {
            Node node = open.poll();
            if (node.puzzle.isSolved()) {
                return node.moves;
            }
            if (bestCost.getOrDefault(node.puzzle.key(), Integer.MAX_VALUE) < node.moves) {
                continue;   // bu duruma daha kısa bir yoldan zaten ulaşılmış
            }
            expanded++;

            int bottleCount = node.puzzle.getBottleCount();
            for (int from = 0; from < bottleCount; from++) {
                for (int to = 0; to < bottleCount; to++) {
                    if (!node.puzzle.isUsefulPour(from, to)) {
                        continue;
                    }
                    Puzzle next = node.puzzle.copy();
                    next.pour(from, to);
                    int moves = node.moves + 1;
                    String key = next.key();
                    if (moves < bestCost.getOrDefault(key, Integer.MAX_VALUE)) {
                        bestCost.put(key, moves);
                        open.add(new Node(next, moves, moves + estimate(next, colorCount)));
                    }
                }
            }
        }
        return -1;
    }

    /** Her hamle blok sayısını en fazla 1 azaltabilir; bu yüzden kalan hamle en az bu kadardır. */
    private static int estimate(Puzzle puzzle, int colorCount) {
        return puzzle.segmentCount() - colorCount;
    }

    private record Node(Puzzle puzzle, int moves, int priority) implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            return Integer.compare(priority, other.priority);
        }
    }
}
