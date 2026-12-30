package de.handymod;

import java.util.*;

/** Logik der neuen Spiele (ohne Minecraft, damit man sie testen kann). */
public final class Games2 {
    private Games2() {}

    /** Flieger: durch die Luecken fliegen. Feld 152 x 180. */
    public static class Flier {
        public static final int W = 152, H = 180, GAP = 54, PIPE = 22;
        public double y = 80, speed = 0;
        public final double[] x = {170, 265};
        public final int[] gap = new int[2];
        public int score = 0;
        public boolean started, over;
        private final Random rnd = new Random();

        public Flier() { gap[0] = newGap(); gap[1] = newGap(); }

        public void flap() { if (!over) { started = true; speed = -4.2; } }

        public void step() {
            if (!started || over) return;
            speed = Math.min(5, speed + 0.5);
            y += speed;
            if (y < 0) y = 0;
            if (y > H - 8) over = true;
            for (int i = 0; i < 2; i++) {
                double before = x[i];
                x[i] -= 2.5;
                if (before + PIPE >= 30 && x[i] + PIPE < 30) score++;
                if (x[i] < -PIPE) { x[i] += 190; gap[i] = newGap(); }
                if (x[i] < 40 && x[i] + PIPE > 30 && (y < gap[i] || y + 8 > gap[i] + GAP)) over = true;
            }
        }

        private int newGap() { return 20 + rnd.nextInt(H - GAP - 40); }
    }

    /** Ball und Schlaeger, Feld 152 x 180. */
    public static class Breakout {
        public static final int W = 152, H = 180, PAD = 30;
        public final boolean[] brick = new boolean[40];   // 8 Spalten x 5 Reihen
        public double bx, by, vx, vy, pad = 61;
        public int score = 0, lives = 3;
        public boolean running;

        public Breakout() { Arrays.fill(brick, true); reset(); }

        private void reset() { running = false; vx = 1.8; vy = -3; }

        public void launch() { if (lives > 0) running = true; }

        public void move(double center) { pad = Math.max(0, Math.min(W - PAD, center - PAD / 2.0)); }

        public void step() {
            if (!running) { bx = pad + PAD / 2.0 - 2; by = H - 14; return; }
            bx += vx; by += vy;
            if (bx < 0) { bx = 0; vx = -vx; }
            if (bx > W - 4) { bx = W - 4; vx = -vx; }
            if (by < 0) { by = 0; vy = -vy; }
            if (vy > 0 && by + 4 >= H - 10 && by + 4 <= H - 4 && bx + 4 >= pad && bx <= pad + PAD) {
                vy = -vy;
                vx = (bx + 2 - (pad + PAD / 2.0)) / 5;   // Treffpunkt bestimmt den Winkel
                by = H - 14;
            }
            int col = (int) ((bx + 2) / 19), row = (int) ((by + 2 - 16) / 10);
            if (by + 2 >= 16 && col >= 0 && col < 8 && row >= 0 && row < 5 && brick[row * 8 + col]) {
                brick[row * 8 + col] = false;
                vy = -vy;
                score += 10;
                boolean left = false;
                for (boolean b : brick) left |= b;
                if (!left) { Arrays.fill(brick, true); reset(); }   // naechste Runde
            }
            if (by > H) { lives--; reset(); }
        }
    }

    /** Minensucher 9 x 9 mit 10 Minen. */
    public static class Mines {
        public final boolean[] mine = new boolean[81], open = new boolean[81], flag = new boolean[81];
        public boolean over, won;
        private boolean placed;

        public int around(int i) {
            int n = 0;
            for (int j : neighbours(i)) if (mine[j]) n++;
            return n;
        }

        private static List<Integer> neighbours(int i) {
            List<Integer> l = new ArrayList<>();
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                int x = i % 9 + dx, y = i / 9 + dy;
                if ((dx != 0 || dy != 0) && x >= 0 && x < 9 && y >= 0 && y < 9) l.add(y * 9 + x);
            }
            return l;
        }

        public void toggleFlag(int i) { if (!over && !open[i]) flag[i] = !flag[i]; }

        public void reveal(int i) {
            if (over || open[i] || flag[i]) return;
            if (!placed) {                              // erster Klick ist immer sicher
                List<Integer> free = new ArrayList<>();
                for (int j = 0; j < 81; j++) if (j != i && !neighbours(i).contains(j)) free.add(j);
                Collections.shuffle(free);
                for (int j = 0; j < 10; j++) mine[free.get(j)] = true;
                placed = true;
            }
            if (mine[i]) { open[i] = true; over = true; return; }
            Deque<Integer> todo = new ArrayDeque<>(List.of(i));
            while (!todo.isEmpty()) {
                int c = todo.pop();
                if (open[c]) continue;
                open[c] = true;
                flag[c] = false;
                if (around(c) == 0) for (int j : neighbours(c)) if (!open[j] && !mine[j]) todo.push(j);
            }
            int shown = 0;
            for (boolean o : open) if (o) shown++;
            if (shown == 71) { won = true; over = true; }
        }
    }

    /** Vier gewinnt gegen den Computer. 1 = du, 2 = Computer. Reihe 0 ist oben. */
    public static class Four {
        public final int[] f = new int[42];
        public int winner = 0;

        public boolean full() { for (int c = 0; c < 7; c++) if (f[c] == 0) return false; return true; }

        private int drop(int col, int p) {
            for (int r = 5; r >= 0; r--) if (f[r * 7 + col] == 0) { f[r * 7 + col] = p; return r * 7 + col; }
            return -1;
        }

        private boolean wins(int i) {
            int p = f[i], x = i % 7, y = i / 7;
            int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
            for (int[] d : dirs) {
                int n = 1;
                for (int s = -1; s <= 1; s += 2)
                    for (int k = 1; k < 4; k++) {
                        int cx = x + d[0] * k * s, cy = y + d[1] * k * s;
                        if (cx < 0 || cx > 6 || cy < 0 || cy > 5 || f[cy * 7 + cx] != p) break;
                        n++;
                    }
                if (n >= 4) return true;
            }
            return false;
        }

        private boolean canWin(int col, int p) {
            int i = drop(col, p);
            if (i < 0) return false;
            boolean w = wins(i);
            f[i] = 0;
            return w;
        }

        public void play(int col) {
            if (winner != 0 || f[col] != 0) return;
            if (wins(drop(col, 1))) { winner = 1; return; }
            if (full()) return;
            int pick = -1;
            for (int p : new int[]{2, 1})                 // erst gewinnen, dann blocken
                for (int c = 0; c < 7 && pick < 0; c++) if (canWin(c, p)) pick = c;
            if (pick < 0) {
                for (int c : new int[]{3, 2, 4, 1, 5, 0, 6}) {
                    int i = drop(c, 2);
                    if (i < 0) continue;
                    boolean gift = false;                 // nichts verschenken
                    for (int k = 0; k < 7; k++) gift |= canWin(k, 1);
                    f[i] = 0;
                    if (!gift) { pick = c; break; }
                }
            }
            for (int c = 0; c < 7 && pick < 0; c++) if (f[c] == 0) pick = c;
            if (wins(drop(pick, 2))) winner = 2;
        }
    }
}
