package de.handymod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.material.MapColor;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {
    private enum App { HOME, CHAT, GAMES, SNAKE, TTT, MAP, CAMERA, GALLERY, SETTINGS, NOTES, G2048, MEMORY, VIEW, SHOP, CALC, FLIER, BREAKOUT, MINES, FOUR, POINTS, STORE, EXTRA }

    private static final int W = 160, H = 230;
    private static final int[][] COLORS = {
            {0xFF3A2D7D, 0xFF0E1030}, {0xFF12807A, 0xFF07222E}, {0xFFB0396F, 0xFF2A0F3D},
            {0xFF4A4F5C, 0xFF121317}, {0xFFE0762F, 0xFF4A1530}};
    private static final int[] ICON_COLORS = {0xFF34C759, 0xFF8E5CF7, 0xFF2D9CDB, 0xFFFF9F0A, 0xFFE84C88, 0xFF7D8491, 0xFFD9B310, 0xFFFF6B35, 0xFF4B5563,
            0xFF1D6FF2, 0xFF22223B, 0xFFB91C5C, 0xFF7C2D12, 0xFF334155, 0xFF0F766E, 0xFFA16207,
            0xFFE6A100, 0xFF2563EB, 0xFF64748B, 0xFF92400E, 0xFF15803D};
    // Eigene 9x9-Pixelsymbole: Chat, Spiele, Karte, Kamera, Galerie, Optionen, Notizen, Shop, Rechner
    private static final String[][] ICONS = {
            {".#######.", "#########", "##.#.#.##", "#########", "#########", ".#######.", "..##.....", ".##......", "........."},
            {".........", ".#######.", "##.######", "#...##.##", "##.###.##", "#########", "###...###", "##.....##", "........."},
            {"..#####..", ".##...##.", ".#.....#.", ".##...##.", "..##.##..", "...###...", "....#....", ".........", "..#####.."},
            {".........", "...###...", "#########", "###...###", "##..#..##", "##.###.##", "##..#..##", "###...###", "#########"},
            {"#########", "#.......#", "#....##.#", "#....##.#", "#..#....#", "#.###..##", "######.##", "#########", "........."},
            {"....#....", ".#.###.#.", "..#####..", ".##...##.", "###...###", ".##...##.", "..#####..", ".#.###.#.", "....#...."},
            {".#######.", ".#.....#.", ".#.###.#.", ".#.....#.", ".#.###.#.", ".#.....#.", ".#.##..#.", ".#.....#.", ".#######."},
            {"...###...", "..#...#..", "#########", "#########", "##.###.##", "#########", "#########", "#########", ".#######."},
            {"#########", "#.......#", "#########", ".........", "##.##.##.", "##.##.##.", ".........", "##.##.##.", "##.##.##."},
            {"....#....", "....#....", "....#....", "..#####..", "...###...", "....#....", "#.......#", "#.......#", "#########"},
            {"..#####..", ".#..#..#.", "#...#...#", "#...#...#", "#...###.#", "#.......#", "#.......#", ".#.....#.", "..#####.."},
            {"#########", "#.......#", "#.#...#.#", "#.......#", "#...#...#", "#.......#", "#.#...#.#", "#.......#", "#########"},
            {"#########", "#.......#", "#.#####.#", "#.#...#.#", "#.#...#.#", "#.#...#.#", "#.#####.#", "#.......#", "#########"},
            {"..#####..", ".........", "....##...", "....##...", ".........", ".........", ".........", "..#####..", "........."},
            {"####.####", "####.####", "####.####", "####.####", ".........", "####.####", "####.####", "####.####", "####.####"},
            {"..#####..", ".#.....#.", "#..###..#", "#..###..#", "#..###..#", ".#.....#.", "..#.#.#..", "..#####..", "...###..."},
            {"#########", ".#.....#.", "..#...#..", "..#####..", "..#...#..", "..#.#.#..", "..#...#..", "..#...#..", "..#####.."},
            {"....#....", "...#.#...", "....#....", ".........", "...##....", "....#....", "....#....", "....#....", "...###..."},
            {"##.....##", "###...###", "#########", "..#####..", "..#####..", "..#####..", "..#####..", "..#####..", "..#####.."},
            {"######...", "######...", "...##....", "...##....", "...##....", "...##....", "...##....", "...##....", "...##...."},
            {"#########", "#.......#", "#########", "#..###..#", "#.......#", "#########", "#..###..#", "#.......#", "#########"}};

    private record Button(int x, int y, int w, int h, String label, int icon, Runnable action) {}
    record Image(Identifier id, int w, int h) {}

    private float scale = 1f;
    private Screen parent;                 // Inventar, wenn das Handy dort offen ist
    private int homePage, storePage, pressSlot = -1;
    private double pressX, pressY, dragX, dragY, grabX, grabY;
    private boolean moving, movingPhone;
    private MiniApps.MiniApp extra;
    private final List<Button> buttons = new ArrayList<>();
    private App app = App.HOME;
    private int left, top, ticks, photoIndex;
    private EditBox input, codeInput;
    private String chatTo = "";          // leer = alle
    private Games.Snake snake;
    private Games.TicTacToe ttt;
    private Image wallpaper, photo;
    private List<Path> photos = List.of();
    private Games2.Flier flier;
    private Games2.Breakout breakout;
    private Games2.Mines mines;
    private Games2.Four four;
    private int pointPage;
    private String sum = "", result = "";
    private long lastTick;
    private int lastMouseX = -1;
    private double flierPrevY, ballPrevX, ballPrevY;
    private String sellConfirm;
    private record Product(String name, String search, Item item) {}
    private static final List<Product> PRODUCTS = List.of(
            new Product("Elytra", "elytra", Items.ELYTRA), new Product("Totem", "totem", Items.TOTEM_OF_UNDYING),
            new Product("Netherit", "netherite", Items.NETHERITE_INGOT), new Product("Goldapfel", "golden apple", Items.GOLDEN_APPLE),
            new Product("Shulker", "shulker", Items.SHULKER_BOX),
            
            new Product("Diamant", "diamond", Items.DIAMOND), new Product("Enderperle", "ender pearl", Items.ENDER_PEARL));     // Preis, der noch bestaetigt werden muss
    private final int[] mapPixels = new int[36 * 36];
    private static final int[] MARKS = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF76FF03, 0xFFD500F9, 0xFFFFFFFF};
    private static final String[] MARK_NAMES = {"Rot", "Gelb", "Blau", "Grün", "Lila", "Weiß"};
    private static final int[] ZOOMS = {1, 2, 4, 8, 16, 32};      // Bloecke pro Kartenfeld
    private int zoom = 1;
    private double panX, panZ;
    private Integer mapY;                                      // null = Hoehe des Spielers
    private String query = "";
    private final Deque<int[]> toSearch = new ArrayDeque<>();  // Chunks, die noch dran sind
    private final List<BlockPos> hits = new ArrayList<>();
    private Set<Block> wanted = Set.of();
    private final Set<KeyMapping> held = new HashSet<>();
    private Games.Game2048 g2048;
    private Games.Memory memory;
    private List<String> notes = new ArrayList<>();
    private final List<int[]> photoLinks = new ArrayList<>();   // {y, fotoId}
    private Path viewFile;
    private static final Path NOTES = Config.DIR.resolve("notizen.txt");
    private static final Path WALLPAPER = Config.DIR.resolve("hintergrund.png");

    public PhoneScreen() {
        super(Component.literal("Handy"));
        HandyMod.config.layout = Apps.normalize(HandyMod.config.layout);
        homePage = Math.floorMod(HandyMod.config.homePage, HandyMod.config.layout.length / Apps.PER_PAGE);
    }

    /** Aus dem Inventar geoeffnet: gleiche Stelle, alle Funktionen. appId < 0 = Startseite. */
    PhoneScreen(Screen inventory, int appId) {
        this();
        parent = inventory;
        startApp = appId;
    }

    private int startApp = -1;

    @Override
    protected void init() {
        scale = Math.max(0.3f, Math.min(HandyMod.config.phoneScale / 100f,
                Math.min(width / (W + 26f), height / (H + 26f))));
        int vw = (int) (width / scale), vh = (int) (height / scale);
        left = switch (HandyMod.config.phonePos) {
            case 0 -> 12;
            case 2 -> vw - W - 14;
            default -> (vw - W) / 2;
        };
        top = (vh - H) / 2 + 4;
        if (parent != null) {                  // Position und Groesse wie im Inventar
            scale = InventoryPhone.factor(height);
            left = (int) (InventoryPhone.x(width, scale) / scale) + 7;
            top = (int) (InventoryPhone.y(height, scale) / scale) + 15;
        }
        if (wallpaper == null) wallpaper = loadImage(minecraft, WALLPAPER, "wallpaper");
        if (startApp >= 0) {
            int id = startApp;
            startApp = -1;
            openApp(id);
        } else open(app);
    }

    private void openApp(int id) {
        switch (id) {
            case 0 -> open(App.CHAT);
            case 1 -> open(App.GAMES);
            case 2 -> open(App.MAP);
            case 3 -> open(App.CAMERA);
            case 4 -> open(App.GALLERY);
            case 5 -> open(App.SETTINGS);
            case 6 -> open(App.NOTES);
            case 7 -> open(App.SHOP);
            case 8 -> open(App.CALC);
            case 9 -> { storePage = 0; open(App.STORE); }
            default -> { extra = MiniApps.get(id); open(App.EXTRA); }
        }
    }

    /** Beim Ziehen alles mitschieben, ohne die App neu zu laden. */
    private void followMouse() {
        int newLeft = (int) (InventoryPhone.x(width, scale) / scale) + 7;
        int newTop = (int) (InventoryPhone.y(height, scale) / scale) + 15;
        int mx = newLeft - left, my = newTop - top;
        left = newLeft;
        top = newTop;
        buttons.replaceAll(b -> new Button(b.x + mx, b.y + my, b.w, b.h, b.label, b.icon, b.action));
        for (EditBox box : new EditBox[]{input, codeInput})
            if (box != null) box.setPosition(box.getX() + mx, box.getY() + my);
        photoLinks.clear();
    }

    private void closePhone() {
        if (parent != null && minecraft.player != null) {
            parent = null;
            minecraft.player.closeContainer();
        }
    }

    @Override
    public void onClose() {
        if (parent != null) minecraft.setScreen(parent);
        else super.onClose();
    }

    private void open(App next) {
        app = next;
        clearWidgets();
        input = null;
        codeInput = null;
        buttons.clear();
        if (app != App.HOME) button(45, H - 16, W - 90, 12, "Home", () -> open(App.HOME));
        switch (app) {
            case HOME -> {}
            case CHAT -> {
                input = box(4, H - 36, W - 40, 200, "");
                button(W - 34, H - 36, 30, 14, "OK", this::sendChat);
                button(4, 16, W - 8, 12, "An: " + (chatTo.isEmpty() ? "alle" : chatTo), this::nextRecipient);
            }
            case GAMES -> {
                String[] games = {"Snake", "Flieger", "Blöcke", "Minen", "4 gewinnt", "2048", "Memory", "XOX", "Pong", "Farben", "Lichter"};
                Runnable[] start = {
                        () -> { snake = new Games.Snake(); open(App.SNAKE); },
                        () -> { flier = new Games2.Flier(); flierPrevY = flier.y; open(App.FLIER); },
                        () -> { breakout = new Games2.Breakout(); breakout.step(); ballPrevX = breakout.bx; ballPrevY = breakout.by; open(App.BREAKOUT); },
                        () -> { mines = new Games2.Mines(); open(App.MINES); },
                        () -> { four = new Games2.Four(); open(App.FOUR); },
                        () -> { g2048 = new Games.Game2048(); open(App.G2048); },
                        () -> { memory = new Games.Memory(); open(App.MEMORY); },
                        () -> { ttt = new Games.TicTacToe(); open(App.TTT); },
                        () -> openApp(13), () -> openApp(14), () -> openApp(15)};
                for (int i = 0; i < games.length; i++)
                    button(4 + (i % 3) * 51, 22 + (i / 3) * 46, 49, 40, games[i], start[i]);
            }
            case FLIER -> button(W - 34, 4, 30, 12, "Neu", () -> { flier = new Games2.Flier(); flierPrevY = flier.y; });
            case BREAKOUT -> button(W - 34, 4, 30, 12, "Neu", () -> { breakout = new Games2.Breakout(); });
            case MINES -> button(W - 34, 4, 30, 12, "Neu", () -> { mines = new Games2.Mines(); });
            case FOUR -> button(W - 34, 4, 30, 12, "Neu", () -> { four = new Games2.Four(); });
            case CALC -> {
                String[] keys = {"C", "(", ")", "/", "7", "8", "9", "*", "4", "5", "6", "-", "1", "2", "3", "+", "0", ",", "<", "="};
                for (int i = 0; i < keys.length; i++) {
                    String k = keys[i];
                    button(5 + (i % 4) * 38, 60 + (i / 4) * 30, 35, 27, k, () -> calcKey(k));
                }
            }
            case G2048 -> button(30, 180, W - 60, 16, "Neues Spiel", () -> g2048 = new Games.Game2048());
            case MEMORY -> {
                String[] signs = {"A", "B", "C", "D", "E", "F", "G", "H"};
                for (int i = 0; i < 16; i++) {
                    int c = i;
                    button(12 + (i % 4) * 35, 34 + (i / 4) * 35, 32, 32, memory.open(i) ? signs[memory.card[i]] : "?",
                            () -> { memory.pick(c); open(App.MEMORY); });
                }
                button(30, 182, W - 60, 16, "Neues Spiel", () -> { memory = new Games.Memory(); open(App.MEMORY); });
            }
            case NOTES -> {
                loadNotes();
                if (minecraft.hasSingleplayerServer()) button(20, 201, W - 40, 11, "Seed als Notiz", this::saveSeed);
                input = box(4, 18, W - 40, 26, "");
                button(W - 34, 18, 30, 14, "+", this::addNote);
                for (int i = 0; i < notes.size() && i < 10; i++) {
                    int n = i;
                    button(W - 18, 40 + i * 16, 14, 13, "x", () -> { notes.remove(n); saveNotes(); open(App.NOTES); });
                }
            }
            case SHOP -> {
                if (!onDonut()) break;
                input = box(4, 18, W - 50, 40, "");
                button(W - 44, 18, 40, 14, "Suchen", () -> search(input.getValue()));
                for (int i = 0; i < PRODUCTS.size(); i++) {
                    String term = PRODUCTS.get(i).search();
                    button(4 + (i % 4) * 39, 36 + (i / 4) * 30, 35, 27, "", () -> search(term));
                }
                button(4, 98, W - 8, 15, "Alle Angebote", () -> command("ah"));
                codeInput = box(4, 146, W - 8, 12, "");
                button(4, 164, W - 8, 15, sellConfirm == null ? "Item in der Hand verkaufen" : "Wirklich für " + sellConfirm + "?", this::sell);
            }
            case POINTS -> {
                input = box(4, 18, W - 40, 20, "");
                button(W - 34, 18, 30, 14, "+", this::addPoint);
                List<Waypoints.Point> list = herePoints(false);
                int pages = Math.max(1, (list.size() + 6) / 7);
                pointPage = Math.floorMod(pointPage, pages);
                for (int i = 0; i < 7 && pointPage * 7 + i < list.size(); i++) {
                    Waypoints.Point p = list.get(pointPage * 7 + i);
                    button(W - 18, 38 + i * 23, 14, 20, "x", () -> { Waypoints.remove(p); open(App.POINTS); });
                    if (canTeleport(p)) button(W - 40, 38 + i * 23, 20, 20, "TP", () -> teleport(p));
                }
                if (pages > 1) button(40, 199, W - 80, 12, "Seite " + (pointPage + 1) + "/" + pages, () -> { pointPage++; open(App.POINTS); });
            }
            case STORE -> {
                List<Integer> list = storeList();
                int pages = (list.size() + 6) / 7;
                storePage = Math.floorMod(storePage, pages);
                for (int i = 0; i < 7 && storePage * 7 + i < list.size(); i++) {
                    int id = list.get(storePage * 7 + i);
                    boolean has = Apps.installed(HandyMod.config.layout, id);
                    button(W - 56, 20 + i * 25, 52, 20, has ? "Löschen" : "Laden", () -> {
                        if (has) Apps.uninstall(HandyMod.config.layout, id);
                        else HandyMod.config.layout = Apps.install(HandyMod.config.layout, id);
                        HandyMod.config.save();
                        open(App.STORE);
                    });
                }
                button(40, 198, W - 80, 13, "Seite " + (storePage + 1) + "/" + pages, () -> { storePage++; open(App.STORE); });
            }
            case VIEW -> {
                release(photo);
                photo = loadImage(minecraft, viewFile, "photo");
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
                button(104, 149, 46, 13, "Punkte", () -> { pointPage = 0; open(App.POINTS); });
                // Blocksuche und freies Y-Level nur in eigenen Welten (auf Servern waere das X-Ray)
                if (minecraft.hasSingleplayerServer()) {
                    input = box(4, 183, W - 40, 40, query);
                    button(W - 34, 183, 30, 14, "Los", this::startSearch);
                    button(4, 199, 40, 13, "Y -", () -> changeY(-4));
                    button(46, 199, W - 92, 13, mapY == null ? "Y: auto" : "Y: " + mapY, () -> { mapY = null; open(App.MAP); });
                    button(W - 44, 199, 40, 13, "Y +", () -> changeY(4));
                }
                scanMap();
            }
            case CAMERA -> {
                button(30, 60, W - 60, 40, "Foto machen", () -> { closePhone(); HandyMod.takePhoto(minecraft, false); });
                button(30, 112, W - 60, 40, "Selfie", () -> { closePhone(); HandyMod.takePhoto(minecraft, true); });
            }
            case GALLERY -> {
                loadPhotos();
                button(4, H - 36, 40, 14, "<", () -> showPhoto(photoIndex - 1));
                button(W - 44, H - 36, 40, 14, ">", () -> showPhoto(photoIndex + 1));
                button(48, H - 36, W - 96, 14, "Löschen", this::deletePhoto);
                button(4, H - 54, 74, 14, "Senden", this::sendPhoto);
                button(82, H - 54, 74, 14, "Hintergrund", this::setWallpaper);
                button(W - 46, 3, 42, 12, "Ordner", () -> Util.getPlatform().openPath(Config.PHOTOS));
            }
            case SETTINGS -> {
                String[] positions = {"Links", "Mitte", "Rechts"};
                button(12, 4, W - 24, 14, "Laufen am Handy: " + (HandyMod.config.walk ? "AN" : "AUS"), () -> {
                    HandyMod.config.walk = !HandyMod.config.walk;
                    HandyMod.config.save();
                    releaseMovement();
                    open(App.SETTINGS);
                });
                button(12, 20, W - 24, 14, "Hintergrund: " + (HandyMod.config.background == 5 ? "eigenes Bild" : "Farbe " + (HandyMod.config.background + 1)), () -> {
                    HandyMod.config.background = (HandyMod.config.background + 1) % (wallpaper == null ? 5 : 6);
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                button(12, 36, W - 24, 14, "Position: " + positions[Math.floorMod(HandyMod.config.phonePos, 3)], () -> {
                    HandyMod.config.phonePos = Math.floorMod(HandyMod.config.phonePos + 1, 3);
                    HandyMod.config.save();
                    rebuildWidgets();                     // init() rechnet die Position neu
                });
                button(12, 52, W - 24, 14, "Im Inventar: " + (HandyMod.config.inventoryPhone ? "AN" : "AUS"), () -> {
                    HandyMod.config.inventoryPhone = !HandyMod.config.inventoryPhone;
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                input = box(12, 80, W - 24, 200, HandyMod.config.server);
                codeInput = box(12, 108, W - 24, 64, HandyMod.config.code);
                button(30, 126, W - 60, 14, "Verbinden", () -> {
                    HandyMod.config.server = input.getValue().trim();
                    HandyMod.config.code = codeInput.getValue();
                    HandyMod.config.save();
                    HandyMod.reconnect(minecraft);
                });
                button(12, 178, W - 24, 14, "Größe: " + HandyMod.config.phoneScale + "%", () -> {
                    int now = HandyMod.config.phoneScale;
                    HandyMod.config.phoneScale = now >= 130 ? 60 : now + 10;
                    HandyMod.config.save();
                    rebuildWidgets();
                });
                if (minecraft.hasSingleplayerServer())
                    button(12, 160, W - 24, 14, "Wegpunkt-TP: " + (HandyMod.config.waypointTp ? "AN" : "AUS"), () -> {
                        HandyMod.config.waypointTp = !HandyMod.config.waypointTp;
                        HandyMod.config.save();
                        open(App.SETTINGS);
                    });
            }
        }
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

    private void saveSeed() {
        var server = minecraft.getSingleplayerServer();
        if (server == null) return;
        String seed = String.valueOf(server.overworld().getSeed());
        minecraft.keyboardHandler.setClipboard(seed);
        loadNotes();
        String note = "Seed " + seed;
        if (!notes.contains(note)) {
            notes.add(0, note);
            saveNotes();
        }
        open(App.NOTES);
    }

    private void addNote() {
        if (input == null || input.getValue().isBlank()) return;
        if (notes.size() >= 10) return;
        notes.add(input.getValue().trim());
        saveNotes();
        open(App.NOTES);
    }

    private static void copy(Path from, Path to) {
        try { Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING); }
        catch (Exception e) { System.err.println("HandyMod: Kopieren " + e); }
    }

    private void setWallpaper() {
        if (photos.isEmpty()) return;
        try (NativeImage img = Pictures.load(photos.get(photoIndex))) {
            img.writeToFile(WALLPAPER);
        } catch (Exception e) {
            System.err.println("HandyMod: Hintergrund " + e);
            return;
        }
        release(wallpaper);
        wallpaper = loadImage(minecraft, WALLPAPER, "wallpaper");
        HandyMod.config.background = 5;
        HandyMod.config.save();
        open(App.HOME);
    }

    /** Foto verkleinern (Breite 320) und an den ausgewaehlten Empfaenger schicken. */
    private void sendPhoto() {
        if (photos.isEmpty()) return;
        Path file = photos.get(photoIndex);
        String to = chatTo;
        CompletableFuture.runAsync(() -> {
            try (NativeImage full = Pictures.load(file)) {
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

    private static boolean visible(int id) { return id != 7 || onDonut(); }

    private static boolean onDonut() {
        var server = Minecraft.getInstance().getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    /** Ein Klick = ein Befehl. Gekauft wird von Hand im Menue des Servers. */
    private void command(String cmd) {
        if (minecraft.player == null || !onDonut()) return;
        var connection = minecraft.player.connection;
        closePhone();
        minecraft.setScreen(null);
        connection.sendCommand(cmd);
    }

    private void search(String term) {
        String t = term.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
        // "sell ..." wuerde etwas verkaufen statt suchen
        if (!t.isEmpty() && !t.toLowerCase(Locale.ROOT).startsWith("sell")) command("ah " + t);
    }

    private void sell() {
        String price = codeInput.getValue().trim().toLowerCase(Locale.ROOT);
        if (!price.matches("[0-9]{1,12}([.][0-9]{1,3})?[kmb]?") || minecraft.player.getMainHandItem().isEmpty()) {
            sellConfirm = null;
        } else if (price.equals(sellConfirm)) {
            sellConfirm = null;
            command("ah sell " + price);
            return;
        } else sellConfirm = price;
        String typed = codeInput.getValue();
        open(App.SHOP);
        codeInput.setValue(typed);
    }

    private boolean gameClick(double x, double y, int mouseButton) {
        if (x < 0 || x >= W || y < 20 || y >= 204) return false;
        if (app == App.FLIER) { flier.flap(); return true; }
        if (app == App.BREAKOUT) { breakout.launch(); return true; }
        if (app == App.MINES && x >= 8 && x < 152 && y >= 34 && y < 178) {
            int i = (int) ((y - 34) / 16) * 9 + (int) ((x - 8) / 16);
            if (mouseButton == 1) mines.toggleFlag(i); else mines.reveal(i);
            return true;
        }
        if (app == App.FOUR && x >= 6 && x < 153 && y >= 40 && y < 166) {
            four.play((int) ((x - 6) / 21));
            return true;
        }
        return false;
    }

    private void calcKey(String k) {
        if (k.equals("C")) { sum = ""; result = ""; }
        else if (k.equals("<")) { if (!sum.isEmpty()) sum = sum.substring(0, sum.length() - 1); }
        else if (k.equals("=")) { if (!sum.isEmpty()) result = Calc.eval(sum); }
        else if (sum.length() < 40) {
            // nach "=" mit dem Ergebnis weiterrechnen oder neu anfangen
            if (!result.isEmpty()) sum = "+-*/".contains(k) && !result.equals("Fehler") ? result : "";
            result = "";
            sum += k;
        }
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (app == App.CALC) {
            String c = event.codepointAsString();
            if (c.equals(".")) c = ",";
            if ("0123456789+-*/(),=".contains(c)) calcKey(c);
            return true;
        }
        return super.charTyped(event);
    }

    private void saveBest() {
        Config c = HandyMod.config;
        boolean changed = false;
        if (snake != null && snake.over && snake.score > c.snakeBest) { c.snakeBest = snake.score; changed = true; }
        if (flier != null && flier.over && flier.score > c.flierBest) { c.flierBest = flier.score; changed = true; }
        if (breakout != null && !breakout.running && breakout.score > c.breakoutBest) { c.breakoutBest = breakout.score; changed = true; }
        if (g2048 != null && g2048.over() && g2048.score > c.best2048) { c.best2048 = g2048.score; changed = true; }
        if (changed) c.save();
    }

    private void renderGames(GuiGraphicsExtractor g, int mouseX) {
        // zwischen zwei Ticks weich weiterzeichnen
        double t = Math.min(1.0, (System.nanoTime() - lastTick) / 50_000_000.0);
        int ox = left + 4, oy = top + 22;
        switch (app) {
            case FLIER -> {
                g.text(font, flier.score + "  Best: " + HandyMod.config.flierBest, left + 5, top + 6, 0xFFFFFFFF);
                g.fillGradient(ox, oy, ox + 152, oy + 180, 0xFF5EC8F2, 0xFFCDEFFC);
                for (int i = 0; i < 2; i++) {
                    int x = (int) Math.round(flier.x[i] - (flier.started && !flier.over ? 2.5 * t : 0));
                    int x1 = Math.max(0, x), x2 = Math.min(152, x + Games2.Flier.PIPE);
                    if (x2 <= x1) continue;
                    int gapTop = flier.gap[i], gapEnd = gapTop + Games2.Flier.GAP;
                    g.fill(ox + x1, oy, ox + x2, oy + gapTop, 0xFF2E9E4F);
                    g.fill(ox + x1, oy + gapTop - 6, ox + x2, oy + gapTop, 0xFF1F7A3A);
                    g.fill(ox + x1, oy + gapEnd, ox + x2, oy + 180, 0xFF2E9E4F);
                    g.fill(ox + x1, oy + gapEnd, ox + x2, oy + gapEnd + 6, 0xFF1F7A3A);
                }
                int y = oy + (int) Math.round(flierPrevY + (flier.y - flierPrevY) * t);
                rounded(g, ox + 30, y, 10, 8, 0xFFFF7A00);          // kleiner Papierflieger-Ballon
                g.fill(ox + 26, y + 2, ox + 30, y + 6, 0xFFFFFFFF);
                g.fill(ox + 36, y + 2, ox + 38, y + 4, 0xFF000000);
                if (!flier.started) g.centeredText(font, "Klick / Leertaste", left + 80, top + 100, 0xFF102030);
                if (flier.over) g.centeredText(font, "Abgestürzt!", left + 80, top + 100, 0xFFB00020);
            }
            case BREAKOUT -> {
                if (mouseX >= left && mouseX < left + W && mouseX != lastMouseX) breakout.move(mouseX - ox);
                lastMouseX = mouseX;
                g.text(font, breakout.score + "  Leben: " + breakout.lives, left + 5, top + 6, 0xFFFFFFFF);
                g.fill(ox, oy, ox + 152, oy + 180, 0xFF0B0D1A);
                int[] rows = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5};
                for (int i = 0; i < 40; i++)
                    if (breakout.brick[i]) {
                        int x = ox + (i % 8) * 19, y = oy + 16 + (i / 8) * 10;
                        g.fill(x + 1, y + 1, x + 18, y + 9, rows[i / 8]);
                        g.fill(x + 1, y + 1, x + 18, y + 3, 0x55FFFFFF);
                    }
                int px = ox + (int) breakout.pad;
                rounded(g, px, oy + 170, Games2.Breakout.PAD, 8, 0xFFB0BEC5);
                int bx = ox + (int) Math.round(ballPrevX + (breakout.bx - ballPrevX) * t);
                int by = oy + (int) Math.round(ballPrevY + (breakout.by - ballPrevY) * t);
                if (by < oy + 176) g.fill(bx, by, bx + 4, by + 4, 0xFFFFFFFF);
                if (breakout.lives <= 0) g.centeredText(font, "Game Over", left + 80, top + 130, 0xFFFF5252);
                else if (!breakout.running) g.centeredText(font, "Klick zum Start", left + 80, top + 130, 0xFFCCCCCC);
            }
            case MINES -> {
                g.text(font, mines.won ? "Gewonnen!" : mines.over ? "Boom!" : "10 Minen", left + 5, top + 6, 0xFFFFFFFF);
                int[] numbers = {0, 0xFF1565C0, 0xFF2E7D32, 0xFFC62828, 0xFF4527A0, 0xFF6D4C41, 0xFF00838F, 0xFF000000, 0xFF555555};
                for (int i = 0; i < 81; i++) {
                    int x = left + 8 + (i % 9) * 16, y = top + 34 + (i / 9) * 16;
                    boolean boom = mines.over && mines.mine[i];
                    g.fill(x, y, x + 15, y + 15, mines.open[i] || boom ? 0xFFD7DCE2 : 0xFF6C7A96);
                    if (!mines.open[i] && !boom) g.fill(x, y, x + 15, y + 2, 0x66FFFFFF);
                    if (boom) g.fill(x + 4, y + 4, x + 11, y + 11, 0xFF111111);
                    else if (mines.flag[i]) { g.fill(x + 4, y + 3, x + 12, y + 8, 0xFFE53935); g.fill(x + 4, y + 3, x + 6, y + 13, 0xFF222222); }
                    else if (mines.open[i] && mines.around(i) > 0)
                        g.text(font, String.valueOf(mines.around(i)), x + 5, y + 4, numbers[mines.around(i)]);
                }
                g.centeredText(font, "Rechtsklick = Flagge", left + 80, top + 188, 0xFFCCCCCC);
            }
            case FOUR -> {
                g.text(font, four.winner == 1 ? "Du gewinnst!" : four.winner == 2 ? "Computer gewinnt" : four.full() ? "Unentschieden" : "Du bist Rot",
                        left + 5, top + 6, 0xFFFFFFFF);
                rounded(g, left + 4, top + 38, 151, 130, 0xFF1E4FB8);
                for (int i = 0; i < 42; i++) {
                    int x = left + 6 + (i % 7) * 21, y = top + 40 + (i / 7) * 21;
                    rounded(g, x + 2, y + 2, 17, 17, four.f[i] == 1 ? 0xFFE53935 : four.f[i] == 2 ? 0xFFFDD835 : 0xFF0B1530);
                }
                g.centeredText(font, "Klick auf eine Spalte", left + 80, top + 180, 0xFFCCCCCC);
            }
            default -> {}
        }
    }

    private String worldKey() {
        var server = minecraft.getSingleplayerServer();
        if (server != null) return "welt:" + server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        var other = minecraft.getCurrentServer();
        return other != null ? "server:" + other.ip.toLowerCase(Locale.ROOT) : "?";
    }

    private String dimKey() { return minecraft.level.dimension().identifier().toString(); }

    /** Wegpunkte dieser Welt; auf Wunsch nur die der aktuellen Dimension. */
    private List<Waypoints.Point> herePoints(boolean sameDimension) {
        if (minecraft.level == null) return List.of();
        String world = worldKey(), dim = dimKey();
        return Waypoints.all().stream()
                .filter(p -> world.equals(p.world) && (!sameDimension || dim.equals(p.dim))).toList();
    }

    private void addPoint() {
        var player = minecraft.player;
        if (input == null || player == null || minecraft.level == null) return;
        Waypoints.Point p = new Waypoints.Point();
        String name = input.getValue().trim();
        p.name = name.isEmpty() ? "Punkt " + (herePoints(false).size() + 1) : name;
        p.world = worldKey();
        p.dim = dimKey();
        p.x = player.getBlockX();
        p.y = player.getBlockY();
        p.z = player.getBlockZ();
        Waypoints.add(p);
        setFocused(null);
        open(App.POINTS);
    }

    private boolean canTeleport(Waypoints.Point p) {
        return HandyMod.config.waypointTp && minecraft.hasSingleplayerServer() && dimKey().equals(p.dim);
    }

    /** Teleport ueber den eingebauten Server der eigenen Welt. */
    private void teleport(Waypoints.Point p) {
        var server = minecraft.getSingleplayerServer();
        if (server == null || minecraft.player == null || !canTeleport(p)) return;
        var id = minecraft.player.getUUID();
        closePhone();
        minecraft.setScreen(null);
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                player.teleportTo(p.x + 0.5, p.y, p.z + 0.5);
                player.resetFallDistance();
            }
        });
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

    /** Gibt die Bewegungstasten an das Spiel weiter, ausser bei Snake oder beim Tippen. */
    private void updateMovement() {
        boolean allowed = HandyMod.config.walk && parent == null && !(app == App.EXTRA && extra.usesKeys()) && app != App.SNAKE && app != App.G2048 && app != App.FLIER && app != App.BREAKOUT
                && !(input != null && input.isFocused())
                && !(codeInput != null && codeInput.isFocused());
        var o = minecraft.options;
        for (KeyMapping m : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint}) {
            InputConstants.Key key = InputConstants.getKey(m.saveString());
            boolean down = allowed && key.getType() == InputConstants.Type.KEYSYM
                    && InputConstants.isKeyDown(minecraft.getWindow(), key.getValue());
            // nur bei Aenderung setzen, sonst flackert "Schleichen: Umschalten"
            if (down && held.add(m)) m.setDown(true);
            else if (!down && held.remove(m)) m.setDown(false);
        }
    }

    private void releaseMovement() {
        held.forEach(m -> m.setDown(false));
        held.clear();
    }

    @Override
    public void tick() {
        updateMovement();
        ticks++;
        lastTick = System.nanoTime();
        if (app == App.SNAKE && ticks % 4 == 0) snake.step();
        if (app == App.FLIER) { flierPrevY = flier.y; flier.step(); }
        if (app == App.BREAKOUT) {
            var w = minecraft.getWindow();
            if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_A) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_LEFT)) breakout.move(breakout.pad + Games2.Breakout.PAD / 2.0 - 6);
            if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_D) || InputConstants.isKeyDown(w, GLFW.GLFW_KEY_RIGHT)) breakout.move(breakout.pad + Games2.Breakout.PAD / 2.0 + 6);
            ballPrevX = breakout.bx;
            ballPrevY = breakout.by;
            breakout.step();
        }
        if (app == App.EXTRA) extra.tick();
        saveBest();
        if (app == App.MAP) {
            searchStep();
            if (ticks % 10 == 0) scanMap();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (parent != null && (input == null || !input.isFocused()) && (codeInput == null || !codeInput.isFocused())
                && minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        if (app == App.SNAKE) {
            if (k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP) { snake.turn(0, -1); return true; }
            if (k == GLFW.GLFW_KEY_S || k == GLFW.GLFW_KEY_DOWN) { snake.turn(0, 1); return true; }
            if (k == GLFW.GLFW_KEY_A || k == GLFW.GLFW_KEY_LEFT) { snake.turn(-1, 0); return true; }
            if (k == GLFW.GLFW_KEY_D || k == GLFW.GLFW_KEY_RIGHT) { snake.turn(1, 0); return true; }
        }
        if (app == App.G2048) {
            int dir = k == GLFW.GLFW_KEY_A || k == GLFW.GLFW_KEY_LEFT ? 0 : k == GLFW.GLFW_KEY_D || k == GLFW.GLFW_KEY_RIGHT ? 1
                    : k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP ? 2 : k == GLFW.GLFW_KEY_S || k == GLFW.GLFW_KEY_DOWN ? 3 : -1;
            if (dir >= 0) { g2048.move(dir); return true; }
        }
        if (app == App.FLIER && k == GLFW.GLFW_KEY_SPACE) { flier.flap(); return true; }
        if (app == App.BREAKOUT && k == GLFW.GLFW_KEY_SPACE) { breakout.launch(); return true; }
        if (app == App.CALC && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { calcKey("="); return true; }
        if (app == App.CALC && k == GLFW.GLFW_KEY_BACKSPACE) { calcKey("<"); return true; }
        if (app == App.MAP && input != null && input.isFocused() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) {
            startSearch();
            return true;
        }
        if (app == App.SHOP && input != null && input.isFocused() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) {
            search(input.getValue());
            return true;
        }
        if (app == App.POINTS && input != null && input.isFocused() && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) {
            addPoint();
            return true;
        }
        if (app == App.NOTES && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { addNote(); return true; }
        if (app == App.CHAT && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { sendChat(); setFocused(null); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubleClick) {
        MouseButtonEvent event = scaled(raw);
        if (parent != null) {
            double x = event.x() - left, y = event.y() - top;
            if (x < -7 || x >= W + 9 || y < -15 || y >= H + 7) { onClose(); return true; }   // daneben = zurueck ins Inventar
            if (x < 0 || x >= W || y < 0 || y >= H) {                                        // Rand = verschieben
                movingPhone = true;
                grabX = raw.x() - InventoryPhone.x(width, scale);
                grabY = raw.y() - InventoryPhone.y(height, scale);
                return true;
            }
        }
        if (app == App.HOME) {
            int s = slotAt(event.x() - left, event.y() - top);
            int slot = s < 0 ? -1 : homePage * Apps.PER_PAGE + s;
            if (slot >= 0 && slot < HandyMod.config.layout.length && HandyMod.config.layout[slot] >= 0
                    && visible(HandyMod.config.layout[slot])) {
                pressSlot = slot;
                pressX = event.x();
                pressY = event.y();
                return true;
            }
        }
        if (app == App.EXTRA) extra.click(event.x() - left, event.y() - top);
        // Klick neben ein Textfeld beendet das Tippen
        if ((input == null || !input.isMouseOver(event.x(), event.y()))
                && (codeInput == null || !codeInput.isMouseOver(event.x(), event.y()))) setFocused(null);
        if (app == App.CHAT)
            for (int[] l : List.copyOf(photoLinks))
                if (event.x() >= left + 4 && event.x() < left + W - 4 && event.y() >= l[0] && event.y() < l[0] + 10) {
                    viewPhoto(l[1]);
                    return true;
                }
        if (gameClick(event.x() - left, event.y() - top, event.button())) return true;
        for (Button b : List.copyOf(buttons)) {
            if (event.x() >= b.x && event.x() < b.x + b.w && event.y() >= b.y && event.y() < b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static void drawShell(GuiGraphicsExtractor g, Font font, int left, int top, Image wallpaper) {
        rounded(g, left - 7, top - 15, W + 14, H + 22, 0xFF8A8F9C);   // Metallrahmen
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
        // Statusleiste: Uhrzeit, Kamera-Aussparung, Akku
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        g.text(font, time, left + 3, top - 10, 0xFFFFFFFF);
        rounded(g, left + W / 2 - 16, top - 10, 32, 8, 0xFF1A1A20);
        g.fill(left + W - 18, top - 9, left + W - 4, top - 3, 0xFFFFFFFF);
        g.fill(left + W - 4, top - 7, left + W - 2, top - 5, 0xFFFFFFFF);
        g.fill(left + W - 17, top - 8, left + W - 8, top - 4, 0xFF34C759);
    }

    private static void drawHeader(GuiGraphicsExtractor g, Font font, int left, int top, String name) {
        g.pose().pushMatrix();
        g.pose().translate(left + W / 2f, top + 16);
        g.pose().scale(3f, 3f);
        g.centeredText(font, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
        g.centeredText(font, "Hallo " + name, left + W / 2, top + 46, 0xCCFFFFFF);
    }

    private static void drawAppIcon(GuiGraphicsExtractor g, Font font, int x, int y, int icon, String label, int lift) {
        rounded(g, x, y - lift, 32, 32, ICON_COLORS[icon]);
        g.fill(x + 3, y + 1 - lift, x + 29, y + 3 - lift, 0x55FFFFFF);
        for (int row = 0; row < 9; row++)
            for (int col = 0; col < 9; col++)
                if (ICONS[icon][row].charAt(col) == '#')
                    g.fill(x + 3 + col * 3, y + 3 - lift + row * 3, x + 6 + col * 3, y + 6 - lift + row * 3, 0xFFFFFFFF);
        g.centeredText(font, label, x + 16, y + 36, 0xFFFFFFFF);
    }

    private static void drawPage(GuiGraphicsExtractor g, Font font, int left, int top, int page, int hidden) {
        int[] layout = HandyMod.config.layout;
        for (int i = 0; i < Apps.PER_PAGE; i++) {
            int slot = page * Apps.PER_PAGE + i;
            if (slot >= layout.length || layout[slot] < 0 || slot == hidden || !visible(layout[slot])) continue;
            drawAppIcon(g, font, left + 15 + (i % 3) * 49, top + 64 + (i / 3) * 47, layout[slot], Apps.NAMES[layout[slot]], 0);
        }
        int pages = layout.length / Apps.PER_PAGE;
        for (int i = 0; i < pages; i++)
            g.fill(left + W / 2 - pages * 4 + i * 8, top + 213, left + W / 2 - pages * 4 + i * 8 + 4, top + 217,
                    i == page ? 0xFFFFFFFF : 0x66FFFFFF);
    }

    /** Startbildschirm ab (0,0), fuer das Handy im Inventar. */
    static void drawPreview(GuiGraphicsExtractor g, Font font, Image wallpaper, String name) {
        drawShell(g, font, 0, 0, wallpaper);
        drawHeader(g, font, 0, 0, name);
        drawPage(g, font, 0, 0, 0, -1);
    }

    /** App an dieser Stelle der ersten Seite (-1 = keine). */
    static int previewApp(double x, double y) {
        int slot = slotAt(x, y);
        int[] layout = HandyMod.config.layout;
        return slot >= 0 && slot < layout.length && layout[slot] >= 0 && visible(layout[slot]) ? layout[slot] : -1;
    }

    private static int slotAt(double x, double y) {
        if (x < 7 || x >= 154 || y < 60 || y >= 201) return -1;
        return (int) ((y - 60) / 47) * 3 + Math.min(2, (int) ((x - 7) / 49));
    }

    private void renderHome(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        drawHeader(g, font, left, top, minecraft.getUser().getName());
        drawPage(g, font, left, top, homePage, moving ? pressSlot : -1);
        if (moving) {
            int id = HandyMod.config.layout[pressSlot];
            drawAppIcon(g, font, mouseX - 16, mouseY - 16, id, Apps.NAMES[id], 3);
            g.centeredText(font, "< Rand = andere Seite >", left + W / 2, top + 203, 0xFFFFE082);
        }
    }

    private List<Integer> storeList() {
        List<Integer> list = new ArrayList<>();
        for (int id = Apps.FIRST_EXTRA; id < Apps.NAMES.length; id++) if (!Apps.isGame(id)) list.add(id);
        for (int id = 0; id < Apps.FIRST_EXTRA; id++) if (Apps.removable(id) && visible(id)) list.add(id);
        return list;
    }

    /** Maus losgelassen: App oeffnen oder an die neue Stelle legen. */
    private void releaseHome(double x, double y) {
        int from = pressSlot;
        pressSlot = -1;
        if (!moving) { openApp(HandyMod.config.layout[from]); return; }
        moving = false;
        int to;
        if (x - left < 8 && homePage > 0) to = freeSlot(--homePage);
        else if (x - left > W - 8 && homePage < 7) to = freeSlot(++homePage);
        else {
            int s = slotAt(x - left, y - top);
            to = s < 0 ? -1 : homePage * Apps.PER_PAGE + s;
        }
        HandyMod.config.layout = Apps.move(HandyMod.config.layout, from, to);
        HandyMod.config.save();
    }

    private int freeSlot(int page) {
        int[] layout = HandyMod.config.layout;
        for (int i = page * Apps.PER_PAGE; i < (page + 1) * Apps.PER_PAGE; i++)
            if (i >= layout.length || layout[i] < 0) return i;
        return page * Apps.PER_PAGE;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        mouseX = (int) (mouseX / scale);
        mouseY = (int) (mouseY / scale);
        if (parent != null) {                  // Inventar dahinter zeigen
            parent.extractBackground(g, -1, -1, delta);
            parent.extractRenderState(g, -1, -1, delta);
            g.nextStratum();
        }
        g.pose().pushMatrix();
        g.pose().scale(scale, scale);
        drawShell(g, font, left, top, wallpaper);
        switch (app) {
            case HOME -> renderHome(g, mouseX, mouseY);
            case STORE -> {
                g.centeredText(font, "App Store", left + W / 2, top + 6, 0xFFFFFFFF);
                List<Integer> list = storeList();
                for (int i = 0; i < 7 && storePage * 7 + i < list.size(); i++) {
                    int id = list.get(storePage * 7 + i), y = top + 20 + i * 25;
                    rounded(g, left + 4, y, 20, 20, ICON_COLORS[id]);
                    for (int row = 0; row < 9; row++)
                        for (int col = 0; col < 9; col++)
                            if (ICONS[id][row].charAt(col) == '#')
                                g.fill(left + 5 + col * 2, y + 1 + row * 2, left + 7 + col * 2, y + 3 + row * 2, 0xFFFFFFFF);
                    g.text(font, Apps.NAMES[id], left + 29, y + 6, 0xFFFFFFFF);
                }
            }
            case EXTRA -> {
                g.pose().pushMatrix();
                g.pose().translate(left, top);
                extra.draw(g, font);
                g.pose().popMatrix();
            }
            case CHAT -> renderChat(g);
            case SNAKE -> renderSnake(g);
            case TTT -> {
                int w = ttt.winner();
                String s = w == 1 ? "Du gewinnst!" : w == 2 ? "Computer gewinnt" : ttt.full() ? "Unentschieden" : "Du bist X";
                g.centeredText(font, s, left + W / 2, top + 16, 0xFFFFFFFF);
            }
            case MAP -> renderMap(g);
            case VIEW -> renderPhoto(g);
            case POINTS -> {
                g.centeredText(font, "Wegpunkte", left + W / 2, top + 5, 0xFFFFFFFF);
                List<Waypoints.Point> list = herePoints(false);
                if (list.isEmpty()) g.centeredText(font, "Name eingeben, dann +", left + W / 2, top + 90, 0xFFCCCCCC);
                for (int i = 0; i < 7 && pointPage * 7 + i < list.size(); i++) {
                    Waypoints.Point p = list.get(pointPage * 7 + i);
                    int y = top + 38 + i * 23, width = canTeleport(p) ? W - 48 : W - 26;
                    g.fill(left + 4, y, left + 4 + width, y + 20, 0x88000000);
                    boolean here = minecraft.level != null && dimKey().equals(p.dim);
                    g.text(font, font.plainSubstrByWidth(p.name, width - 6), left + 7, y + 2, here ? 0xFFFFFFFF : 0xFF999999);
                    g.text(font, font.plainSubstrByWidth(p.x + " " + p.y + " " + p.z, width - 6), left + 7, y + 11, 0xFFAAAAAA);
                }
            }
            case FLIER, BREAKOUT, MINES, FOUR -> renderGames(g, mouseX);
            case CALC -> {
                rounded(g, left + 5, top + 8, W - 10, 46, 0xCC000000);
                g.text(font, font.plainSubstrByWidth(sum, W - 20, true), left + 10, top + 16, 0xFFCCCCCC);
                g.text(font, result.isEmpty() ? "" : "= " + result, left + 10, top + 36, 0xFFFFFFFF);
            }
            case SHOP -> {
                String title = "Shop";
                for (int i = 0; i < PRODUCTS.size(); i++) {
                    int x = left + 4 + (i % 4) * 39, y = top + 36 + (i / 4) * 30;
                    if (onDonut() && mouseX >= x && mouseX < x + 35 && mouseY >= y && mouseY < y + 27) title = PRODUCTS.get(i).name();
                }
                g.centeredText(font, title, left + W / 2, top + 5, 0xFFFFFFFF);
                if (!onDonut()) g.centeredText(font, "Nur auf Donut SMP", left + W / 2, top + 100, 0xFFFFFFFF);
                else {
                    var item = minecraft.player.getMainHandItem();
                    g.text(font, font.plainSubstrByWidth(item.isEmpty() ? "Nichts in der Hand"
                            : item.getCount() + "x " + item.getHoverName().getString(), W - 28), left + 24, top + 119, 0xFFFFE082);
                    g.text(font, "Preis (z. B. 10k, 2m):", left + 5, top + 134, 0xFFFFFFFF);
                }
            }
            case G2048 -> render2048(g);
            case MEMORY -> g.centeredText(font, "Züge: " + memory.moves, left + W / 2, top + 14, 0xFFFFFFFF);
            case NOTES -> {
                g.centeredText(font, "Notizen", left + W / 2, top + 5, 0xFFFFFFFF);
                for (int i = 0; i < notes.size() && i < 10; i++) {
                    g.fill(left + 4, top + 40 + i * 16, left + W - 20, top + 53 + i * 16, 0x88000000);
                    float fit = Math.min(1f, (W - 30f) / Math.max(1, font.width(notes.get(i))));
                    g.pose().pushMatrix();
                    g.pose().translate(left + 7, top + 43 + i * 16);
                    g.pose().scale(fit, fit);
                    g.text(font, notes.get(i), 0, 0, 0xFFFFFFFF);
                    g.pose().popMatrix();
                }
            }
            case GALLERY -> renderPhoto(g);
            case SETTINGS -> {
                g.text(font, "Chat-Server (URL)", left + 12, top + 70, 0xFFFFFFFF);
                g.text(font, "Code (optional)", left + 12, top + 97, 0xFFFFFFFF);
                g.centeredText(font, HandyMod.chat.status, left + W / 2, top + 145, 0xFFAAAAAA);
            }
            default -> {}
        }
        for (Button b : buttons) {
            boolean hover = mouseX >= b.x && mouseX < b.x + b.w && mouseY >= b.y && mouseY < b.y + b.h;
            if (b.icon >= 0) {
                drawAppIcon(g, font, b.x, b.y, b.icon, b.label, hover ? 2 : 0);
            } else {
                rounded(g, b.x, b.y, b.w, b.h, hover ? 0xCC6C7BE0 : 0x88000000);
                g.centeredText(font, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, 0xFFFFFFFF);
            }
        }
        // Bilder erst nach den Kacheln zeichnen, damit sie obenauf liegen
        if (app == App.SHOP && onDonut()) {
            for (int i = 0; i < PRODUCTS.size(); i++)
                icon(g, new ItemStack(PRODUCTS.get(i).item()), left + 4 + (i % 4) * 39 + 5.5f, top + 36 + (i / 4) * 30 + 1.5f, 1.5f);
            var held = minecraft.player.getMainHandItem();
            if (!held.isEmpty()) icon(g, held, left + 5, top + 114, 1f);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.pose().popMatrix();
    }

    private static void icon(GuiGraphicsExtractor g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    /** Rechteck mit abgerundeten Ecken (ohne doppelt gezeichnete Pixel). */
    private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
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
            for (int j = lines.size() - 1; j >= 0 && y > top + 32; j--, y -= 10)
            {
                if (m.photo() > 0) photoLinks.add(new int[]{y, m.photo()});
                g.text(font, lines.get(j), left + 7, y, m.photo() > 0 ? 0xFF80D8FF : m.to().isEmpty() ? 0xFFFFFFFF : 0xFFFFD54F);
            }
        }
    }

    private void render2048(GuiGraphicsExtractor g) {
        g.centeredText(font, "Punkte: " + g2048.score + (g2048.over() ? " - Ende" : ""), left + W / 2, top + 8, 0xFFFFFFFF);
        g.centeredText(font, "WASD / Pfeile", left + W / 2, top + 20, 0xAAFFFFFF);
        for (int i = 0; i < 16; i++) {
            int x = left + 12 + (i % 4) * 35, y = top + 34 + (i / 4) * 35, v = g2048.f[i];
            int heat = v == 0 ? 0 : Math.min(11, Integer.numberOfTrailingZeros(v));
            rounded(g, x, y, 32, 32, v == 0 ? 0x66000000 : 0xFF000000 | (90 + heat * 15) << 16 | (110 - heat * 6) << 8 | 60);
            if (v > 0) g.centeredText(font, String.valueOf(v), x + 16, y + 12, 0xFFFFFFFF);
        }
    }

    private void renderSnake(GuiGraphicsExtractor g) {
        int s = 10, ox = left + (W - Games.Snake.W * s) / 2, oy = top + 22;
        g.text(font, snake.score + "  Best: " + HandyMod.config.snakeBest + (snake.over ? " - Ende" : ""), left + 6, top + 6, 0xFFFFFFFF);
        for (int x = 0; x < Games.Snake.W; x++)
            for (int y = 0; y < Games.Snake.H; y++)
                g.fill(ox + x * s, oy + y * s, ox + x * s + s, oy + y * s + s, (x + y) % 2 == 0 ? 0xFF14291A : 0xFF183020);
        rounded(g, ox + snake.food[0] * s + 1, oy + snake.food[1] * s + 1, 8, 8, 0xFFE53935);
        boolean head = true;
        for (int[] p : snake.body) {
            int x = ox + p[0] * s, y = oy + p[1] * s;
            rounded(g, x, y, 10, 10, head ? 0xFF9CCC65 : 0xFF66BB6A);
            if (head) {
                g.fill(x + 2, y + 3, x + 4, y + 5, 0xFF000000);
                g.fill(x + 6, y + 3, x + 8, y + 5, 0xFF000000);
                head = false;
            }
        }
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
                int end = Math.max(level.getMinY(), start - (cave ? 16 : 32));
                for (int y = start; y >= end; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    MapColor mc = state.getMapColor(level, pos);
                    if (mc == MapColor.NONE) continue;
                    // Waende auf Schnitthoehe dunkel, tiefere Boeden immer dunkler
                    double shade = !cave ? 1.0 : y >= start ? 0.35 : Math.max(0.3, 1.0 - (start - 2 - y) * 0.06);
                    shade = Math.min(1.0, shade);
                    int r = (int) (((mc.col >> 16) & 255) * shade);
                    int gr = (int) (((mc.col >> 8) & 255) * shade);
                    int b = (int) ((mc.col & 255) * shade);
                    color = 0xFF000000 | r << 16 | gr << 8 | b;
                    break;
                }
            } else if (!cave && HandyMod.config.rememberMap) {
                int seen = MapMemory.color(x, z);       // zuletzt gesehener Stand, etwas dunkler
                if (seen != 0) color = 0xFF000000 | (seen >> 1 & 0x7F7F7F) + (seen >> 2 & 0x3F3F3F);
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
        if (input == null || minecraft.player == null || !minecraft.hasSingleplayerServer()) return;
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
        // alle Chunks im Umkreis, die naechsten zuerst
        int px = minecraft.player.getBlockX() >> 4, pz = minecraft.player.getBlockZ() >> 4;
        List<int[]> chunks = new ArrayList<>();
        for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++)
            if (minecraft.level.hasChunk(px + x, pz + z)) chunks.add(new int[]{px + x, pz + z, x * x + z * z});
        chunks.sort(Comparator.comparingInt(c -> c[2]));
        toSearch.addAll(chunks);
    }

    /** Pro Tick nur ein paar Chunks, damit das Spiel nicht haengt. */
    private void searchStep() {
        var level = minecraft.level;
        if (level == null || !minecraft.hasSingleplayerServer()) return;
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
            if (cx >= 0 && cx < 36 && cz >= 0 && cz < 36)
                g.fill(ox + cx * 4, oy + cz * 4, ox + cx * 4 + 4, oy + cz * 4 + 4, mark);
        }
        int me = Math.floorDiv(p.getBlockX() - centerX(), step) + 18, mz = Math.floorDiv(p.getBlockZ() - centerZ(), step) + 18;
        if (me >= 0 && me < 36 && mz >= 0 && mz < 36) {
            g.fill(ox + me * 4 - 1, oy + mz * 4 - 1, ox + me * 4 + 5, oy + mz * 4 + 5, 0xFF000000);
            g.fill(ox + me * 4, oy + mz * 4, ox + me * 4 + 4, oy + mz * 4 + 4, mark);
        }
        for (Waypoints.Point w : herePoints(true)) {
            int cx = Math.floorDiv(w.x - centerX(), step) + 18, cz = Math.floorDiv(w.z - centerZ(), step) + 18;
            if (cx < 0 || cx >= 36 || cz < 0 || cz >= 36) continue;
            int x = ox + cx * 4 + 2, y = oy + cz * 4 + 2;
            g.fill(x - 1, y - 3, x + 1, y + 3, 0xFFFFFFFF);
            g.fill(x - 3, y - 1, x + 3, y + 1, 0xFFFFFFFF);
            String label = font.plainSubstrByWidth(w.name, 50);
            g.text(font, label, Math.min(x + 4, ox + 143 - font.width(label)), Math.min(y - 4, oy + 135), 0xFFFFFFFF);
        }
        g.text(font, "X " + p.getBlockX() + " Y " + p.getBlockY() + " Z " + p.getBlockZ(), left + 6, top + 6, 0xFFFFFFFF);
        g.text(font, "1:" + step, ox + 2, oy + 134, 0xFFFFFFFF);
        if (!minecraft.hasSingleplayerServer()) {
            g.centeredText(font, "Mausrad: Zoom", left + W / 2, top + 186, 0xFFCCCCCC);
            g.centeredText(font, "Suche nur im Einzelspieler", left + W / 2, top + 198, 0xFFCCCCCC);
        } else if (!wanted.isEmpty()) {
            g.text(font, hits.size() + " Treffer" + (toSearch.isEmpty() ? "" : " ..."), ox + 2, oy + 2, mark);
            if (nearest != null)
                g.text(font, "Nah: " + nearest.getX() + " " + nearest.getY() + " " + nearest.getZ(), ox + 2, oy + 12, mark);
        } else if (!query.isEmpty()) g.text(font, "Kein Block so", ox + 2, oy + 2, mark);
    }

    private MouseButtonEvent scaled(MouseButtonEvent e) {
        return new MouseButtonEvent(e.x() / scale, e.y() / scale, e.buttonInfo());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        MouseButtonEvent e = scaled(event);
        if (movingPhone) {
            movingPhone = false;
            HandyMod.config.save();
            return true;
        }
        if (app == App.HOME && pressSlot >= 0) {
            releaseHome(e.x(), e.y());
            return true;
        }
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        x /= scale;
        y /= scale;
        if (app == App.HOME && scrollY != 0) {
            int pages = HandyMod.config.layout.length / Apps.PER_PAGE;
            homePage = Math.floorMod(homePage + (scrollY > 0 ? -1 : 1), pages);
            return true;
        }
        if (parent != null && app != App.MAP && scrollY != 0) {
            HandyMod.config.invScale = Math.max(30, Math.min(100, HandyMod.config.invScale + (scrollY > 0 ? 5 : -5)));
            HandyMod.config.save();
            rebuildWidgets();
            return true;
        }
        if (app == App.MAP && overMap(x, y) && scrollY != 0) {
            zoom = Math.max(0, Math.min(ZOOMS.length - 1, zoom + (scrollY > 0 ? -1 : 1)));
            scanMap();
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent raw, double dx, double dy) {
        MouseButtonEvent event = scaled(raw);
        dx /= scale;
        dy /= scale;
        if (movingPhone) {                     // Handy folgt der Maus
            HandyMod.config.invX = (int) (raw.x() - grabX);
            HandyMod.config.invY = (int) (raw.y() - grabY);
            followMouse();
            return true;
        }
        if (app == App.HOME && pressSlot >= 0) {
            if (Math.abs(event.x() - pressX) + Math.abs(event.y() - pressY) > 5) moving = true;
            return true;
        }
        if (app == App.MAP && overMap(event.x(), event.y()) && minecraft.player != null) {
            // Karte mit gedrueckter Maustaste verschieben (max. 5000 Bloecke)
            panX = Math.max(-5000, Math.min(5000, panX - dx / 4 * ZOOMS[zoom]));
            panZ = Math.max(-5000, Math.min(5000, panZ - dy / 4 * ZOOMS[zoom]));
            scanMap();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    private void loadPhotos() {
        try (var s = Files.list(Config.PHOTOS)) {
            photos = s.filter(f -> Files.isRegularFile(f) && Pictures.isPicture(f)).sorted(Comparator.reverseOrder()).toList();
        } catch (Exception e) { photos = List.of(); }
        showPhoto(photoIndex);
    }

    private void showPhoto(int i) {
        release(photo);
        photo = null;
        if (photos.isEmpty()) return;
        photoIndex = Math.floorMod(i, photos.size());
        photo = loadImage(minecraft, photos.get(photoIndex), "photo");
    }

    private void deletePhoto() {
        if (photos.isEmpty()) return;
        try { Files.deleteIfExists(photos.get(photoIndex)); } catch (Exception e) { return; }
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

    static Image loadImage(Minecraft minecraft, Path file, String key) {
        if (!Files.exists(file)) return null;
        try {
            NativeImage img = Pictures.load(file);
            Identifier id = Identifier.fromNamespaceAndPath("handymod", key);
            minecraft.getTextureManager().register(id, new DynamicTexture(() -> "handymod " + key, img));
            return new Image(id, img.getWidth(), img.getHeight());
        } catch (Exception e) {
            System.err.println("HandyMod: Bild " + e);
            return null;
        }
    }

    private void release(Image img) {
        if (img != null) minecraft.getTextureManager().release(img.id);
    }

    @Override
    public void removed() {
        HandyMod.config.homePage = homePage;
        HandyMod.config.save();
        releaseMovement();
        release(photo);
        release(wallpaper);
        photo = null;
        wallpaper = null;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
