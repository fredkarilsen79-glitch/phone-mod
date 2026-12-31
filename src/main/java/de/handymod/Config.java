package de.handymod;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** All settings in one place, accessible via Mod Menu. */
public class ConfigScreen extends Screen {
    private static final String[] POSITIONS = {"Left", "Center", "Right"};
    private static final String[] COLORS = {"Red", "Yellow", "Blue", "Green", "Purple", "White"};

    private final Screen parent;
    private EditBox server, code;
    private int count;

    public ConfigScreen(Screen parent) {
        super(Component.literal("HandyMod Settings"));
        this.parent = parent;
    }

    private static String on(boolean b) { return b ? "ON" : "OFF"; }

    @Override
    protected void init() {
        Config c = HandyMod.config;
        count = 0;
        option(() -> "Position: " + POSITIONS[Math.floorMod(c.phonePos, 3)], () -> c.phonePos = Math.floorMod(c.phonePos + 1, 3));
        option(() -> "Scale: " + c.phoneScale + "%", () -> c.phoneScale = c.phoneScale >= 130 ? 60 : c.phoneScale + 10);
        option(() -> "Inventory Phone: " + on(c.inventoryPhone), () -> c.inventoryPhone = !c.inventoryPhone);
        option(() -> "Inventory Scale: " + c.invScale + "%", () -> c.invScale = c.invScale >= 100 ? 30 : Math.min(100, c.invScale + 10));
        option(() -> "Inventory: Reset Left", () -> { c.invX = -1; c.invY = -1; });
        option(() -> "Walk with Phone: " + on(c.walk), () -> c.walk = !c.walk);
        option(() -> "Wallpaper: " + (c.background == 5 ? "Custom Image" : "Color " + (c.background + 1)), () -> c.background = (c.background + 1) % 6);
        option(() -> "Map: " + (c.caveMap ? "Cave" : "Surface"), () -> c.caveMap = !c.caveMap);
        option(() -> "Marker Color: " + COLORS[Math.floorMod(c.markColor, COLORS.length)], () -> c.markColor = Math.floorMod(c.markColor + 1, COLORS.length));
        option(() -> "Flashlight: " + on(c.lamp), () -> c.lamp = !c.lamp);
        option(() -> "Lamp Mode: " + (c.lampFullbright ? "Fullbright" : "Realistic"), () -> c.lampFullbright = !c.lampFullbright);
        option(() -> "Torch in Hand: " + on(c.handLight), () -> c.handLight = !c.handLight);
        option(() -> "Remember Map: " + on(c.rememberMap), () -> c.rememberMap = !c.rememberMap);
        option(() -> "Waypoint TP: " + on(c.waypointTp), () -> c.waypointTp = !c.waypointTp);
        option(() -> "Rearrange Apps", () -> c.layout = Apps.normalize(compact(c.layout)));

        int y = 30 + (count + 1) / 2 * 21 + 3;
        server = box(width / 2 - 155, y, 200, 200, c.server, "Chat Server (URL)");
        code = box(width / 2 + 50, y, 105, 64, c.code, "Code");
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 75, y + 21, 150, 20).build());
    }

    /** Moves all installed apps forward without empty gaps. */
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
