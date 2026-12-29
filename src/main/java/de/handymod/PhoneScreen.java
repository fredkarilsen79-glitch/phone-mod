package de.handymod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {
    private enum App { HOME, CHAT, GAMES, SNAKE, TTT, MAP, CAMERA, GALLERY, SETTINGS, NOTES, G2048, MEMORY, VIEW, FLAPPY, MINESWEEPER, PONG, SIMON, CALC }

    private static final int W = 160, H = 230;
    private static final float[] SCALES = {1.0f, 0.85f, 0.70f, 0.55f};
    private static final int[][] COLORS = {
            {0xFF3A2D7D, 0xFF0E1030}, {0xFF12807A, 0xFF07222E}, {0xFFB0396F, 0xFF2A0F3D},
            {0xFF4A4F5C, 0xFF121317}, {0xFFE0762F, 0xFF4A1530}};
    private static final int[] ICON_COLORS = {0xFF34C759, 0xFF8E5CF7, 0xFF2D9CDB, 0xFFFF9F0A, 0xFFE84C88, 0xFF7D8491, 0xFFD9B310, 0xFF00ACC1};
    private static final String[][] ICONS = {
            {".#######.", "#########", "##.#.#.##", "#########", "#########", ".#######.", "..##.....", ".##......", "........."},
            {".........", ".#######.", "##.######", "#...##.##", "##.###.##", "#########", "###...###", "##.....##", "........."},
            {"..#####..", ".##...##.", ".#.....#.", ".##...##.", "..##.##..", "...###...", "....#....", ".........", "..#####.."},
            {".........", "...###...", "#########", "###...###", "##..#..##", "##.###.##", "##..#..##", "###...###", "#########"},
            {"#########", "#.......#", "#....##.#", "#....##.#", "#..#....#", "#.###..##", "######.##", "#########", "........."},
            {"....#....", ".#.###.#.", "..#####..", ".##...##.", "###...###", ".##...##.", "..#####..", ".#.###.#.", "....#...."},
            {".#######.", ".#.....#.", ".#.###.#.", ".#.....#.", ".#.###.#.", ".#.....#.", ".#.##..#.", ".#.....#.", ".#######."},
            {".#######.", ".#.....#.", ".#.....#.", ".#######.", ".#.#.#.#.", ".#######.", ".#.#.#.#.", ".#######.", "........."}};

    private record Button(int x, int y, int w, int h, String label, int icon, Runnable action) {}
    private record Image(Identifier id, int w, int h) {}

    private final List<Button> buttons = new ArrayList<>();
    private App app = App.HOME;
    private int left, top, ticks, photoIndex;
    private EditBox input, codeInput;
    private String chatTo = "";
    private Games.Snake snake;
    private Games.TicTacToe ttt;
    private Image wallpaper, photo;
    private List<Path> photos = List.of();
    private final int[] mapPixels = new int[36 * 36];
    private static final int[] MARKS = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF76FF03, 0xFFD500F9, 0xFFFFFFFF};
    private static final String[] MARK_NAMES = {"Rot", "Gelb", "Blau", "Grün", "Lila", "Weiß"};
    private static final int[] ZOOMS = {1, 2, 4, 8, 16};
    private int zoom = 1;
    private double panX, panZ;
    private Integer mapY;
    private String query = "";
    private final Deque<int[]> toSearch = new ArrayDeque<>();
    private final List<BlockPos> hits = new ArrayList<>();
    private Set<Block> wanted = Set.of();
    private final Set<KeyMapping> held = new HashSet<>();
    private boolean mapCursorUnlocked = false;
    private boolean virtualCursorLocked = false;
    private double lastRawMouseX, lastRawMouseY;
    private Games.Game2048 g2048;
    private Games.Memory memory;
    private Games.Flappy flappy;
    private Games.Minesweeper minesweeper;
    private Games.Pong pong;
    private Games.Simon simon;
    private List<String> notes = new ArrayList<>();
    private final List<int[]> photoLinks = new ArrayList<>();
    private Path viewFile;
    private String calcDisplay = "0";
    private double calcAcc = 0;
    private String calcOp = "";
    private boolean calcNewInput = true;
    private static final Path NOTES = Config.DIR.resolve("notizen.txt");
    private static final Path WALLPAPER = Config.DIR.resolve("hintergrund.png");

    public PhoneScreen() { super(Component.literal("Handy")); }

    private static int oreColor(Block block) {
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) return 0xFF00E5FF;
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) return 0xFF1A3EC9;
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) return 0xFFE51C23;
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) return 0xFF141414;
        if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) return 0xFFE67E22;
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) return 0xFFFFD700;
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return 0xFF2ECC71;
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) return 0xFFD8AF93;
        if (block == Blocks.NETHER_QUARTZ_ORE) return 0xFFF2EFE9;
        if (block == Blocks.ANCIENT_DEBRIS) return 0xFF6E473B;

        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        if (path.endsWith("_ore") || path.contains("ore_")) {
            if (path.contains("diamond")) return 0xFF00E5FF;
            if (path.contains("lapis")) return 0xFF1A3EC9;
            if (path.contains("redstone") || path.contains("ruby") || path.contains("cinnabar")) return 0xFFE51C23;
            if (path.contains("coal") || path.contains("graphite")) return 0xFF141414;
            if (path.contains("copper") || path.contains("amber")) return 0xFFE67E22;
            if (path.contains("gold") || path.contains("sulfur") || path.contains("topaz")) return 0xFFFFD700;
            if (path.contains("emerald") || path.contains("uranium") || path.contains("jade")) return 0xFF2ECC71;
            if (path.contains("iron") || path.contains("tin") || path.contains("silver") || path.contains("zinc") || path.contains("lead") || path.contains("nickel")) return 0xFFD8AF93;
            if (path.contains("cobalt") || path.contains("sapphire") || path.contains("mithril")) return 0xFF2979FF;
            if (path.contains("amethyst") || path.contains("osmium")) return 0xFFBA68C8;
            return 0xFFFF4081;
        }
        return 0;
    }

    private static int orePriority(Block block) {
        if (block == Blocks.ANCIENT_DEBRIS) return 10;
        if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) return 9;
        if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) return 8;
        if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) return 7;
        if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) return 6;
        if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) return 5;
        if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) return 4;
        if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) return 3;
        if (block == Blocks.NETHER_QUARTZ_ORE) return 2;
        if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) return 1;
        return oreColor(block) != 0 ? 6 : 0;
    }

    private float getScale() {
        return SCALES[Math.floorMod(HandyMod.config.scale, SCALES.length)];
    }

    private double toPhoneX(double screenX) {
        return left + (screenX - left) / getScale();
    }

    private double toPhoneY(double screenY) {
        return top + (screenY - top) / getScale();
    }

    private void updateLayout() {
        float s = getScale();
        if (HandyMod.config.leftHand) {
            left = 10;
            top = Math.max(18, (int) (height - (H + 8) * s));
        } else {
            left = (int) ((width - W * s) / 2f);
            top = (int) ((height - H * s) / 2f + 4);
        }
    }

    private boolean isMapCameraActive() {
        return app == App.MAP && HandyMod.config.mapAction && !mapCursorUnlocked;
    }

    public boolean toggleMapCursor() {
        if (app != App.MAP || !HandyMod.config.mapAction) return false;
        mapCursorUnlocked = !mapCursorUnlocked;
        syncMouseGrab();
        return true;
    }

    private void syncMouseGrab() {
        if (minecraft == null || minecraft.getWindow() == null) return;
        long win = minecraft.getWindow().handle();
        boolean wantLock = isMapCameraActive();
        if (wantLock && !virtualCursorLocked) {
            setFocused(null);
            GLFW.glfwSetInputMode(win, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
            double[] mx = new double[1], my = new double[1];
            GLFW.glfwGetCursorPos(win, mx, my);
            lastRawMouseX = mx[0];
            lastRawMouseY = my[0];
            virtualCursorLocked = true;
        } else if (!wantLock && virtualCursorLocked) {
            GLFW.glfwSetInputMode(win, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
            virtualCursorLocked = false;
        }
    }

    private void updateVirtualCamera() {
        if (!virtualCursorLocked || minecraft == null || minecraft.player == null) return;
        long win = minecraft.getWindow().handle();
        double[] mx = new double[1], my = new double[1];
        GLFW.glfwGetCursorPos(win, mx, my);
        double dx = mx[0] - lastRawMouseX;
        double dy = my[0] - lastRawMouseY;
        lastRawMouseX = mx[0];
        lastRawMouseY = my[0];
        if (dx != 0 || dy != 0) {
            double sens = minecraft.options.sensitivity().get() * 0.6 + 0.2;
            double mult = sens * sens * sens * 8.0;
            double invert = minecraft.options.invertYMouse().get() ? -1.0 : 1.0;
            minecraft.player.turn(dx * mult, dy * mult * invert);
        }
    }

    @Override
    protected void init() {
        updateLayout();
        if (wallpaper == null) wallpaper = loadImage(WALLPAPER, "wallpaper");
        open(app);
    }

    private void open(App next) {
        app = next;
        mapCursorUnlocked = false;
        updateLayout();
        clearWidgets();
        input = null;
        codeInput = null;
        buttons.clear();
        if (app != App.HOME) button(45, H - 16, W - 90, 12, "Home", () -> open(App.HOME));
        switch (app) {
            case HOME -> {
                App[] apps = {App.CHAT, App.GAMES, App.MAP, App.CAMERA, App.GALLERY, App.SETTINGS, App.NOTES, App.CALC};
                String[] names = {"Chat", "Spiele", "Karte", "Kamera", "Galerie", "Optionen", "Notizen", "Rechner"};
                for (int i = 0; i < apps.length; i++) {
                    App a = apps[i];
                    buttons.add(new Button(left + 15 + (i % 3) * 49, top + 64 + (i / 3) * 47, 32, 32, names[i], i, () -> open(a)));
                }
            }
            case CHAT -> {
                input = box(4, H - 36, W - 40, 200, "");
                button(W - 34, H - 36, 30, 14, "OK", this::sendChat);
                button(4, 16, W - 8, 12, "An: " + (chatTo.isEmpty() ? "alle" : chatTo), this::nextRecipient);
            }
            case GAMES -> {
                button(10, 22, 67, 34, "Snake", () -> { snake = new Games.Snake(); open(App.SNAKE); });
                button(83, 22, 67, 34, "TicTacToe", () -> { ttt = new Games.TicTacToe(); open(App.TTT); });
                button(10, 62, 67, 34, "2048", () -> { g2048 = new Games.Game2048(); open(App.G2048); });
                button(83, 62, 67, 34, "Memory", () -> { memory = new Games.Memory(); open(App.MEMORY); });
                button(10, 102, 67, 34, "Flappy", () -> { flappy = new Games.Flappy(); open(App.FLAPPY); });
                button(83, 102, 67, 34, "Minesweeper", () -> { minesweeper = new Games.Minesweeper(); open(App.MINESWEEPER); });
                button(10, 142, 67, 34, "Pong", () -> { pong = new Games.Pong(); open(App.PONG); });
                button(83, 142, 67, 34, "Simon", () -> { simon = new Games.Simon(); open(App.SIMON); });
            }
            case G2048 -> button(30, 180, W - 60, 16, "Neues Spiel", () -> g2048 = new Games.Game2048());
            case MEMORY -> {
                String[] signs = {"★", "♥", "♦", "♣", "☀", "☾", "⚡", "✿"};
                for (int i = 0; i < 16; i++) {
                    int c = i;
                    button(12 + (i % 4) * 35, 34 + (i / 4) * 35, 32, 32, memory.open(i) ? signs[memory.card[i]] : "?",
                            () -> { memory.pick(c); open(App.MEMORY); });
                }
                button(30, 182, W - 60, 16, "Neues Spiel", () -> { memory = new Games.Memory(); open(App.MEMORY); });
            }
            case FLAPPY -> button(W - 44, 4, 40, 12, "Neu", () -> { flappy = new Games.Flappy(); });
            case MINESWEEPER -> {
                for (int i = 0; i < Games.Minesweeper.W * Games.Minesweeper.H; i++) {
                    int c = i;
                    String txt = "";
                    if (minesweeper.open[i]) {
                        txt = minesweeper.mine[i] ? "✸" : (minesweeper.adj[i] > 0 ? String.valueOf(minesweeper.adj[i]) : "");
                    } else if (minesweeper.flag[i]) {
                        txt = "⚑";
                    }
                    button(10 + (i % Games.Minesweeper.W) * 20, 26 + (i / Games.Minesweeper.W) * 20, 18, 18, txt,
                            () -> { minesweeper.reveal(c); open(App.MINESWEEPER); });
                }
                button(30, 190, W - 60, 14, "Neues Spiel", () -> { minesweeper = new Games.Minesweeper(); open(App.MINESWEEPER); });
            }
            case PONG -> button(W - 44, 4, 40, 12, "Neu", () -> { pong = new Games.Pong(); });
            case SIMON -> {
                String[] labels = {"Rot", "Grün", "Blau", "Gelb"};
                for (int i = 0; i < 4; i++) {
                    int p = i;
                    button(18 + (i % 2) * 64, 42 + (i / 2) * 64, 60, 60, labels[i], () -> simon.press(p));
                }
                button(30, 178, W - 60, 16, "Neues Spiel", () -> { simon = new Games.Simon(); });
            }
            case NOTES -> {
                loadNotes();
                input = box(4, 18, W - 40, 26, "");
                button(W - 34, 18, 30, 14, "+", this::addNote);
                for (int i = 0; i < notes.size() && i < 10; i++) {
                    int n = i;
                    button(W - 18, 40 + i * 16, 14, 13, "x", () -> { notes.remove(n); saveNotes(); open(App.NOTES); });
                }
            }
            case CALC -> {
                String[] keys = {
                        "C", "⌫", "%", "/",
                        "7", "8", "9", "*",
                        "4", "5", "6", "-",
                        "1", "2", "3", "+",
                        "±", "0", ".", "="
                };
                for (int i = 0; i < keys.length; i++) {
                    String k = keys[i];
                    button(12 + (i % 4) * 35, 58 + (i / 4) * 29, 32, 26, k, () -> calcPress(k));
                }
            }
            case VIEW -> {
                release(photo);
                photo = loadImage(viewFile, "photo");
                button(30, H - 36, W - 60, 14, "In Galerie speichern", () -> {
                    copy(viewFile, Config.PHOTOS.resolve("foto_" + System.currentTimeMillis() + ".png"));
                    open(App.GALLERY);
                });
            }
            case TTT -> {
                for (int i = 0; i < 9; i++) {
                    int c = i;
                    String mark = ttt.f[i] == 1 ? "X" : ttt.f[i] == 2 ? "O" : "";
                    button(23 + (i % 3) * 39, 40 + (i / 3) * 39, 36, 36, mark, () -> { ttt.play(c); open(App.TTT); });
                }
                button(30, 170, W - 60, 16, "Neues Spiel", () -> { ttt = new Games.TicTacToe(); open(App.TTT); });
            }
            case SNAKE -> button(W - 44, 4, 40, 12, "Neu", () -> { snake = new Games.Snake(); });
            case MAP -> {
                button(4, 167, 50, 13, HandyMod.config.caveMap ? "Höhle" : "Oben", () -> {
                    HandyMod.config.caveMap = !HandyMod.config.caveMap;
                    HandyMod.config.save();
                    mapY = null;
                    open(App.MAP);
                });
                button(56, 167, 48, 13, "Mitte", () -> { panX = 0; panZ = 0; mapY = null; scanMap(); open(App.MAP); });
                button(106, 167, 50, 13, MARK_NAMES[Math.floorMod(HandyMod.config.markColor, MARKS.length)], () -> {
                    HandyMod.config.markColor = Math.floorMod(HandyMod.config.markColor + 1, MARKS.length);
                    HandyMod.config.save();
                    open(App.MAP);
                });
                input = box(4, 183, W - 40, 40, query);
                button(W - 34, 183, 30, 14, "Los", this::startSearch);
                button(4, 199, 40, 13, "Y -", () -> changeY(-4));
                button(46, 199, W - 92, 13, mapY == null ? "Y: auto" : "Y: " + mapY, () -> { mapY = null; open(App.MAP); });
                button(W - 44, 199, 40, 13, "Y +", () -> changeY(4));
                scanMap();
            }
            case CAMERA -> {
                button(30, 60, W - 60, 40, "Foto machen", () -> HandyMod.takePhoto(minecraft, false));
                button(30, 112, W - 60, 40, "Selfie", () -> HandyMod.takePhoto(minecraft, true));
            }
            case GALLERY -> {
                loadPhotos();
                button(4, H - 36, 40, 14, "<", () -> showPhoto(photoIndex - 1));
                button(W - 44, H - 36, 40, 14, ">", () -> showPhoto(photoIndex + 1));
                button(48, H - 36, W - 96, 14, "Löschen", this::deletePhoto);
                button(4, H - 54, 74, 14, "Senden", this::sendPhoto);
                button(82, H - 54, 74, 14, "Hintergrund", this::setWallpaper);
            }
            case SETTINGS -> {
                int pct = Math.round(getScale() * 100);
                button(12, 4, (W - 28) / 2, 14, "Größe: " + pct + "%", () -> {
                    HandyMod.config.scale = (HandyMod.config.scale + 1) % SCALES.length;
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                button(16 + (W - 28) / 2, 4, (W - 28) / 2, 14, HandyMod.config.leftHand ? "Linke Hand" : "Mitte", () -> {
                    HandyMod.config.leftHand = !HandyMod.config.leftHand;
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                button(12, 21, W - 24, 14, "Map-Aktion: " + (HandyMod.config.mapAction ? "AN" : "AUS"), () -> {
                    HandyMod.config.mapAction = !HandyMod.config.mapAction;
                    HandyMod.config.save();
                    releaseMovement();
                    open(App.SETTINGS);
                });
                button(12, 38, W - 24, 14, "Laufen am Handy: " + (HandyMod.config.walk ? "AN" : "AUS"), () -> {
                    HandyMod.config.walk = !HandyMod.config.walk;
                    HandyMod.config.save();
                    releaseMovement();
                    open(App.SETTINGS);
                });
                button(12, 55, W - 24, 14, "Hintergrund: " + (HandyMod.config.background == 5 ? "eigenes Bild" : "Farbe " + (HandyMod.config.background + 1)), () -> {
                    HandyMod.config.background = (HandyMod.config.background + 1) % (wallpaper == null ? 5 : 6);
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                input = box(12, 84, W - 24, 200, HandyMod.config.server);
                codeInput = box(12, 113, W - 24, 64, HandyMod.config.code);
                button(30, 134, W - 60, 14, "Verbinden", () -> {
                    HandyMod.config.server = input.getValue().trim();
                    HandyMod.config.code = codeInput.getValue();
                    HandyMod.config.save();
                    HandyMod.reconnect(minecraft);
                });
            }
        }
        syncMouseGrab();
    }

    private void button(int x, int y, int w, int h, String label, Runnable action) {
        buttons.add(new Button(left + x, top + y, w, h, label, -1, action));
    }

    private EditBox box(int x, int y, int w, int max, String value) {
        EditBox b = new EditBox(font, left + x, top + y, w, 14, Component.literal("Text"));
        b.setMaxLength(max);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    private void loadNotes() {
        try { notes = Files.exists(NOTES) ? new ArrayList<>(Files.readAllLines(NOTES)) : new ArrayList<>(); }
        catch (Exception e) { notes = new ArrayList<>(); }
    }

    private void saveNotes() {
        try { Files.write(NOTES, notes); } catch (Exception e) { System.err.println("HandyMod: Notizen " + e); }
    }

    private void addNote() {
        if (input == null || input.getValue().isBlank()) return;
        if (notes.size() >= 10) return;
        notes.add(input.getValue().trim());
        saveNotes();
        open(App.NOTES);
    }

    private void calcPress(String k) {
        if (calcDisplay.equals("Fehler") && !k.equals("C")) {
            calcDisplay = "0";
            calcNewInput = true;
        }
        switch (k) {
            case "C" -> {
                calcDisplay = "0";
                calcAcc = 0;
                calcOp = "";
                calcNewInput = true;
            }
            case "⌫" -> {
                if (!calcNewInput && calcDisplay.length() > 1) {
                    calcDisplay = calcDisplay.substring(0, calcDisplay.length() - 1);
                    if (calcDisplay.equals("-")) calcDisplay = "0";
                } else {
                    calcDisplay = "0";
                    calcNewInput = true;
                }
            }
            case "±" -> {
                if (!calcDisplay.equals("0")) {
                    calcDisplay = calcDisplay.startsWith("-") ? calcDisplay.substring(1) : "-" + calcDisplay;
                }
            }
            case "%" -> calcDisplay = formatCalc(parseCalc(calcDisplay) / 100.0);
            case "." -> {
                if (calcNewInput) {
                    calcDisplay = "0.";
                    calcNewInput = false;
                } else if (!calcDisplay.contains(".")) {
                    calcDisplay += ".";
                }
            }
            case "+", "-", "*", "/" -> {
                if (!calcOp.isEmpty() && !calcNewInput) calcEvaluate();
                calcAcc = parseCalc(calcDisplay);
                calcOp = k;
                calcNewInput = true;
            }
            case "=" -> {
                if (!calcOp.isEmpty()) {
                    calcEvaluate();
                    calcOp = "";
                    calcNewInput = true;
                }
            }
            default -> {
                if (calcNewInput || calcDisplay.equals("0")) {
                    calcDisplay = k;
                    calcNewInput = false;
                } else if (calcDisplay.length() < 12) {
                    calcDisplay += k;
                }
            }
        }
    }

    private void calcEvaluate() {
        double b = parseCalc(calcDisplay);
        double res = switch (calcOp) {
            case "+" -> calcAcc + b;
            case "-" -> calcAcc - b;
            case "*" -> calcAcc * b;
            case "/" -> b == 0 ? Double.NaN : calcAcc / b;
            default -> b;
        };
        calcDisplay = Double.isNaN(res) || Double.isInfinite(res) ? "Fehler" : formatCalc(res);
    }

    private static double parseCalc(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0; }
    }

    private static String formatCalc(double v) {
        if (Math.abs(v) < 1e-12) return "0";
        if (v == (long) v && Math.abs(v) < 1e12) return String.valueOf((long) v);
        String s = String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.length() > 12 ? String.format(Locale.ROOT, "%.4e", v) : s;
    }

    private static void copy(Path from, Path to) {
        try { Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING); }
        catch (Exception e) { System.err.println("HandyMod: Kopieren " + e); }
    }

    private void setWallpaper() {
        if (photos.isEmpty()) return;
        Path selected = photos.get(photoIndex);
        try (NativeImage img = readAnyImage(selected)) {
            if (img == null) return;
            img.writeToFile(WALLPAPER);
        } catch (Exception e) {
            System.err.println("HandyMod: Hintergrund " + e);
            return;
        }
        release(wallpaper);
        wallpaper = loadImage(WALLPAPER, "wallpaper");
        HandyMod.config.background = 5;
        HandyMod.config.save();
        open(App.HOME);
    }

    private void sendPhoto() {
        if (photos.isEmpty()) return;
        Path file = photos.get(photoIndex);
        String to = chatTo;
        CompletableFuture.runAsync(() -> {
            try (NativeImage full = readAnyImage(file)) {
                if (full == null) return;
                int w = 320;
                int h = Math.max(1, Math.min(640, full.getHeight() * w / full.getWidth()));
                Path tmp = Config.DIR.resolve("senden.png");
                try (NativeImage small = new NativeImage(w, h, false)) {
                    full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), small);
                    small.writeToFile(tmp);
                }
                HandyMod.chat.sendPhoto(to, Files.readAllBytes(tmp));
            } catch (Exception e) { System.err.println("HandyMod: Senden " + e); }
        });
        open(App.CHAT);
    }

    private void viewPhoto(int id) {
        HandyMod.chat.fetchPhoto(id, data -> minecraft.execute(() -> {
            if (minecraft.screen != this) return;
            try {
                Path dir = Files.createDirectories(Config.DIR.resolve("chatfotos"));
                viewFile = Files.write(dir.resolve("chat.png"), data);
                open(App.VIEW);
            } catch (Exception e) { System.err.println("HandyMod: Foto " + e); }
        }));
    }

    private void sendChat() {
        if (input == null) return;
        HandyMod.chat.send(chatTo, input.getValue());
        input.setValue("");
    }

    private void nextRecipient() {
        List<String> list = new ArrayList<>();
        list.add("");
        for (String n : HandyMod.chat.online)
            if (!n.equalsIgnoreCase(minecraft.getUser().getName())) list.add(n);
        chatTo = list.get((list.indexOf(chatTo) + 1) % list.size());
        String draft = input.getValue();
        open(App.CHAT);
        input.setValue(draft);
    }

    private void updateMovement() {
        boolean inArcadeGame = app == App.SNAKE || app == App.G2048 || app == App.FLAPPY || app == App.PONG;
        boolean mapAct = isMapCameraActive();
        boolean allowed = (HandyMod.config.walk || mapAct) && !inArcadeGame
                && !(input != null && input.isFocused())
                && !(codeInput != null && codeInput.isFocused());
        var o = minecraft.options;

        KeyMapping[] moveKeys = {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint};
        for (KeyMapping m : moveKeys) {
            setKeyState(m, allowed);
        }
        setKeyState(o.keyAttack, mapAct);
        setKeyState(o.keyUse, mapAct);
    }

    private void setKeyState(KeyMapping m, boolean allowed) {
        InputConstants.Key key = InputConstants.getKey(m.saveString());
        boolean down = false;
        if (allowed) {
            if (key.getType() == InputConstants.Type.KEYSYM) {
                down = InputConstants.isKeyDown(minecraft.getWindow(), key.getValue());
            } else if (key.getType() == InputConstants.Type.MOUSE) {
                down = GLFW.glfwGetMouseButton(minecraft.getWindow().handle(), key.getValue()) == GLFW.GLFW_PRESS;
            }
        }
        if (down && held.add(m)) m.setDown(true);
        else if (!down && held.remove(m)) m.setDown(false);
    }

    private void releaseMovement() {
        held.forEach(m -> m.setDown(false));
        held.clear();
    }

    @Override
    public void tick() {
        updateVirtualCamera();
        updateMovement();
        ticks++;
        if (app == App.SNAKE && ticks % 4 == 0) snake.step();
        if (app == App.FLAPPY) flappy.step();
        if (app == App.PONG) {
            if (InputConstants.isKeyDown(minecraft.getWindow(), GLFW.GLFW_KEY_W) || InputConstants.isKeyDown(minecraft.getWindow(), GLFW.GLFW_KEY_UP)) pong.movePlayer(-3.5);
            if (InputConstants.isKeyDown(minecraft.getWindow(), GLFW.GLFW_KEY_S) || InputConstants.isKeyDown(minecraft.getWindow(), GLFW.GLFW_KEY_DOWN)) pong.movePlayer(3.5);
            pong.step();
        }
        if (app == App.SIMON) simon.step();
        if (app == App.MAP) {
            searchStep();
            if (ticks % 10 == 0) scanMap();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (app == App.CALC) {
            if (k >= GLFW.GLFW_KEY_0 && k <= GLFW.GLFW_KEY_9) { calcPress(String.valueOf(k - GLFW.GLFW_KEY_0)); return true; }
            if (k >= GLFW.GLFW_KEY_KP_0 && k <= GLFW.GLFW_KEY_KP_9) { calcPress(String.valueOf(k - GLFW.GLFW_KEY_KP_0)); return true; }
            if (k == GLFW.GLFW_KEY_PERIOD || k == GLFW.GLFW_KEY_COMMA || k == GLFW.GLFW_KEY_KP_DECIMAL) { calcPress("."); return true; }
            if (k == GLFW.GLFW_KEY_KP_ADD) { calcPress("+"); return true; }
            if (k == GLFW.GLFW_KEY_MINUS || k == GLFW.GLFW_KEY_KP_SUBTRACT) { calcPress("-"); return true; }
            if (k == GLFW.GLFW_KEY_KP_MULTIPLY) { calcPress("*"); return true; }
            if (k == GLFW.GLFW_KEY_SLASH || k == GLFW.GLFW_KEY_KP_DIVIDE) { calcPress("/"); return true; }
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { calcPress("="); return true; }
            if (k == GLFW.GLFW_KEY_BACKSPACE) { calcPress("⌫"); return true; }
            if (k == GLFW.GLFW_KEY_DELETE || k == GLFW.GLFW_KEY_C) { calcPress("C"); return true; }
        }
        if (app == App.SNAKE) {
            if (k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP) { snake.turn(0, -1); return true; }
            if (k == GLFW.GLFW_KEY_S || k == GLFW.GLFW_KEY_DOWN) { snake.turn(0, 1); return true; }
            if (k == GLFW.GLFW_KEY_A || k == GLFW.GLFW_KEY_LEFT) { snake.turn(-1, 0); return true; }
            if (k == GLFW.GLFW_KEY_D || k == GLFW.GLFW_KEY_RIGHT) { snake.turn(1, 0); return true; }
        }
        if (app == App.FLAPPY && (k == GLFW.GLFW_KEY_SPACE || k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP)) {
            flappy.flap();
            return true;
        }
        if (app == App.G2048) {
            int dir = k == GLFW.GLFW_KEY_A || k == GLFW.GLFW_KEY_LEFT ? 0 : k == GLFW.GLFW_KEY_D || k == GLFW.GLFW_KEY_RIGHT ? 1
                    : k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP ? 2 : k == GLFW.GLFW_KEY_S || k == GLFW.GLFW_KEY_DOWN ? 3 : -1;
            if (dir >= 0) { g2048.move(dir); return true; }
        }
        if (app == App.MAP && input != null && input.isFocused() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) {
            startSearch();
            return true;
        }
        if (app == App.NOTES && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { addNote(); return true; }
        if (app == App.CHAT && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { sendChat(); setFocused(null); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isMapCameraActive()) {
            return true;
        }
        double px = toPhoneX(event.x());
        double py = toPhoneY(event.y());
        if ((input == null || !input.isMouseOver(px, py))
                && (codeInput == null || !codeInput.isMouseOver(px, py))) setFocused(null);
        if (app == App.CHAT)
            for (int[] l : List.copyOf(photoLinks))
                if (px >= left + 4 && px < left + W - 4 && py >= l[0] && py < l[0] + 10) {
                    viewPhoto(l[1]);
                    return true;
                }
        for (Button b : List.copyOf(buttons)) {
            if (px >= b.x && px < b.x + b.w && py >= b.y && py < b.y + b.h) {
                if (app == App.MINESWEEPER && event.button() == 1 && b.y < top + 188) {
                    int col = (b.x - (left + 10)) / 20;
                    int row = (b.y - (top + 26)) / 20;
                    if (col >= 0 && col < Games.Minesweeper.W && row >= 0 && row < Games.Minesweeper.H) {
                        minesweeper.toggleFlag(row * Games.Minesweeper.W + col);
                        open(App.MINESWEEPER);
                        return true;
                    }
                }
                if (event.button() == 0) {
                    b.action.run();
                    return true;
                }
            }
        }
        if (app == App.FLAPPY && event.button() == 0 && px >= left && px < left + W && py >= top + 20 && py < top + H - 20) {
            flappy.flap();
            return true;
        }
        return super.mouseClicked(new MouseButtonEvent(px, py, event.buttonInfo()), doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(new MouseButtonEvent(toPhoneX(event.x()), toPhoneY(event.y()), event.buttonInfo()));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        updateVirtualCamera();
        float s = getScale();
        int pmx = (int) toPhoneX(mouseX);
        int pmy = (int) toPhoneY(mouseY);

        g.pose().pushMatrix();
        g.pose().translate(left, top);
        g.pose().scale(s, s);
        g.pose().translate(-left, -top);

        rounded(g, left - 7, top - 15, W + 14, H + 22, 0xFF8A8F9C);
        rounded(g, left - 5, top - 13, W + 10, H + 18, 0xFF07070A);
        g.fill(left + W + 7, top + 30, left + W + 9, top + 58, 0xFF8A8F9C);
        int bg = HandyMod.config.background;
        if (bg == 5 && wallpaper != null) {
            int cw = Math.min(wallpaper.w, wallpaper.h * W / H);
            int ch = Math.min(wallpaper.h, wallpaper.w * H / W);
            g.blit(RenderPipelines.GUI_TEXTURED, wallpaper.id, left, top, (wallpaper.w - cw) / 2f, (wallpaper.h - ch) / 2f,
                    W, H, cw, ch, wallpaper.w, wallpaper.h);
        } else {
            int[] c = COLORS[Math.floorMod(bg, COLORS.length)];
            g.fillGradient(left, top, left + W, top + H, c[0], c[1]);
        }

        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        g.text(font, time, left + 3, top - 10, 0xFFFFFFFF);
        rounded(g, left + W / 2 - 16, top - 10, 32, 8, 0xFF1A1A20);
        g.fill(left + W - 18, top - 9, left + W - 4, top - 3, 0xFFFFFFFF);
        g.fill(left + W - 4, top - 7, left + W - 2, top - 5, 0xFFFFFFFF);
        g.fill(left + W - 17, top - 8, left + W - 8, top - 4, 0xFF34C759);

        switch (app) {
            case HOME -> {
                g.pose().pushMatrix();
                g.pose().translate(left + W / 2f, top + 16);
                g.pose().scale(3f, 3f);
                g.centeredText(font, time, 0, 0, 0xFFFFFFFF);
                g.pose().popMatrix();
                g.centeredText(font, "Hallo " + minecraft.getUser().getName(), left + W / 2, top + 46, 0xCCFFFFFF);
            }
            case CHAT -> renderChat(g);
            case SNAKE -> renderSnake(g);
            case FLAPPY -> renderFlappy(g);
            case MINESWEEPER -> {
                String st = minesweeper.over ? "Boom! Verloren" : minesweeper.won ? "Gewonnen!" : "Rechtsklick = Flagge";
                g.centeredText(font, st, left + W / 2, top + 10, minesweeper.over ? 0xFFFF5252 : minesweeper.won ? 0xFF69F0AE : 0xFFFFFFFF);
            }
            case PONG -> renderPong(g);
            case SIMON -> {
                String st = simon.over ? "Falsch! Runde " + simon.seq.size() : simon.showing ? "Merken..." : "Nachmachen! (" + simon.seq.size() + ")";
                g.centeredText(font, st, left + W / 2, top + 16, simon.over ? 0xFFFF5252 : 0xFFFFFFFF);
            }
            case TTT -> {
                int w = ttt.winner();
                String sTxt = w == 1 ? "Du gewinnst!" : w == 2 ? "Computer gewinnt" : ttt.full() ? "Unentschieden" : "Du bist X";
                g.centeredText(font, sTxt, left + W / 2, top + 16, w == 1 ? 0xFF69F0AE : w == 2 ? 0xFFFF5252 : 0xFFFFFFFF);
            }
            case MAP -> renderMap(g);
            case VIEW -> renderPhoto(g);
            case G2048 -> render2048(g);
            case MEMORY -> g.centeredText(font, "Züge: " + memory.moves, left + W / 2, top + 14, 0xFFFFFFFF);
            case NOTES -> {
                g.centeredText(font, "Notizen", left + W / 2, top + 5, 0xFFFFFFFF);
                for (int i = 0; i < notes.size() && i < 10; i++) {
                    g.fill(left + 4, top + 40 + i * 16, left + W - 20, top + 53 + i * 16, 0x88000000);
                    g.text(font, font.plainSubstrByWidth(notes.get(i), W - 30), left + 7, top + 43 + i * 16, 0xFFFFFFFF);
                }
            }
            case CALC -> {
                rounded(g, left + 12, top + 12, W - 24, 40, 0xAA0E131A);
                if (!calcOp.isEmpty()) {
                    String hist = formatCalc(calcAcc) + " " + calcOp;
                    g.text(font, hist, left + W - 18 - font.width(hist), top + 17, 0xFFAAAAAA);
                }
                String shown = font.plainSubstrByWidth(calcDisplay, W - 36);
                g.text(font, shown, left + W - 18 - font.width(shown), top + 34, 0xFFFFFFFF);
            }
            case GALLERY -> renderPhoto(g);
            case SETTINGS -> {
                g.text(font, "Chat-Server (URL)", left + 12, top + 73, 0xFFFFFFFF);
                g.text(font, "Code (optional)", left + 12, top + 102, 0xFFFFFFFF);
                g.centeredText(font, HandyMod.chat.status, left + W / 2, top + 153, 0xFFAAAAAA);
                g.text(font, "Eigener Hintergrund:", left + 12, top + 168, 0xFFAAAAAA);
                g.text(font, "config/handymod/", left + 12, top + 178, 0xFFAAAAAA);
                g.text(font, "hintergrund.png", left + 12, top + 188, 0xFFAAAAAA);
            }
            default -> {}
        }

        int[] simonBase = {0x99C62828, 0x992E7D32, 0x991565C0, 0x99F9A825};
        int[] simonLit = {0xFFFF5252, 0xFF69F0AE, 0xFF448AFF, 0xFFFFFF00};
        int[] mineNumColors = {0xFFFFFFFF, 0xFF42A5F5, 0xFF66BB6A, 0xFFEF5350, 0xFFAB47BC, 0xFFFFA726, 0xFF26C6DA, 0xFFEC407A, 0xFFBDBDBD};

        int buttonIdx = 0;
        for (Button b : buttons) {
            boolean hover = !isMapCameraActive() && pmx >= b.x && pmx < b.x + b.w && pmy >= b.y && pmy < b.y + b.h;
            if (b.icon >= 0) {
                int lift = hover ? 2 : 0;
                rounded(g, b.x, b.y - lift, b.w, b.h, ICON_COLORS[b.icon]);
                g.fill(b.x + 3, b.y + 1 - lift, b.x + b.w - 3, b.y + 3 - lift, 0x55FFFFFF);
                for (int row = 0; row < 9; row++)
                    for (int col = 0; col < 9; col++)
                        if (ICONS[b.icon][row].charAt(col) == '#')
                            g.fill(b.x + 3 + col * 3, b.y + 3 - lift + row * 3, b.x + 6 + col * 3, b.y + 6 - lift + row * 3, 0xFFFFFFFF);
                g.centeredText(font, b.label, b.x + b.w / 2, b.y + b.h + 4, 0xFFFFFFFF);
            } else {
                int col = hover ? 0xCC6C7BE0 : 0x88000000;
                int textColor = 0xFFFFFFFF;

                if (app == App.SIMON && buttonIdx >= 1 && buttonIdx <= 4) {
                    int pad = buttonIdx - 1;
                    boolean isLit = simon.lit == pad;
                    col = isLit ? simonLit[pad] : simonBase[pad];
                    rounded(g, b.x, b.y, b.w, b.h, col);
                    if (isLit) g.fill(b.x + 6, b.y + 4, b.x + b.w - 6, b.y + 10, 0x88FFFFFF);
                    g.centeredText(font, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, textColor);
                    buttonIdx++;
                    continue;
                }

                if (app == App.TTT && buttonIdx >= 1 && buttonIdx <= 9) {
                    int val = ttt.f[buttonIdx - 1];
                    col = val == 1 ? 0xAA1E88E5 : val == 2 ? 0xAAE53935 : (hover ? 0xAA5C6BC0 : 0x77000000);
                } else if (app == App.MEMORY && buttonIdx >= 1 && buttonIdx <= 16) {
                    int idx = buttonIdx - 1;
                    if (memory.found[idx]) col = 0xAA2E7D32;
                    else if (memory.open(idx)) col = 0xAA3949AB;
                    else col = hover ? 0xAA546E7A : 0x881C2430;
                } else if (app == App.MINESWEEPER && buttonIdx >= 1 && buttonIdx <= Games.Minesweeper.W * Games.Minesweeper.H) {
                    int idx = buttonIdx - 1;
                    if (minesweeper.open[idx]) {
                        if (minesweeper.mine[idx]) {
                            col = 0xFFD32F2F;
                        } else {
                            col = 0x55FFFFFF;
                            int n = minesweeper.adj[idx];
                            if (n > 0 && n < mineNumColors.length) textColor = mineNumColors[n];
                        }
                    } else if (minesweeper.flag[idx]) {
                        col = 0xAAEF6C00;
                        textColor = 0xFFFFEB3B;
                    } else {
                        col = hover ? 0xCC5C6BC0 : 0xAA263238;
                    }
                } else if (app == App.GAMES && buttonIdx >= 1) {
                    int[] gameColors = {0xAA2E7D32, 0xAA1565C0, 0xAAEF6C00, 0xFF6A1B9A, 0xFF00838F, 0xFF37474F, 0xFFC62828, 0xFFAD1457};
                    col = gameColors[(buttonIdx - 1) % gameColors.length];
                    if (hover) col = (col & 0x00FFFFFF) | 0xEE000000;
                } else if (app == App.CALC && buttonIdx >= 1) {
                    String lbl = b.label;
                    if (lbl.equals("=")) col = hover ? 0xFF43A047 : 0xCC2E7D32;
                    else if (lbl.equals("C") || lbl.equals("⌫")) col = hover ? 0xFFE53935 : 0xAAC62828;
                    else if ("+-*/%±".contains(lbl)) col = hover ? 0xFFFB8C00 : 0xAAEF6C00;
                    else col = hover ? 0xCC546E7A : 0x99263238;
                }

                rounded(g, b.x, b.y, b.w, b.h, col);
                g.centeredText(font, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, textColor);
            }
            buttonIdx++;
        }

        if (app == App.MAP && HandyMod.config.mapAction) {
            String hint = mapCursorUnlocked ? "[H] Kamera steuern" : "[H] Mauszeiger";
            g.centeredText(font, hint, left + W / 2, top - 25, 0xEEFFFF55);
        }

        super.extractRenderState(g, pmx, pmy, delta);
        g.pose().popMatrix();
    }

    private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w < 8 || h < 8) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        int[] inset = {4, 2, 1, 1};
        for (int i = 0; i < 4; i++) {
            g.fill(x + inset[i], y + i, x + w - inset[i], y + i + 1, color);
            g.fill(x + inset[i], y + h - 1 - i, x + w - inset[i], y + h - i, color);
        }
        g.fill(x, y + 4, x + w, y + h - 4, color);
    }

    private void renderChat(GuiGraphicsExtractor g) {
        g.centeredText(font, HandyMod.chat.status, left + W / 2, top + 4, 0xFFAAAAAA);
        g.fill(left + 4, top + 31, left + W - 4, top + H - 40, 0x99000000);
        int y = top + H - 50;
        photoLinks.clear();
        List<ChatClient.Msg> list = HandyMod.chat.messages;
        for (int i = list.size() - 1; i >= 0 && y > top + 32; i--) {
            ChatClient.Msg m = list.get(i);
            String prefix = m.to().isEmpty() ? m.from() : m.from() + " -> " + m.to();
            var lines = font.split(Component.literal(prefix + ": " + m.text()), W - 14);
            for (int j = lines.size() - 1; j >= 0 && y > top + 32; j--, y -= 10) {
                if (m.photo() > 0) photoLinks.add(new int[]{y, m.photo()});
                g.text(font, lines.get(j), left + 7, y, m.photo() > 0 ? 0xFF80D8FF : m.to().isEmpty() ? 0xFFFFFFFF : 0xFFFFD54F);
            }
        }
    }

    private void render2048(GuiGraphicsExtractor g) {
        g.centeredText(font, "Punkte: " + g2048.score + (g2048.over() ? " - Ende" : ""), left + W / 2, top + 8, 0xFFFFFFFF);
        g.centeredText(font, "WASD / Pfeile", left + W / 2, top + 20, 0xAAFFFFFF);
        rounded(g, left + 8, top + 30, 144, 144, 0xAA1E1E24);
        int[] tileColors = {
                0x553A3A44, 0xFFEEE4DA, 0xFFEDE0C8, 0xFFF2B179, 0xFFF59563, 0xFFF67C5F,
                0xFFF65E3B, 0xFFEDCF72, 0xFFEDCC61, 0xFFEDC850, 0xFFEDC53F, 0xFFEDC22E
        };
        for (int i = 0; i < 16; i++) {
            int x = left + 12 + (i % 4) * 35, y = top + 34 + (i / 4) * 35, v = g2048.f[i];
            int idx = v == 0 ? 0 : Math.min(tileColors.length - 1, Integer.numberOfTrailingZeros(v));
            rounded(g, x, y, 32, 32, tileColors[idx]);
            if (v > 0) {
                int txtCol = v <= 4 ? 0xFF333333 : 0xFFFFFFFF;
                g.centeredText(font, String.valueOf(v), x + 16, y + 12, txtCol);
            }
        }
    }

    private void renderSnake(GuiGraphicsExtractor g) {
        int s = 10, ox = left + (W - Games.Snake.W * s) / 2, oy = top + 22;
        g.text(font, "Punkte: " + snake.score + (snake.over ? " - Ende" : ""), left + 6, top + 6, 0xFFFFFFFF);

        g.fill(ox - 2, oy - 2, ox + Games.Snake.W * s + 2, oy + Games.Snake.H * s + 2, 0xFF2E3B2E);
        for (int gx = 0; gx < Games.Snake.W; gx++) {
            for (int gy = 0; gy < Games.Snake.H; gy++) {
                int tile = ((gx + gy) % 2 == 0) ? 0xFF161D16 : 0xFF1B241B;
                g.fill(ox + gx * s, oy + gy * s, ox + (gx + 1) * s, oy + (gy + 1) * s, tile);
            }
        }

        int fx = ox + snake.food[0] * s, fy = oy + snake.food[1] * s;
        g.fill(fx + 2, fy + 2, fx + s - 2, fy + s - 1, 0xFFE53935);
        g.fill(fx + 1, fy + 3, fx + s - 1, fy + s - 2, 0xFFE53935);
        g.fill(fx + 4, fy, fx + 6, fy + 2, 0xFF81C784);
        g.fill(fx + 3, fy + 3, fx + 5, fy + 5, 0x88FFFFFF);

        boolean isHead = true;
        for (int[] p : snake.body) {
            int bx = ox + p[0] * s, by = oy + p[1] * s;
            int col = isHead ? 0xFF81C784 : 0xFF43A047;
            g.fill(bx + 1, by + 1, bx + s - 1, by + s - 1, col);
            if (isHead) {
                g.fill(bx + 2, by + 2, bx + 4, by + 4, 0xFF111111);
                g.fill(bx + 6, by + 2, bx + 8, by + 4, 0xFF111111);
                isHead = false;
            }
        }
    }

    private void renderFlappy(GuiGraphicsExtractor g) {
        int ox = left + 10, oy = top + 24;
        
g.text(font, "Punkte: " + flappy.score + (flappy.over ? " - Ende" : ""), left + 6, top + 6, 0xFFFFFFFF);
g.fillGradient(ox, oy, ox + Games.Flappy.W, oy + Games.Flappy.H - 10, 0xFF29B6F6, 0xFFB3E5FC);
g.fill(ox, oy + Games.Flappy.H - 10, ox + Games.Flappy.W, oy + Games.Flappy.H - 7, 0xFF7CB342);
g.fill(ox, oy + Games.Flappy.H - 7, ox + Games.Flappy.W, oy + Games.Flappy.H, 0xFFD7CCC8);

for (int[] p : flappy.pipes) {
    int px1 = Math.max(0, p[0]), px2 = Math.min(Games.Flappy.W, p[0] + 18);
    if (px2 > px1) {
        int topH = Math.max(0, p[1] - 24);
        int botY = Math.min(Games.Flappy.H - 10, p[1] + 24);
        if (topH > 0) {
            g.fill(ox + px1, oy, ox + px2, oy + topH, 0xFF43A047);
            g.fill(ox + px1, oy + Math.max(0, topH - 5), ox + px2, oy + topH, 0xFF2E7D32);
        }
        if (botY < Games.Flappy.H - 10) {
            g.fill(ox + px1, oy + botY, ox + px2, oy + Games.Flappy.H - 10, 0xFF43A047);
            g.fill(ox + px1, oy + botY, ox + px2, oy + Math.min(Games.Flappy.H - 10, botY + 5), 0xFF2E7D32);
        }
    }
}

int by = (int) flappy.birdY;
g.fill(ox + 24, oy + by + 1, ox + 34, oy + by + 9, 0xFFFFCA28);
g.fill(ox + 25, oy + by, ox + 33, oy + by + 10, 0xFFFFCA28);
g.fill(ox + 25, oy + by + 4, ox + 29, oy + by + 7, 0xFFFFF59D);
g.fill(ox + 30, oy + by + 2, ox + 32, oy + by + 4, 0xFFFFFFFF);
g.fill(ox + 31, oy + by + 2, ox + 32, oy + by + 3, 0xFF111111);
g.fill(ox + 34, oy + by + 4, ox + 36, oy + by + 6, 0xFFFF7043);
}
private void renderPong(GuiGraphicsExtractor g) {
int ox = left + 10, oy = top + 24;
String title = pong.over ? (pong.s1 >= 5 ? "Du gewinnst!" : "KI gewinnt!") : (pong.s1 + " : " + pong.s2);
g.text(font, title, left + 6, top + 6, pong.over ? (pong.s1 >= 5 ? 0xFF69F0AE : 0xFFFF5252) : 0xFFFFFFFF);
g.fill(ox - 1, oy - 1, ox + Games.Pong.W + 1, oy + Games.Pong.H + 1, 0xFF37474F);
g.fill(ox, oy, ox + Games.Pong.W, oy + Games.Pong.H, 0xFF0E131A);
for (int y = 4; y < Games.Pong.H - 4; y += 10) {
    g.fill(ox + Games.Pong.W / 2 - 1, oy + y, ox + Games.Pong.W / 2 + 1, oy + y + 5, 0x44FFFFFF);
}

int p1 = (int) pong.p1Y, p2 = (int) pong.p2Y;
g.fill(ox + 8, oy + p1, ox + 12, oy + p1 + Games.Pong.PAD_H, 0xFF29B6F6);
g.fill(ox + 8, oy + p1, ox + 9, oy + p1 + Games.Pong.PAD_H, 0xFF81D4FA);

g.fill(ox + Games.Pong.W - 12, oy + p2, ox + Games.Pong.W - 8, oy + p2 + Games.Pong.PAD_H, 0xFFEF5350);
g.fill(ox + Games.Pong.W - 9, oy + p2, ox + Games.Pong.W - 8, oy + p2 + Games.Pong.PAD_H, 0xFFFFCDD2);

int bx = (int) pong.bx, by = (int) pong.by;
g.fill(ox + bx + 1, oy + by, ox + bx + 5, oy + by + 6, 0xFFFFFFFF);
g.fill(ox + bx, oy + by + 1, ox + bx + 6, oy + by + 5, 0xFFFFFFFF);
}
private void scanMap() {
var level = minecraft.level;
var player = minecraft.player;
if (level == null || player == null) return;
BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
int step = ZOOMS[zoom];
boolean cave = HandyMod.config.caveMap || mapY != null;
for (int ix = 0; ix < 36; ix++) for (int iz = 0; iz < 36; iz++) {
int x = centerX() + (ix - 18) * step, z = centerZ() + (iz - 18) * step;
int color = 0xFF000000;
if (level.hasChunk(x >> 4, z >> 4)) {
int start = mapY != null ? mapY : cave ? player.getBlockY() + 1
: level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
int end = Math.max(level.getMinY(), start - (cave ? 24 : 32));
int bestOreCol = 0;
int bestOrePrio = 0;
int surfaceCol = 0;
        for (int y = start; y >= end; y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            Block blk = state.getBlock();
            int oreCol = oreColor(blk);
            if (oreCol != 0) {
                int prio = orePriority(blk);
                if (prio > bestOrePrio) {
                    bestOrePrio = prio;
                    bestOreCol = oreCol;
                }
            } else if (surfaceCol == 0) {
                MapColor mc = state.getMapColor(level, pos);
                if (mc != MapColor.NONE) {
                    double shade = !cave ? 1.0 : y >= start ? 0.35 : Math.max(0.3, 1.0 - (start - 2 - y) * 0.06);
                    shade = Math.min(1.0, shade);
                    int r = (int) (((mc.col >> 16) & 255) * shade);
                    int gr = (int) (((mc.col >> 8) & 255) * shade);
                    int b = (int) ((mc.col & 255) * shade);
                    surfaceCol = 0xFF000000 | r << 16 | gr << 8 | b;
                }
            }
        }
        color = bestOreCol != 0 ? bestOreCol : (surfaceCol != 0 ? surfaceCol : 0xFF000000);
    }
    mapPixels[ix + iz * 36] = color;
}
}
private int centerX() { return minecraft.player.getBlockX() + (int) Math.floor(panX); }
private int centerZ() { return minecraft.player.getBlockZ() + (int) Math.floor(panZ); }
private void changeY(int delta) {
if (minecraft.level == null || minecraft.player == null) return;
int y = (mapY == null ? minecraft.player.getBlockY() + 1 : mapY) + delta;
mapY = Math.max(minecraft.level.getMinY(), Math.min(319, y));
open(App.MAP);
}
private boolean overMap(double x, double y) {
return x >= left + 8 && x < left + 152 && y >= top + 20 && y < top + 164;
}
private void startSearch() {
if (input == null || minecraft.player == null || minecraft.level == null) return;
query = input.getValue().trim();
setFocused(null);
hits.clear();
toSearch.clear();
Set<Block> found = new HashSet<>();
String q = query.toLowerCase(Locale.ROOT);
if (!q.isEmpty())
for (Block b : BuiltInRegistries.BLOCK)
if (BuiltInRegistries.BLOCK.getKey(b).getPath().contains(q.replace(' ', '_'))
|| b.getName().getString().toLowerCase(Locale.ROOT).contains(q)) found.add(b);
found.remove(Blocks.AIR);
wanted = found;
if (wanted.isEmpty()) return;
int px = minecraft.player.getBlockX() >> 4, pz = minecraft.player.getBlockZ() >> 4;
List<int[]> chunks = new ArrayList<>();
for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++)
if (minecraft.level.hasChunk(px + x, pz + z)) chunks.add(new int[]{px + x, pz + z, x * x + z * z});
chunks.sort(Comparator.comparingInt(c -> c[2]));
toSearch.addAll(chunks);
}
private void searchStep() {
var level = minecraft.level;
if (level == null) return;
for (int n = 0; n < 6 && !toSearch.isEmpty() && hits.size() < 3000; n++) {
int[] c = toSearch.poll();
if (!level.hasChunk(c[0], c[1])) continue;
var sections = level.getChunk(c[0], c[1]).getSections();
for (int i = 0; i < sections.length; i++) {
var sec = sections[i];
if (sec.hasOnlyAir() || !sec.maybeHas(st -> wanted.contains(st.getBlock()))) continue;
for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++)
if (hits.size() < 3000 && wanted.contains(sec.getBlockState(x, y, z).getBlock()))
hits.add(new BlockPos(c[0] * 16 + x, level.getMinY() + i * 16 + y, c[1] * 16 + z));
}
}
}
private void renderMap(GuiGraphicsExtractor g) {
var p = minecraft.player;
var level = minecraft.level;
if (p == null) return;
int ox = left + 8, oy = top + 20, step = ZOOMS[zoom];
for (int i = 0; i < mapPixels.length; i++) {
int x = ox + (i % 36) * 4, y = oy + (i / 36) * 4;
g.fill(x, y, x + 4, y + 4, mapPixels[i]);
}
int mark = MARKS[Math.floorMod(HandyMod.config.markColor, MARKS.length)];
BlockPos nearest = null;
for (BlockPos h : hits) {
if (nearest == null || h.distSqr(p.blockPosition()) < nearest.distSqr(p.blockPosition())) nearest = h;
int cx = Math.floorDiv(h.getX() - centerX(), step) + 18, cz = Math.floorDiv(h.getZ() - centerZ(), step) + 18;
if (cx >= 0 && cx < 36 && cz >= 0 && cz < 36) {
int hitCol = level != null ? oreColor(level.getBlockState(h).getBlock()) : 0;
g.fill(ox + cx * 4, oy + cz * 4, ox + cx * 4 + 4, oy + cz * 4 + 4, hitCol != 0 ? hitCol : mark);
}
}
int me = Math.floorDiv(p.getBlockX() - centerX(), step) + 18, mz = Math.floorDiv(p.getBlockZ() - centerZ(), step) + 18;
if (me >= 0 && me < 36 && mz >= 0 && mz < 36) {
g.fill(ox + me * 4 - 1, oy + mz * 4 - 1, ox + me * 4 + 5, oy + mz * 4 + 5, 0xFF000000);
g.fill(ox + me * 4, oy + mz * 4, ox + me * 4 + 4, oy + mz * 4 + 4, mark);
}
g.text(font, "X " + p.getBlockX() + " Y " + p.getBlockY() + " Z " + p.getBlockZ(), left + 6, top + 6, 0xFFFFFFFF);
g.text(font, "1:" + step, ox + 2, oy + 134, 0xFFFFFFFF);
if (!wanted.isEmpty()) {
g.text(font, hits.size() + " Treffer" + (toSearch.isEmpty() ? "" : " ..."), ox + 2, oy + 2, mark);
if (nearest != null)
g.text(font, "Nah: " + nearest.getX() + " " + nearest.getY() + " " + nearest.getZ(), ox + 2, oy + 12, mark);
} else if (!query.isEmpty()) {
g.text(font, "Kein Block so", ox + 2, oy + 2, mark);
}
}
@Override
public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
double px = toPhoneX(x);
double py = toPhoneY(y);
if (app == App.MAP && !isMapCameraActive() && overMap(px, py) && scrollY != 0) {
zoom = Math.max(0, Math.min(ZOOMS.length - 1, zoom + (scrollY > 0 ? -1 : 1)));
scanMap();
return true;
}
return super.mouseScrolled(px, py, scrollX, scrollY);
}
@Override
public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
double px = toPhoneX(event.x());
double py = toPhoneY(event.y());
float s = getScale();
if (app == App.MAP && !isMapCameraActive() && overMap(px, py) && minecraft.player != null) {
panX = Math.max(-512, Math.min(512, panX - (dx / s) / 4 * ZOOMS[zoom]));
panZ = Math.max(-512, Math.min(512, panZ - (dy / s) / 4 * ZOOMS[zoom]));
scanMap();
return true;
}
return super.mouseDragged(new MouseButtonEvent(px, py, event.buttonInfo()), dx / s, dy / s);
}
private static boolean isSupportedImage(Path p) {
if (!Files.isRegularFile(p)) return false;
String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
|| name.endsWith(".bmp") || name.endsWith(".gif") || name.endsWith(".webp");
}
private void loadPhotos() {
try {
Files.createDirectories(Config.PHOTOS);
List<Path> found = new ArrayList<>();
try (var s = Files.list(Config.PHOTOS)) {
s.filter(PhoneScreen::isSupportedImage).forEach(found::add);
}
if (Files.isDirectory(Config.DIR)) {
try (var s = Files.list(Config.DIR)) {
s.filter(p -> isSupportedImage(p) && !p.getFileName().toString().equalsIgnoreCase("senden.png"))
.forEach(found::add);
}
}
found.sort((a, b) -> {
try {
return Files.getLastModifiedTime(b).compareTo(Files.getLastModifiedTime(a));
} catch (Exception e) {
return b.getFileName().toString().compareTo(a.getFileName().toString());
}
});
photos = found;
} catch (Exception e) { photos = List.of(); }
showPhoto(photoIndex);
}
private void showPhoto(int i) {
release(photo);
photo = null;
if (photos.isEmpty()) return;
photoIndex = Math.floorMod(i, photos.size());
photo = loadImage(photos.get(photoIndex), "photo");
}
private void deletePhoto() {
if (photos.isEmpty()) return;
Path target = photos.get(photoIndex);
try { Files.deleteIfExists(target); } catch (Exception e) { return; }
if (target.equals(WALLPAPER)) {
release(wallpaper);
wallpaper = null;
if (HandyMod.config.background == 5) {
HandyMod.config.background = 0;
HandyMod.config.save();
}
}
loadPhotos();
}
private void renderPhoto(GuiGraphicsExtractor g) {
if (photo == null) {
g.centeredText(font, "Kein Foto", left + W / 2, top + 90, 0xFFFFFFFF);
return;
}
float scale = Math.min((W - 8f) / photo.w, 150f / photo.h);
int w = (int) (photo.w * scale), h = (int) (photo.h * scale);
if (app == App.GALLERY) g.centeredText(font, (photoIndex + 1) + " / " + photos.size(), left + W / 2, top + 6, 0xFFFFFFFF);
g.blit(RenderPipelines.GUI_TEXTURED, photo.id, left + (W - w) / 2, top + 22, 0, 0, w, h, photo.w, photo.h, photo.w, photo.h);
}
private static NativeImage readAnyImage(Path file) {
if (file == null || !Files.exists(file)) return null;
try (InputStream in = Files.newInputStream(file)) {
return NativeImage.read(in);
} catch (Exception ignored) {
try {
BufferedImage bi = ImageIO.read(file.toFile());
if (bi == null) return null;
ByteArrayOutputStream baos = new ByteArrayOutputStream();
ImageIO.write(bi, "png", baos);
return NativeImage.read(new ByteArrayInputStream(baos.toByteArray()));
} catch (Exception e) {
System.err.println("HandyMod: Bild konvertieren " + e);
return null;
}
}
}
private Image loadImage(Path file, String key) {
NativeImage img = readAnyImage(file);
if (img == null) return null;
try {
Identifier id = Identifier.fromNamespaceAndPath("handymod", key);
minecraft.getTextureManager().register(id, new DynamicTexture(() -> "handymod " + key, img));
return new Image(id, img.getWidth(), img.getHeight());
} catch (Exception e) {
img.close();
System.err.println("HandyMod: Bild " + e);
return null;
}
}
private void release(Image img) {
if (img != null) minecraft.getTextureManager().release(img.id);
}
@Override
public void removed() {
if (virtualCursorLocked && minecraft != null && minecraft.getWindow() != null) {
GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
virtualCursorLocked = false;
}
releaseMovement();
release(photo);
release(wallpaper);
photo = null;
wallpaper = null;
}
@Override
public boolean isPauseScreen() { return false; }
}
