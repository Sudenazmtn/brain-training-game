package braintraining.games.watersort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Bir bulmacanın en kısa çözümünü bulan çözücü (A* arama).
 *
 * Oyunda üç yerde kullanılır:
 * <ul>
 *   <li>Seviye üretilirken: bulmacanın çözülebildiğini doğrulamak ve en kısa çözümün
 *       hamle sayısını bulmak (yıldızlar ve hamle sınırı buna göre hesaplanır).</li>
 *   <li>İpucu: oyuncunun o anki durumundan en iyi sonraki dökmeyi göstermek.</li>
 *   <li>Çözümü göster: seviyeyi baştan sona otomatik oynatmak.</li>
 * </ul>
 * Tahmin fonksiyonu gerçek kalan hamleden hiçbir zaman fazla olmadığı için A*
 * gerçekten en kısa çözümü bulur.
 */
final class PuzzleSolver {

    /** İncelenecek en fazla durum; aşılırsa bulmaca "çözülemedi" sayılır. */
    private static final int MAX_STATES = 400_000;

    private PuzzleSolver() {
    }

    /** En kısa çözümün hamle sayısı; çözüm yoksa -1. */
    static int solve(Puzzle start, int colorCount) {
        List<Pour> solution = findSolution(start, colorCount);
        return solution == null ? -1 : solution.size();
    }

    /**
     * En kısa çözümün dökmelerini sırayla döndürür; çözüm yoksa {@code null}.
     * Bulmaca zaten çözülmüşse boş liste döner.
     */
    static List<Pour> findSolution(Puzzle start, int colorCount) {
        Map<String, Integer> bestCost = new HashMap<>();
        PriorityQueue<Node> open = new PriorityQueue<>();
        open.add(new Node(start, null, null, 0, estimate(start, colorCount)));
        bestCost.put(start.key(), 0);

        int expanded = 0;
        while (!open.isEmpty() && expanded < MAX_STATES) {
            Node node = open.poll();
            if (node.puzzle.isSolved()) {
                return pathTo(node);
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
                        open.add(new Node(next, node, new Pour(from, to), moves, moves + estimate(next, colorCount)));
                    }
                }
            }
        }
        return null;
    }

    /** Her hamle blok sayısını en fazla 1 azaltabilir; bu yüzden kalan hamle en az bu kadardır. */
    private static int estimate(Puzzle puzzle, int colorCount) {
        return puzzle.segmentCount() - colorCount;
    }

    /** Hedef düğümden başa doğru giderek dökmeleri toplar, sonra sırayı çevirir. */
    private static List<Pour> pathTo(Node node) {
        List<Pour> path = new ArrayList<>();
        for (Node n = node; n.parent != null; n = n.parent) {
            path.add(n.pour);
        }
        Collections.reverse(path);
        return path;
    }

    /** Bir dökme: {@code from} şişesinden {@code to} şişesine. */
    record Pour(int from, int to) {
    }

    private record Node(Puzzle puzzle, Node parent, Pour pour, int moves, int priority)
            implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            return Integer.compare(priority, other.priority);
        }
    }
}
