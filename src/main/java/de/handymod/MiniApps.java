package de.handymod;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.lwjgl.glfw.GLFW;

/** Extra apps from the App Store. Coordinates are relative to the phone screen (160 x 230). */
public final class MiniApps {
    private MiniApps() {}

    public interface MiniApp {
        void draw(GuiGraphicsExtractor g, Font font);
        default void click(double x, double y) {}
        default void tick() {}
        default boolean usesKeys() { return false; }
    }

    private static final MiniApp[] APPS = new MiniApp[Apps.NAMES.length - Apps.FIRST_EXTRA];

    /** Instances persist so background features like the stopwatch keep running. */
    public static MiniApp get(int id) {
        int i = id - Apps.FIRST_EXTRA;
        if (APPS[i] == null)
            APPS[i] = switch (i) {
                case 0 -> new Clock();
                case 1 -> new Dice();
                case 2 -> new Nether();
                case 3 -> new PongApp();
                case 4 -> new SimonApp();
                case 5 -> new LightsApp();
                case 6 -> new LampApp();
                case 7 -> new StatusApp();
                case 8 -> new ArmorApp();
                case 9 -> new BuildApp();
                default -> new StorageApp();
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
            g.centeredText(font, "Stopwatch", 80, 14, 0xFFFFFFFF);
            g.centeredText(font, format(watch()), 80, 34, 0xFFFFE082);
            button(g, font, 12, 52, 64, 20, started == 0 ? "Start" : "Stop");
            button(g, font, 84, 52, 64, 20, "Reset");
            g.centeredText(font, "Timer", 80, 100, 0xFFFFFFFF);
            long left = timerEnd - System.currentTimeMillis();
            g.centeredText(font, timerEnd == 0 ? "--:--" : left > 0 ? format(left) : "Time's up!", 80, 120, left > 0 ? 0xFFFFE082 : 0xFFFF5252);
            int[] minutes = {1, 5, 10};
            for (int i = 0; i < 3; i++) button(g, font, 8 + i * 50, 138, 44, 20, minutes[i] + " min");
            button(g, font, 40, 164, 80, 16, "Off");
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
            String[] labels = {"Dice 1-6", "1-20", "1-100", "Coin"};
            for (int i = 0; i < 4; i++) button(g, font, 25, 100 + i * 26, 110, 20, labels[i]);
        }

        public void click(double x, double y) {
            for (int i = 0; i < 4; i++)
                if (in(x, y, 25, 100 + i * 26, 110, 20))
                    result = i == 3 ? (rnd.nextBoolean() ? "Heads" : "Tails")
                            : String.valueOf(1 + rnd.nextInt(i == 0 ? 6 : i == 1 ? 20 : 100));
        }
    }

    private static class Nether implements MiniApp {
        public void draw(GuiGraphicsExtractor g, Font font) {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            boolean nether = mc.level.dimension().identifier().getPath().equals("the_nether");
            int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
            g.centeredText(font, "Portal Calculator", 80, 20, 0xFFFFFFFF);
            g.centeredText(font, "You are here:", 80, 55, 0xFFCCCCCC);
            g.centeredText(font, "X " + x + "  Z " + z, 80, 70, 0xFFFFFFFF);
            g.centeredText(font, nether ? "In Overworld:" : "In Nether:", 80, 110, 0xFFCCCCCC);
            g.centeredText(font, "X " + (nether ? x * 8 : Math.floorDiv(x, 8)) + "  Z " + (nether ? z * 8 : Math.floorDiv(z, 8)), 80, 125, 0xFFFFE082);
        }
    }

    private static class PongApp implements MiniApp {
        private final Games3.Pong p = new Games3.Pong();

        public boolean usesKeys() { return true; }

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
            g.text(font, "You " + p.mine + " : " + p.theirs + " CPU", 5, 8, 0xFFFFFFFF);
            g.fill(4, 22, 156, 202, 0xFF0B0D1A);
            g.fill(4 + (int) p.cpu, 26, 34 + (int) p.cpu, 32, 0xFFE53935);
            g.fill(4 + (int) p.me, 192, 34 + (int) p.me, 198, 0xFF66BB6A);
            g.fill(4 + (int) p.x, 22 + (int) p.y, 8 + (int) p.x, 26 + (int) p.y, 0xFFFFFFFF);
            if (p.vx == 0) g.centeredText(font, "Click / A, D", 80, 130, 0xFFCCCCCC);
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
            String text = s.over ? "Wrong! Best: " + s.best : s.sequence.isEmpty() ? "Memorize colors"
                    : (s.showing ? "Watch... " : "Your turn ") + s.sequence.size();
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
            g.centeredText(font, l.solved() ? "Solved in " + l.moves + "!" : "Turn all off: " + l.moves, 80, 16, 0xFFFFFFFF);
            for (int i = 0; i < 25; i++) {
                int x = 10 + (i % 5) * 28, y = 36 + (i / 5) * 28;
                g.fill(x, y, x + 26, y + 26, l.on[i] ? 0xFFFFE082 : 0xFF2A2F45);
            }
            button(g, font, 35, 188, 90, 18, "New");
        }
    }

    private static class LampApp implements MiniApp {
        public void draw(GuiGraphicsExtractor g, Font font) {
            Config c = HandyMod.config;
            g.centeredText(font, "Flashlight", 80, 14, 0xFFFFFFFF);
            g.fill(52, 30, 108, 86, c.lamp ? 0xFFFFE082 : 0xFF3A3F4B);
            g.centeredText(font, c.lamp ? "ON" : "OFF", 80, 54, c.lamp ? 0xFF000000 : 0xFFFFFFFF);
            button(g, font, 20, 100, 120, 22, c.lamp ? "Turn Off" : "Turn On");
            button(g, font, 20, 130, 120, 22, c.lampFullbright ? "Mode: Fullbright" : "Mode: Realistic");
            button(g, font, 20, 160, 120, 22, "Torch in Hand: " + (c.handLight ? "ON" : "OFF"));
            g.centeredText(font, "Only visible to you", 80, 195, 0xFFCCCCCC);
        }

        public void click(double x, double y) {
            Config c = HandyMod.config;
            if (in(x, y, 52, 30, 56, 56) || in(x, y, 20, 100, 120, 22)) c.lamp = !c.lamp;
            else if (in(x, y, 20, 130, 120, 22)) c.lampFullbright = !c.lampFullbright;
            else if (in(x, y, 20, 160, 120, 22)) c.handLight = !c.handLight;
            else return;
            c.save();
        }
    }

    private static class StatusApp implements MiniApp {
        public void draw(GuiGraphicsExtractor g, Font font) {
            var mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;
            var pos = mc.player.blockPosition();
            int blockLight = mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
            String biome = mc.level.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
            int[] death = HandyMod.config.death;
            String[] lines = {"X " + pos.getX() + "  Y " + pos.getY() + "  Z " + pos.getZ(),
                    "Facing: " + mc.player.getDirection().getName(), "Biome: " + biome,
                    "Block Light: " + blockLight + (blockLight == 0 ? " (Mobs!)" : ""), "FPS: " + mc.getFps(),
                    "Last Death:", death == null ? "-" : death[0] + " " + death[1] + " " + death[2]};
            g.centeredText(font, "Status", 80, 10, 0xFFFFFFFF);
            for (int i = 0; i < lines.length; i++) g.text(font, font.plainSubstrByWidth(lines[i], 148), 8, 32 + i * 18, 0xFFFFFFFF);
        }
    }

    private static class ArmorApp implements MiniApp {
        public void draw(GuiGraphicsExtractor g, Font font) {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            g.centeredText(font, "Durability", 80, 10, 0xFFFFFFFF);
            var slots = new net.minecraft.world.entity.EquipmentSlot[]{
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
                    net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.OFFHAND};
            for (int i = 0; i < slots.length; i++) {
                var stack = player.getItemBySlot(slots[i]);
                int y = 28 + i * 27;
                if (stack.isEmpty()) { g.text(font, "-", 30, y + 6, 0xFF888888); continue; }
                g.item(stack, 8, y);
                g.text(font, font.plainSubstrByWidth(stack.getHoverName().getString(), 126), 30, y, 0xFFFFFFFF);
                if (stack.isDamageableItem()) {
                    int rest = stack.getMaxDamage() - stack.getDamageValue();
                    double part = rest / (double) stack.getMaxDamage();
                    g.fill(30, y + 12, 130, y + 16, 0xFF333333);
                    g.fill(30, y + 12, 30 + (int) (100 * part), y + 16, part < 0.2 ? 0xFFFF5252 : 0xFF4ADE80);
                    g.text(font, String.valueOf(rest), 133, y + 10, 0xFFCCCCCC);
                }
            }
        }
    }

    /** Calculates how many blocks a structure requires. */
    private static class BuildApp implements MiniApp {
        private final int[] size = {10, 10, 4};

        public void draw(GuiGraphicsExtractor g, Font font) {
            g.centeredText(font, "Build Calculator", 80, 10, 0xFFFFFFFF);
            String[] names = {"Length", "Width", "Height"};
            for (int i = 0; i < 3; i++) {
                button(g, font, 8, 28 + i * 24, 24, 20, "-");
                g.centeredText(font, names[i] + ": " + size[i], 80, 34 + i * 24, 0xFFFFFFFF);
                button(g, font, 128, 28 + i * 24, 24, 20, "+");
            }
            int floor = size[0] * size[1];
            int walls = (size[0] > 1 && size[1] > 1 ? 2 * (size[0] + size[1]) - 4 : floor) * size[2];
            result(g, font, 112, "Floor", floor);
            result(g, font, 140, "Walls", walls);
            result(g, font, 168, "House (with Roof)", walls + 2 * floor);
        }

        private static void result(GuiGraphicsExtractor g, Font font, int y, String name, int n) {
            g.text(font, name + ": " + n, 8, y, 0xFFFFE082);
            g.text(font, "= " + n / 64 + " Stacks + " + n % 64, 8, y + 11, 0xFFCCCCCC);
        }

        public void click(double x, double y) {
            for (int i = 0; i < 3; i++) {
                if (in(x, y, 8, 28 + i * 24, 24, 20)) size[i] = Math.max(1, size[i] - 1);
                if (in(x, y, 128, 28 + i * 24, 24, 20)) size[i] = Math.min(128, size[i] + 1);
            }
        }
    }

    /** Counts and lists all items in your inventory. */
    private static class StorageApp implements MiniApp {
        private int page;

        public void draw(GuiGraphicsExtractor g, Font font) {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            var count = new java.util.LinkedHashMap<net.minecraft.world.item.Item, Integer>();
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (!stack.isEmpty()) count.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
            var list = new java.util.ArrayList<>(count.entrySet());
            list.sort((a, b) -> b.getValue() - a.getValue());
            int pages = Math.max(1, (list.size() + 6) / 7);
            page = Math.floorMod(page, pages);
            g.centeredText(font, "Storage", 80, 10, 0xFFFFFFFF);
            for (int i = 0; i < 7 && page * 7 + i < list.size(); i++) {
                var e = list.get(page * 7 + i);
                var stack = new net.minecraft.world.item.ItemStack(e.getKey());
                g.item(stack, 6, 24 + i * 23);
                g.text(font, e.getValue() + "x " + font.plainSubstrByWidth(stack.getHoverName().getString(), 100), 27, 29 + i * 23, 0xFFFFFFFF);
            }
            button(g, font, 40, 190, 80, 16, "Page " + (page + 1) + "/" + pages);
        }

        public void click(double x, double y) {
            if (in(x, y, 40, 190, 80, 16)) page++;
        }
    }
}
