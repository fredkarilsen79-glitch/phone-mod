package de.handymod;

import java.util.*;

public final class Games {
    private Games() {}

    public static class Snake {
        public static final int W = 14, H = 18;
        public final Deque<int[]> body = new ArrayDeque<>();
        public int[] food;
        public int dx = 1, dy = 0, score = 0;
        private int ldx = 1, ldy = 0;
        public boolean over;
        private final Random rnd = new Random();

        public Snake() { body.add(new int[]{4, 9}); body.add(new int[]{3, 9}); placeFood(); }

        public void turn(int x, int y) {
            if (x != -ldx || y != -ldy) { dx = x; dy = y; }
        }

        public void step() {
            if (over) return;
            ldx = dx; ldy = dy;
            int[] head = body.peekFirst();
            int[] n = {head[0] + dx, head[1] + dy};
            boolean eat = n[0] == food[0] && n[1] == food[1];
            if (!eat) body.pollLast();
            if (n[0] < 0 || n[1] < 0 || n[0] >= W || n[1] >= H || hits(n[0], n[1])) { over = true; return; }
            body.addFirst(n);
            if (eat) { score++; placeFood(); }
        }

        private boolean hits(int x, int y) { return body.stream().anyMatch(p -> p[0] == x && p[1] == y); }

        private void placeFood() {
            do { food = new int[]{rnd.nextInt(W), rnd.nextInt(H)}; } while (hits(food[0], food[1]));
        }
    }

    /** Tic-Tac-Toe gegen den Computer. 1 = du, 2 = Computer. */
    public static class TicTacToe {
        public final int[] f = new int[9];
        private static final int[][] LINES = {{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};

        public int winner() {
            for (int[] l : LINES)
                if (f[l[0]] != 0 && f[l[0]] == f[l[1]] && f[l[1]] == f[l[2]]) return f[l[0]];
            return 0;
        }

        public boolean full() { for (int v : f) if (v == 0) return false; return true; }

        public void play(int i) {
            if (f[i] != 0 || winner() != 0) return;
            f[i] = 1;
            if (winner() != 0 || full()) return;
            int m = find(2);                 // gewinnen
            if (m < 0) m = find(1);          // blocken
            if (m < 0) for (int c : new int[]{4,0,2,6,8,1,3,5,7}) if (f[c] == 0) { m = c; break; }
            f[m] = 2;
        }

        private int find(int p) {
            for (int i = 0; i < 9; i++) {
                if (f[i] != 0) continue;
                f[i] = p;
                boolean w = winner() == p;
                f[i] = 0;
                if (w) return i;
            }
            return -1;
        }
    }
}
