package de.handymod;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.lwjgl.glfw.GLFW;

/** Die kleinen Apps aus dem Store. Koordinaten sind relativ zum Handy (160 x 230). */
public final class MiniApps {
    private MiniApps() {}

    public interface MiniApp {
        void draw(GuiGraphicsExtractor g, Font font);
        default void click(double x, double y) {}
        default void tick() {}
        default boolean key(int key) { return false; }
    }

    private static final MiniApp[] APPS = new MiniApp[6];

    /** Die Apps bleiben bestehen, damit z. B. die Stoppuhr weiterlaeuft. */
    public static MiniApp get(int id) {
        int i = id - Apps.FIRST_EXTRA;
        if (APPS[i] == null)
            APPS[i] = switch (i) {
                case 0 -> new Clock();
                case 1 -> new Dice();
                case 2 -> new Nether();
                case 3 -> new PongApp();
                case 4 -> new SimonApp();
                default -> new LightsApp();
            };
        return APPS[i];
    }

    private static boolean in(double x, double y, int bx, int by, int bw, int bh) {
        return x >= bx && x < bx + bw && y >= by && y < by + bh;
    }

    private static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label) {
        g.fill(x, y, x + w, y + h, 0xAA000000);
        g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private static class Clock implements MiniApp {
        private long started, stored, timerEnd;

        private long watch() { return stored + (started == 0 ? 0 : System.currentTimeMillis() - started); }

        private static String format(long ms) {
            return String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10);
        }

        public void draw(GuiGraphicsExtractor g, Font font) {
            g.centeredText(font, "Stoppuhr", 80, 14, 0xFFFFFFFF);
            g.centeredText(font, format(watch()), 80, 34, 0xFFFFE082);
            button(g, font, 12, 52, 64, 20, started == 0 ? "Start" : "Stopp");
            button(g, font, 84, 52, 64, 20, "Zurück");
            g.centeredText(font, "Timer", 80, 100, 0xFFFFFFFF);
            long left = timerEnd - System.currentTimeMillis();
            g.centeredText(font, timerEnd == 0 ? "--:--" : left > 0 ? format(left) : "Zeit ist um!", 80, 120, left > 0 ? 0xFFFFE082 : 0xFFFF5252);
            int[] minutes = {1, 5, 10};
            for (int i = 0; i < 3; i++) button(g, font, 8 + i * 50, 138, 44, 20, minutes[i] + " min");
            button(g, font, 40, 164, 80, 16, "Aus");
        }

        public void click(double x, double y) {
            long now = System.currentTimeMillis();
            if (in(x, y, 12, 52, 64, 20)) {
                if (started == 0) started = now;
                else { stored = watch(); started = 0; }
            }
            if (in(x, y, 84, 52, 64, 20)) { started = 0; stored = 0; }
            int[] minutes = {1, 5, 10};
            for (int i = 0; i < 3; i++) if (in(x, y, 8 + i * 50, 138, 44, 20)) timerEnd = now + minutes[i] * 60000L;
            if (in(x, y, 40, 164, 80, 16)) timerEnd = 0;
        }
    }

    private static class Dice implements MiniApp {
        private final Random rnd = new Random();
        private String result = "?";

        public void draw(GuiGraphicsExtractor g, Font font) {
            g.pose().pushMatrix();
            g.pose().translate(80, 50);
            g.pose().scale(3f, 3f);
            g.centeredText(font, result, 0, 0, 0xFFFFFFFF);
            g.pose().popMatrix();
            String[] labels = {"Würfel 1-6", "1-20", "1-100", "Münze"};
            for (int i = 0; i < 4; i++) button(g, font, 25, 100 + i * 26, 110, 20, labels[i]);
        }

        public void click(double x, double y) {
            for (int i = 0; i < 4; i++)
                if (in(x, y, 25, 100 + i * 26, 110, 20))
                    result = i == 3 ? (rnd.nextBoolean() ? "Kopf" : "Zahl")
                            : String.valueOf(1 + rnd.nextInt(i == 0 ? 6 : i == 1 ? 20 : 100));
        }
    }

    private static class Nether implements MiniApp {
        public void draw(GuiGraphicsExtractor g, Font font) {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            boolean nether = mc.level.dimension().identifier().getPath().equals("the_nether");
            int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
            g.centeredText(font, "Portal-Rechner", 80, 20, 0xFFFFFFFF);
            g.centeredText(font, "Du bist hier:", 80, 55, 0xFFCCCCCC);
            g.centeredText(font, "X " + x + "  Z " + z, 80, 70, 0xFFFFFFFF);
            g.centeredText(font, nether ? "In der Oberwelt:" : "Im Nether:", 80, 110, 0xFFCCCCCC);
            g.centeredText(font, "X " + (nether ? x * 8 : Math.floorDiv(x, 8)) + "  Z " + (nether ? z * 8 : Math.floorDiv(z, 8)), 80, 125, 0xFFFFE082);
        }
    }

    private static class PongApp implements MiniApp {
        private final Games3.Pong p = new Games3.Pong();

        public void tick() {
            var window = Minecraft.getInstance().getWindow();
            if (com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, GLFW.GLFW_KEY_A)) p.move(-6);
            if (com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, GLFW.GLFW_KEY_D)) p.move(6);
            p.step();
        }

        public void click(double x, double y) {
            if (y < 20 || y > 205) return;
            p.move(x - 4 - 15 - p.me);
            p.start();
        }

        public void draw(GuiGraphicsExtractor g, Font font) {
            g.text(font, "Du " + p.mine + " : " + p.theirs + " PC", 5, 8, 0xFFFFFFFF);
            g.fill(4, 22, 156, 202, 0xFF0B0D1A);
            g.fill(4 + (int) p.cpu, 26, 34 + (int) p.cpu, 32, 0xFFE53935);
            g.fill(4 + (int) p.me, 192, 34 + (int) p.me, 198, 0xFF66BB6A);
            g.fill(4 + (int) p.x, 22 + (int) p.y, 8 + (int) p.x, 26 + (int) p.y, 0xFFFFFFFF);
            if (p.vx == 0) g.centeredText(font, "Klick / A, D", 80, 130, 0xFFCCCCCC);
        }
    }

    private static class SimonApp implements MiniApp {
        private final Games3.Simon s = new Games3.Simon();
        private static final int[] DARK = {0xFF7F1D1D, 0xFF14532D, 0xFF1E3A8A, 0xFF713F12};
        private static final int[] LIGHT = {0xFFFF5252, 0xFF4ADE80, 0xFF60A5FA, 0xFFFDE047};

        public void tick() { s.tick(); }

        public void click(double x, double y) {
            for (int i = 0; i < 4; i++) if (in(x, y, 12 + (i % 2) * 70, 40 + (i / 2) * 70, 66, 66)) s.press(i);
            if (in(x, y, 35, 188, 90, 18)) s.start();
        }

        public void draw(GuiGraphicsExtractor g, Font font) {
            String text = s.over ? "Falsch! Best: " + s.best : s.sequence.isEmpty() ? "Merk dir die Farben"
                    : (s.showing ? "Schau zu... " : "Du bist dran ") + s.sequence.size();
            g.centeredText(font, text, 80, 18, 0xFFFFFFFF);
            for (int i = 0; i < 4; i++) {
                int x = 12 + (i % 2) * 70, y = 40 + (i / 2) * 70;
                g.fill(x, y, x + 66, y + 66, s.lit() == i ? LIGHT[i] : DARK[i]);
            }
            button(g, font, 35, 188, 90, 18, "Start");
        }
    }

    private static class LightsApp implements MiniApp {
        private Games3.Lights l = new Games3.Lights();

        public void click(double x, double y) {
            for (int i = 0; i < 25; i++) if (in(x, y, 10 + (i % 5) * 28, 36 + (i / 5) * 28, 26, 26)) l.press(i);
            if (in(x, y, 35, 188, 90, 18)) l = new Games3.Lights();
        }

        public void draw(GuiGraphicsExtractor g, Font font) {
            g.centeredText(font, l.solved() ? "Geschafft in " + l.moves + "!" : "Alles ausschalten: " + l.moves, 80, 16, 0xFFFFFFFF);
            for (int i = 0; i < 25; i++) {
                int x = 10 + (i % 5) * 28, y = 36 + (i / 5) * 28;
                g.fill(x, y, x + 26, y + 26, l.on[i] ? 0xFFFFE082 : 0xFF2A2F45);
            }
            button(g, font, 35, 188, 90, 18, "Neu");
        }
    }
}
