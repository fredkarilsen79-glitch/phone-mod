package de.handymod;

import java.util.*;

public final class Games3 {
    private Games3() {}

    /** Pong gegen den Computer, Feld 152 x 180. */
    public static class Pong {
        public double me = 75, cpu = 75, x = 76, y = 90, vx = 0, vy = 0;
        public int mine = 0, theirs = 0;
        private final Random rnd = new Random();

        public void start() {
            if (vx != 0) return;
            if (mine >= 7 || theirs >= 7) { mine = 0; theirs = 0; }
            vx = rnd.nextBoolean() ? 2 : -2;
            vy = 3;
        }

        public void move(double d) { me = Math.max(0, Math.min(122, me + d)); }

        public void step() {
            if (vx == 0) return;
            x += vx; y += vy;
            if (x < 0 || x > 148) vx = -vx;
            cpu += Math.max(-1.8, Math.min(1.8, x - 13 - cpu));
            cpu = Math.max(0, Math.min(122, cpu));
            if (vy > 0 && y >= 166 && y <= 172 && x + 4 >= me && x <= me + 30) { vy = -vy; vx = (x + 2 - (me + 15)) / 5; }
            if (vy < 0 && y <= 10 && y >= 4 && x + 4 >= cpu && x <= cpu + 30) { vy = -vy; vx = (x + 2 - (cpu + 15)) / 5; }
            if (y < -4) { mine++; reset(); }
            if (y > 180) { theirs++; reset(); }
            if (vx == 0 && vy != 0) vx = 0.5;
        }

        private void reset() { x = 76; y = 90; vx = 0; vy = 0; }
    }

    /** Farbfolge merken und nachklicken. */
    public static class Simon {
        public final List<Integer> sequence = new ArrayList<>();
        public int input = 0, showTick = 0, best = 0;
        public boolean showing = false, over = false;
        private final Random rnd = new Random();

        public void start() { sequence.clear(); over = false; next(); }

        private void next() { sequence.add(rnd.nextInt(4)); input = 0; showTick = 0; showing = true; }

        public void tick() {
            if (showing && ++showTick >= sequence.size() * 14 + 8) showing = false;
        }

        /** Welche Farbe leuchtet gerade (-1 = keine). */
        public int lit() {
            if (!showing || showTick < 8) return -1;
            int t = showTick - 8;
            return t % 14 < 10 && t / 14 < sequence.size() ? sequence.get(t / 14) : -1;
        }

        public void press(int color) {
            if (showing || over || sequence.isEmpty()) return;
            if (sequence.get(input) != color) { over = true; return; }
            if (++input == sequence.size()) { best = Math.max(best, input); next(); }
        }
    }

    /** Alle Lichter ausschalten, 5 x 5. */
    public static class Lights {
        public final boolean[] on = new boolean[25];
        public int moves = 0;

        public Lights() {
            Random r = new Random();
            while (solved()) for (int i = 0; i < 12; i++) toggle(r.nextInt(25));
        }

        public void press(int i) { if (!solved()) { toggle(i); moves++; } }

        private void toggle(int i) {
            flip(i);
            if (i % 5 > 0) flip(i - 1);
            if (i % 5 < 4) flip(i + 1);
            if (i >= 5) flip(i - 5);
            if (i < 20) flip(i + 5);
        }

        private void flip(int i) { on[i] = !on[i]; }

        public boolean solved() {
            for (boolean b : on) if (b) return false;
            return true;
        }
    }
}
