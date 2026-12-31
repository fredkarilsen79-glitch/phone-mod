package de.handymod;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Alle Einstellungen an einem Ort, erreichbar ueber Mod Menu. */
public class ConfigScreen extends Screen {
    private static final String[] POSITIONS = {"Links", "Mitte", "Rechts"};
    private static final String[] COLORS = {"Rot", "Gelb", "Blau", "Grün", "Lila", "Weiß"};

    private final Screen parent;
    private EditBox server, code;
    private int count;

    public ConfigScreen(Screen parent) {
        super(Component.literal("HandyMod Einstellungen"));
        this.parent = parent;
    }

    private static String on(boolean b) { return b ? "AN" : "AUS"; }

    @Override
    protected void init() {
        Config c = HandyMod.config;
        count = 0;
        option(() -> "Position: " + POSITIONS[Math.floorMod(c.phonePos, 3)], () -> c.phonePos = Math.floorMod(c.phonePos + 1, 3));
        option(() -> "Größe: " + c.phoneScale + "%", () -> c.phoneScale = c.phoneScale >= 130 ? 60 : c.phoneScale + 10);
        option(() -> "Handy im Inventar: " + on(c.inventoryPhone), () -> c.inventoryPhone = !c.inventoryPhone);
        option(() -> "Inventar-Größe: " + c.invScale + "%", () -> c.invScale = c.invScale >= 100 ? 30 : Math.min(100, c.invScale + 10));
        option(() -> "Inventar: wieder links", () -> { c.invX = -1; c.invY = -1; });
        option(() -> "Laufen am Handy: " + on(c.walk), () -> c.walk = !c.walk);
        option(() -> "Hintergrund: " + (c.background == 5 ? "eigenes Bild" : "Farbe " + (c.background + 1)), () -> c.background = (c.background + 1) % 6);
        option(() -> "Karte: " + (c.caveMap ? "Höhle" : "Oben"), () -> c.caveMap = !c.caveMap);
        option(() -> "Kartenfarbe: " + COLORS[Math.floorMod(c.markColor, COLORS.length)], () -> c.markColor = Math.floorMod(c.markColor + 1, COLORS.length));
        option(() -> "Taschenlampe: " + on(c.lamp), () -> c.lamp = !c.lamp);
        option(() -> "Lampe: " + (c.lampFullbright ? "Fullbright" : "Realistisch"), () -> c.lampFullbright = !c.lampFullbright);
        option(() -> "Fackel in Hand: " + on(c.handLight), () -> c.handLight = !c.handLight);
        option(() -> "Karte merken: " + on(c.rememberMap), () -> c.rememberMap = !c.rememberMap);
        option(() -> "Wegpunkt-TP: " + on(c.waypointTp), () -> c.waypointTp = !c.waypointTp);
        option(() -> "Apps neu anordnen", () -> c.layout = Apps.normalize(compact(c.layout)));

        int y = 30 + (count + 1) / 2 * 21 + 3;
        server = box(width / 2 - 155, y, 200, 200, c.server, "Chat-Server (URL)");
        code = box(width / 2 + 50, y, 105, 64, c.code, "Code");
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(width / 2 - 75, y + 21, 150, 20).build());
    }

    /** Alle geladenen Apps ohne Luecken nach vorne. */
    private static int[] compact(int[] layout) {
        return java.util.Arrays.stream(Apps.normalize(layout)).filter(id -> id >= 0).toArray();
    }

    private void option(Supplier<String> label, Runnable change) {
        int i = count++;
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            HandyMod.config.save();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 155 + (i % 2) * 160, 30 + (i / 2) * 21, 150, 20).build());
    }

    private EditBox box(int x, int y, int w, int max, String value, String hint) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint));
        b.setMaxLength(max);
        b.setValue(value);
        b.setHint(Component.literal(hint));
        return addRenderableWidget(b);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        Config c = HandyMod.config;
        String url = server.getValue().trim(), secret = code.getValue();
        boolean changed = !url.equals(c.server) || !secret.equals(c.code);
        c.server = url;
        c.code = secret;
        c.save();
        if (changed) HandyMod.reconnect(minecraft);
        minecraft.setScreen(parent);
    }
}
