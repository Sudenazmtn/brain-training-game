package braintraining.games.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Kare ızgara şeklinde bir labirent. Ekranla ilgilenmez.
 *
 * Her hücrenin dört yönü vardır: 0 = yukarı, 1 = sağ, 2 = aşağı, 3 = sol.
 * {@code open[x][y]} bir bit maskesidir: o yöndeki bit 1 ise oradan geçilebilir.
 *
 * Labirent "derinlik öncelikli arama" (geri izlemeli DFS) ile üretilir: her hücreye
 * tam bir yoldan ulaşılır, döngü yoktur. Bu yüzden iki hücre arasındaki yol tektir.
 */
final class Maze {

    static final int UP = 0;
    static final int RIGHT = 1;
    static final int DOWN = 2;
    static final int LEFT = 3;

    static final int[] DX = {0, 1, 0, -1};
    static final int[] DY = {-1, 0, 1, 0};

    private final int size;
    private final int[][] open;

    private Maze(int size) {
        this.size = size;
        this.open = new int[size][size];
    }

    /**
     * Geri izlemeli DFS ile labirent üretir:
     * <ol>
     *   <li>Başlangıç hücresini yığına koy.</li>
     *   <li>Yığının üstündeki hücrenin ziyaret edilmemiş komşularından birini rastgele seç,
     *       aradaki duvarı yık ve komşuyu yığına koy.</li>
     *   <li>Ziyaret edilmemiş komşu yoksa yığından çıkar (geri dön).</li>
     *   <li>Yığın boşalınca bütün hücreler ziyaret edilmiştir.</li>
     * </ol>
     */
    static Maze generate(int size, Random random) {
        Maze maze = new Maze(size);
        boolean[][] visited = new boolean[size][size];
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[] {0, 0});
        visited[0][0] = true;

        List<Integer> directions = new ArrayList<>(List.of(UP, RIGHT, DOWN, LEFT));
        while (!stack.isEmpty()) {
            int[] cell = stack.peek();
            Collections.shuffle(directions, random);
            boolean moved = false;
            for (int dir : directions) {
                int nx = cell[0] + DX[dir];
                int ny = cell[1] + DY[dir];
                if (maze.inside(nx, ny) && !visited[nx][ny]) {
                    maze.open[cell[0]][cell[1]] |= 1 << dir;
                    maze.open[nx][ny] |= 1 << opposite(dir);
                    visited[nx][ny] = true;
                    stack.push(new int[] {nx, ny});
                    moved = true;
                    break;
                }
            }
            if (!moved) {
                stack.pop();
            }
        }
        return maze;
    }

    int size() {
        return size;
    }

    boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < size && y < size;
    }

    /** (x, y) hücresinden {@code dir} yönüne geçilebilir mi? */
    boolean canMove(int x, int y, int dir) {
        return (open[x][y] & (1 << dir)) != 0;
    }

    static int opposite(int dir) {
        return (dir + 2) % 4;
    }

    /**
     * İki hücre arasındaki yolu genişlik öncelikli arama (BFS) ile bulur.
     * Dönen listede başlangıç ve hedef dahil bütün hücreler sırayla vardır.
     */
    List<int[]> path(int fromX, int fromY, int toX, int toY) {
        int[][] cameFrom = new int[size][size];
        for (int[] row : cameFrom) {
            Arrays.fill(row, -1);
        }
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {fromX, fromY});
        cameFrom[fromX][fromY] = UP;   // başlangıç işareti (değeri kullanılmaz)

        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            if (cell[0] == toX && cell[1] == toY) {
                break;
            }
            for (int dir = 0; dir < 4; dir++) {
                int nx = cell[0] + DX[dir];
                int ny = cell[1] + DY[dir];
                if (canMove(cell[0], cell[1], dir) && cameFrom[nx][ny] < 0) {
                    cameFrom[nx][ny] = dir;   // bu hücreye hangi yönde gelindi
                    queue.add(new int[] {nx, ny});
                }
            }
        }

        List<int[]> path = new ArrayList<>();
        int x = toX;
        int y = toY;
        while (x != fromX || y != fromY) {
            path.add(new int[] {x, y});
            int dir = cameFrom[x][y];
            x -= DX[dir];
            y -= DY[dir];
        }
        path.add(new int[] {fromX, fromY});
        Collections.reverse(path);
        return path;
    }
}
