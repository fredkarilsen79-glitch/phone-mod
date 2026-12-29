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

    public static class Game2048 {
        public final int[] f = new int[16];
        public int score = 0;
        private final Random rnd = new Random();

        public Game2048() { spawn(); spawn(); }

        /** dir: 0 links, 1 rechts, 2 hoch, 3 runter */
        public void move(int dir) {
            boolean changed = false;
            for (int line = 0; line < 4; line++) {
                int[] idx = new int[4];
                for (int i = 0; i < 4; i++) {
                    int p = dir == 1 || dir == 3 ? 3 - i : i;
                    idx[i] = dir < 2 ? line * 4 + p : p * 4 + line;
                }
                int[] out = new int[4];
                int n = 0;
                boolean merged = false;
                for (int i : idx) {
                    int v = f[i];
                    if (v == 0) continue;
                    if (n > 0 && out[n - 1] == v && !merged) { out[n - 1] *= 2; score += out[n - 1]; merged = true; }
                    else { out[n++] = v; merged = false; }
                }
                for (int i = 0; i < 4; i++) { changed |= f[idx[i]] != out[i]; f[idx[i]] = out[i]; }
            }
            if (changed) spawn();
        }

        public boolean over() {
            for (int i = 0; i < 16; i++) {
                if (f[i] == 0) return false;
                if (i % 4 < 3 && f[i] == f[i + 1]) return false;
                if (i < 12 && f[i] == f[i + 4]) return false;
            }
            return true;
        }

        private void spawn() {
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < 16; i++) if (f[i] == 0) free.add(i);
            if (!free.isEmpty()) f[free.get(rnd.nextInt(free.size()))] = rnd.nextInt(10) == 0 ? 4 : 2;
        }
    }

    public static class Memory {
        public final int[] card = new int[16];
        public final boolean[] found = new boolean[16];
        public int first = -1, second = -1, moves = 0;

        public Memory() {
            List<Integer> l = new ArrayList<>();
            for (int i = 0; i < 16; i++) l.add(i / 2);
            Collections.shuffle(l);
            for (int i = 0; i < 16; i++) card[i] = l.get(i);
        }

        public boolean open(int i) { return found[i] || i == first || i == second; }

        public void pick(int i) {
            if (second >= 0) { first = -1; second = -1; }
            if (open(i)) return;
            if (first < 0) { first = i; return; }
            second = i;
            moves++;
            if (card[first] == card[second]) { found[first] = true; found[second] = true; }
        }
    }
}
