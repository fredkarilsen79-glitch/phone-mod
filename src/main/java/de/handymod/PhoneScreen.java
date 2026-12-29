package de.handymod;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {
    private enum App { HOME, CHAT, GAMES, SNAKE, TTT, MAP, CAMERA, GALLERY, SETTINGS }

    private static final int W = 160, H = 230;
    private static final int[] COLORS = {0xFF1B1F3B, 0xFF0F3D3E, 0xFF4A1942, 0xFF2D2D2D, 0xFF6B2D0F};

    private record Button(int x, int y, int w, int h, String label, Runnable action) {}
    private record Image(Identifier id, int w, int h) {}

    private final List<Button> buttons = new ArrayList<>();
    private App app = App.HOME;
    private int left, top, ticks, photoIndex;
    private EditBox input, codeInput;
    private String chatTo = "";          // leer = alle
    private Games.Snake snake;
    private Games.TicTacToe ttt;
    private Image wallpaper, photo;
    private List<Path> photos = List.of();
    private final int[] mapPixels = new int[36 * 36];

    public PhoneScreen() { super(Component.literal("Handy")); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (wallpaper == null) wallpaper = loadImage(Config.DIR.resolve("hintergrund.png"), "wallpaper");
        open(app);
    }

    private void open(App next) {
        app = next;
        clearWidgets();
        input = null;
        codeInput = null;
        buttons.clear();
        if (app != App.HOME) button(4, H - 18, W - 8, 14, "Zurück", () -> open(App.HOME));
        switch (app) {
            case HOME -> {
                App[] apps = {App.CHAT, App.GAMES, App.MAP, App.CAMERA, App.GALLERY, App.SETTINGS};
                String[] names = {"Chat", "Spiele", "Karte", "Kamera", "Galerie", "Optionen"};
                for (int i = 0; i < apps.length; i++) {
                    App a = apps[i];
                    button(12 + (i % 2) * 72, 30 + (i / 2) * 50, 64, 42, names[i], () -> open(a));
                }
            }
            case CHAT -> {
                input = box(4, H - 36, W - 40, 200, "");
                setInitialFocus(input);
                button(W - 34, H - 36, 30, 14, "OK", this::sendChat);
                button(4, 16, W - 8, 12, "An: " + (chatTo.isEmpty() ? "alle" : chatTo), this::nextRecipient);
            }
            case GAMES -> {
                button(20, 50, W - 40, 30, "Snake", () -> { snake = new Games.Snake(); open(App.SNAKE); });
                button(20, 90, W - 40, 30, "Tic-Tac-Toe", () -> { ttt = new Games.TicTacToe(); open(App.TTT); });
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
                button(20, H - 36, W - 40, 14, "Y-Modus: " + (HandyMod.config.caveMap ? "AN" : "AUS"), () -> {
                    HandyMod.config.caveMap = !HandyMod.config.caveMap;
                    HandyMod.config.save();
                    open(App.MAP);
                });
                scanMap();
            }
            case CAMERA -> button(30, 90, W - 60, 40, "Foto machen", () -> HandyMod.takePhoto(minecraft));
            case GALLERY -> {
                loadPhotos();
                button(4, H - 36, 40, 14, "<", () -> showPhoto(photoIndex - 1));
                button(W - 44, H - 36, 40, 14, ">", () -> showPhoto(photoIndex + 1));
                button(48, H - 36, W - 96, 14, "Löschen", this::deletePhoto);
            }
            case SETTINGS -> {
                button(12, 30, W - 24, 16, "Hintergrund: " + (HandyMod.config.background == 5 ? "eigenes Bild" : "Farbe " + (HandyMod.config.background + 1)), () -> {
                    HandyMod.config.background = (HandyMod.config.background + 1) % (wallpaper == null ? 5 : 6);
                    HandyMod.config.save();
                    open(App.SETTINGS);
                });
                input = box(12, 78, W - 24, 200, HandyMod.config.server);
                codeInput = box(12, 112, W - 24, 64, HandyMod.config.code);
                button(30, 140, W - 60, 16, "Verbinden", () -> {
                    HandyMod.config.server = input.getValue().trim();
                    HandyMod.config.code = codeInput.getValue();
                    HandyMod.config.save();
                    HandyMod.reconnect(minecraft);
                });
            }
        }
    }

    private void button(int x, int y, int w, int h, String label, Runnable action) {
        buttons.add(new Button(left + x, top + y, w, h, label, action));
    }

    private EditBox box(int x, int y, int w, int max, String value) {
        EditBox b = new EditBox(font, left + x, top + y, w, 14, Component.literal("Text"));
        b.setMaxLength(max);
        b.setValue(value);
        return addRenderableWidget(b);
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

    @Override
    public void tick() {
        ticks++;
        if (app == App.SNAKE && ticks % 4 == 0) snake.step();
        if (app == App.MAP && ticks % 10 == 0) scanMap();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (app == App.SNAKE) {
            if (k == GLFW.GLFW_KEY_W || k == GLFW.GLFW_KEY_UP) { snake.turn(0, -1); return true; }
            if (k == GLFW.GLFW_KEY_S || k == GLFW.GLFW_KEY_DOWN) { snake.turn(0, 1); return true; }
            if (k == GLFW.GLFW_KEY_A || k == GLFW.GLFW_KEY_LEFT) { snake.turn(-1, 0); return true; }
            if (k == GLFW.GLFW_KEY_D || k == GLFW.GLFW_KEY_RIGHT) { snake.turn(1, 0); return true; }
        }
        if (app == App.CHAT && (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER)) { sendChat(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Button b : List.copyOf(buttons)) {
            if (event.x() >= b.x && event.x() < b.x + b.w && event.y() >= b.y && event.y() < b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(left - 5, top - 8, left + W + 5, top + H + 8, 0xFF000000);
        int bg = HandyMod.config.background;
        if (bg == 5 && wallpaper != null)
            g.blit(RenderPipelines.GUI_TEXTURED, wallpaper.id, left, top, 0, 0, W, H, wallpaper.w, wallpaper.h, wallpaper.w, wallpaper.h);
        else g.fill(left, top, left + W, top + H, COLORS[Math.floorMod(bg, COLORS.length)]);

        switch (app) {
            case HOME -> g.centeredText(font, "Handy", left + W / 2, top + 8, 0xFFFFFFFF);
            case CHAT -> renderChat(g);
            case SNAKE -> renderSnake(g);
            case TTT -> {
                int w = ttt.winner();
                String s = w == 1 ? "Du gewinnst!" : w == 2 ? "Computer gewinnt" : ttt.full() ? "Unentschieden" : "Du bist X";
                g.centeredText(font, s, left + W / 2, top + 16, 0xFFFFFFFF);
            }
            case MAP -> renderMap(g);
            case GALLERY -> renderPhoto(g);
            case SETTINGS -> {
                g.text(font, "Chat-Server (URL)", left + 12, top + 66, 0xFFFFFFFF);
                g.text(font, "Code (optional)", left + 12, top + 101, 0xFFFFFFFF);
                g.centeredText(font, HandyMod.chat.status, left + W / 2, top + 164, 0xFFAAAAAA);
                g.text(font, "Eigener Hintergrund:", left + 12, top + 184, 0xFFAAAAAA);
                g.text(font, "config/handymod/", left + 12, top + 194, 0xFFAAAAAA);
                g.text(font, "hintergrund.png", left + 12, top + 204, 0xFFAAAAAA);
            }
            default -> {}
        }
        for (Button b : buttons) {
            boolean hover = mouseX >= b.x && mouseX < b.x + b.w && mouseY >= b.y && mouseY < b.y + b.h;
            g.fill(b.x, b.y, b.x + b.w, b.y + b.h, hover ? 0xCC5C6BC0 : 0x99000000);
            g.centeredText(font, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2, 0xFFFFFFFF);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void renderChat(GuiGraphicsExtractor g) {
        g.centeredText(font, HandyMod.chat.status, left + W / 2, top + 4, 0xFFAAAAAA);
        g.fill(left + 4, top + 31, left + W - 4, top + H - 40, 0x99000000);
        int y = top + H - 50;
        List<ChatClient.Msg> list = HandyMod.chat.messages;
        for (int i = list.size() - 1; i >= 0 && y > top + 32; i--) {
            ChatClient.Msg m = list.get(i);
            String prefix = m.to().isEmpty() ? m.from() : m.from() + " -> " + m.to();
            var lines = font.split(Component.literal(prefix + ": " + m.text()), W - 14);
            for (int j = lines.size() - 1; j >= 0 && y > top + 32; j--, y -= 10)
                g.text(font, lines.get(j), left + 7, y, m.to().isEmpty() ? 0xFFFFFFFF : 0xFFFFD54F);
        }
    }

    private void renderSnake(GuiGraphicsExtractor g) {
        int s = 10, ox = left + (W - Games.Snake.W * s) / 2, oy = top + 22;
        g.text(font, "Punkte: " + snake.score + (snake.over ? " - Ende" : ""), left + 6, top + 6, 0xFFFFFFFF);
        g.fill(ox, oy, ox + Games.Snake.W * s, oy + Games.Snake.H * s, 0xFF101010);
        g.fill(ox + snake.food[0] * s, oy + snake.food[1] * s, ox + snake.food[0] * s + s - 1, oy + snake.food[1] * s + s - 1, 0xFFE53935);
        for (int[] p : snake.body)
            g.fill(ox + p[0] * s, oy + p[1] * s, ox + p[0] * s + s - 1, oy + p[1] * s + s - 1, 0xFF66BB6A);
    }

    /** Normal: Oberflaeche. Y-Modus: erster feste Block ab Kopfhoehe nach unten (Hoehlenkarte). */
    private void scanMap() {
        var level = minecraft.level;
        var player = minecraft.player;
        if (level == null || player == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int ix = 0; ix < 36; ix++) for (int iz = 0; iz < 36; iz++) {
            int x = player.getBlockX() + (ix - 18) * 2, z = player.getBlockZ() + (iz - 18) * 2;
            int color = 0xFF000000;
            if (level.hasChunk(x >> 4, z >> 4)) {
                boolean cave = HandyMod.config.caveMap;
                int start = cave ? player.getBlockY() + 1 : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                int end = Math.max(level.getMinY(), start - (cave ? 16 : 32));
                for (int y = start; y >= end; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    MapColor mc = state.getMapColor(level, pos);
                    if (mc == MapColor.NONE) continue;
                    // Waende auf Kopfhoehe dunkel, tiefere Boeden immer dunkler
                    double shade = !cave ? 1.0 : y >= start ? 0.35 : Math.max(0.3, 1.0 - (start - 2 - y) * 0.06);
                    shade = Math.min(1.0, shade);
                    int r = (int) (((mc.col >> 16) & 255) * shade);
                    int gr = (int) (((mc.col >> 8) & 255) * shade);
                    int b = (int) ((mc.col & 255) * shade);
                    color = 0xFF000000 | r << 16 | gr << 8 | b;
                    break;
                }
            }
            mapPixels[ix + iz * 36] = color;
        }
    }

    private void renderMap(GuiGraphicsExtractor g) {
        var p = minecraft.player;
        if (p == null) return;
        int ox = left + 8, oy = top + 20;
        for (int i = 0; i < mapPixels.length; i++) {
            int x = ox + (i % 36) * 4, y = oy + (i / 36) * 4;
            g.fill(x, y, x + 4, y + 4, mapPixels[i]);
        }
        g.fill(ox + 71, oy + 71, ox + 75, oy + 75, 0xFFFF1744);
        g.text(font, "X " + p.getBlockX() + " Y " + p.getBlockY() + " Z " + p.getBlockZ(), left + 8, top + 6, 0xFFFFFFFF);
        g.text(font, "Norden oben", left + 8, top + 170, 0xFFAAAAAA);
    }

    private void loadPhotos() {
        try (var s = Files.list(Config.PHOTOS)) {
            photos = s.filter(f -> f.toString().endsWith(".png")).sorted(Comparator.reverseOrder()).toList();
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
        try { Files.deleteIfExists(photos.get(photoIndex)); } catch (Exception e) { return; }
        loadPhotos();
    }

    private void renderPhoto(GuiGraphicsExtractor g) {
        if (photo == null) {
            g.centeredText(font, "Keine Fotos", left + W / 2, top + 90, 0xFFFFFFFF);
            return;
        }
        float scale = Math.min((W - 8f) / photo.w, 170f / photo.h);
        int w = (int) (photo.w * scale), h = (int) (photo.h * scale);
        g.centeredText(font, (photoIndex + 1) + " / " + photos.size(), left + W / 2, top + 6, 0xFFFFFFFF);
        g.blit(RenderPipelines.GUI_TEXTURED, photo.id, left + (W - w) / 2, top + 22, 0, 0, w, h, photo.w, photo.h, photo.w, photo.h);
    }

    private Image loadImage(Path file, String key) {
        if (!Files.exists(file)) return null;
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage img = NativeImage.read(in);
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
        release(photo);
        release(wallpaper);
        photo = null;
        wallpaper = null;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
