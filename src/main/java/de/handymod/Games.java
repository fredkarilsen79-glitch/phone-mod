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
            int m = find(2);
            if (m < 0) m = find(1);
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

    public static class Flappy {
        public static final int W = 140, H = 180;
        public double birdY = H / 2.0, vel = 0;
        public final List<int[]> pipes = new ArrayList<>(); // {x, gapY, scored}
        public int score = 0;
        public boolean over = false;
        private final Random rnd = new Random();

        public Flappy() {
            pipes.add(new int[]{W + 20, 50 + rnd.nextInt(H - 100), 0});
            pipes.add(new int[]{W + 95, 50 + rnd.nextInt(H - 100), 0});
        }

        public void flap() {
            if (!over) vel = -3.8;
        }

        public void step() {
            if (over) return;
            vel = Math.min(5.0, vel + 0.35);
            birdY += vel;
            if (birdY < 0 || birdY + 10 > H - 10) { over = true; return; }

            for (int[] p : pipes) {
                p[0] -= 2;
                if (p[0] + 18 < 0) {
                    p[0] = W + 15;
                    p[1] = 45 + rnd.nextInt(H - 95);
                    p[2] = 0;
                }
                if (p[2] == 0 && p[0] + 18 < 24) {
                    p[2] = 1;
                    score++;
                }
                if (34 > p[0] && 24 < p[0] + 18) {
                    if (birdY < p[1] - 24 || birdY + 10 > p[1] + 24) { over = true; return; }
                }
            }
        }
    }

    public static class Minesweeper {
        public static final int W = 7, H = 8, MINES = 9;
        public final boolean[] mine = new boolean[W * H];
        public final boolean[] open = new boolean[W * H];
        public final boolean[] flag = new boolean[W * H];
        public final int[] adj = new int[W * H];
        public boolean over = false, won = false;
        private boolean generated = false;

        private void generate(int safeIdx) {
            Random rnd = new Random();
            int placed = 0;
            while (placed < MINES) {
                int idx = rnd.nextInt(W * H);
                if (idx == safeIdx || mine[idx]) continue;
                mine[idx] = true;
                placed++;
            }
            for (int i = 0; i < W * H; i++) {
                if (mine[i]) continue;
                int x = i % W, y = i / W, count = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && nx < W && ny >= 0 && ny < H && mine[ny * W + nx]) count++;
                    }
                }
                adj[i] = count;
            }
            generated = true;
        }

        public void toggleFlag(int i) {
            if (!over && !won && !open[i]) flag[i] = !flag[i];
        }

        public void reveal(int i) {
            if (over || won || open[i] || flag[i]) return;
            if (!generated) generate(i);
            open[i] = true;
            if (mine[i]) {
                over = true;
                for (int k = 0; k < W * H; k++) if (mine[k]) open[k] = true;
                return;
            }
            if (adj[i] == 0) {
                int x = i % W, y = i / W;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && nx < W && ny >= 0 && ny < H) reveal(ny * W + nx);
                    }
                }
            }
            checkWin();
        }

        private void checkWin() {
            for (int i = 0; i < W * H; i++) if (!mine[i] && !open[i]) return;
            won = true;
        }
    }

    public static class Pong {
        public static final int W = 140, H = 180, PAD_H = 30;
        public double p1Y = (H - PAD_H) / 2.0, p2Y = (H - PAD_H) / 2.0;
        public double bx = W / 2.0, by = H / 2.0, vx = -2.2, vy = 1.6;
        public int s1 = 0, s2 = 0;
        public boolean over = false;
        private final Random rnd = new Random();

        public void movePlayer(double dy) {
            if (!over) p1Y = Math.max(0, Math.min(H - PAD_H, p1Y + dy));
        }

        public void step() {
            if (over) return;
            bx += vx;
            by += vy;
            if (by <= 0) { by = 0; vy = -vy; }
            if (by >= H - 6) { by = H - 6; vy = -vy; }

            // KI-Schlaeger
            double target = by - PAD_H / 2.0 + 3;
            if (p2Y + 2 < target) p2Y = Math.min(H - PAD_H, p2Y + 1.9);
            else if (p2Y - 2 > target) p2Y = Math.max(0, p2Y - 1.9);

            // Spieler-Kollision
            if (vx < 0 && bx <= 12 && bx >= 6 && by + 6 >= p1Y && by <= p1Y + PAD_H) {
                bx = 12;
                vx = Math.min(4.5, -vx * 1.05);
                vy += ((by + 3) - (p1Y + PAD_H / 2.0)) * 0.08;
            }
            // KI-Kollision
            if (vx > 0 && bx + 6 >= W - 12 && bx <= W - 6 && by + 6 >= p2Y && by <= p2Y + PAD_H) {
                bx = W - 18;
                vx = Math.max(-4.5, -vx * 1.05);
                vy += ((by + 3) - (p2Y + PAD_H / 2.0)) * 0.08;
            }

            if (bx < 0) { s2++; reset(1); }
            else if (bx > W) { s1++; reset(-1); }
            if (s1 >= 5 || s2 >= 5) over = true;
        }

        private void reset(int dir) {
            bx = W / 2.0 - 3;
            by = H / 2.0 - 3;
            vx = dir * 2.2;
            vy = (rnd.nextBoolean() ? 1 : -1) * (1.2 + rnd.nextDouble());
        }
    }

    public static class Simon {
        public final List<Integer> seq = new ArrayList<>();
        public int lit = -1, inputIdx = 0;
        public boolean showing = true, over = false;
        private int showStep = 0, timer = 10;
        private final Random rnd = new Random();

        public Simon() { nextRound(); }

        private void nextRound() {
            seq.add(rnd.nextInt(4));
            showing = true;
            showStep = 0;
            inputIdx = 0;
            timer = 12;
            lit = -1;
        }

        public void step() {
            if (over) return;
            if (showing) {
                if (--timer > 0) return;
                if (lit >= 0) {
                    lit = -1;
                    timer = 6;
                } else if (showStep < seq.size()) {
                    lit = seq.get(showStep++);
                    timer = 14;
                } else {
                    showing = false;
                }
            } else if (lit >= 0 && --timer <= 0) {
                lit = -1;
            }
        }

        public void press(int pad) {
            if (over || showing) return;
            lit = pad;
            timer = 8;
            if (seq.get(inputIdx) != pad) {
                over = true;
                return;
            }
            if (++inputIdx >= seq.size()) nextRound();
        }
    }
}
