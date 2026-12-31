package de.handymod;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Das Handy im Inventar: am Rand halten zum Verschieben, Mausrad aendert die Groesse. */
public final class InventoryPhone {
    private InventoryPhone() {}

    // Handy samt Rahmen in Zeichen-Koordinaten: x -7..169, y -15..237
    private static final int BOX_W = 176, BOX_H = 252;
    private static boolean pressed, dragging;
    private static double grabX, grabY;
    private static PhoneScreen.Image wallpaper;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return;
            HandyMod.config.layout = Apps.normalize(HandyMod.config.layout);
            pressed = false;
            dragging = false;
            if (HandyMod.config.inventoryPhone)
                wallpaper = PhoneScreen.loadImage(client, Config.DIR.resolve("hintergrund.png"), "inventar");

            ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, delta) -> {
                if (!HandyMod.config.inventoryPhone) return;
                if (dragging) {                       // Handy folgt der Maus
                    HandyMod.config.invX = (int) (mouseX - grabX);
                    HandyMod.config.invY = (int) (mouseY - grabY);
                }
                float f = factor(height);
                int x = x(width, f), y = y(height, f);
                g.pose().pushMatrix();
                g.pose().translate(x + 7 * f, y + 15 * f);
                g.pose().scale(f, f);
                PhoneScreen.drawPreview(g, client.font, wallpaper, client.getUser().getName());
                g.pose().popMatrix();
            });

            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (!HandyMod.config.inventoryPhone || event.button() != 0) return true;
                float f = factor(height);
                int x = x(width, f), y = y(height, f);
                if (!inside(event.x(), event.y(), x, y, f)) return true;
                pressed = true;
                double edge = Math.max(8, 14 * f);
                if (event.x() < x + edge || event.x() >= x + BOX_W * f - edge
                        || event.y() < y + edge || event.y() >= y + BOX_H * f - edge) {
                    dragging = true;
                    grabX = event.x() - x;
                    grabY = event.y() - y;
                }
                return false;
            });

            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> !pressed);

            ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, horizontal, vertical) -> {
                if (!HandyMod.config.inventoryPhone || vertical == 0) return true;
                float f = factor(height);
                if (!dragging && !inside(mouseX, mouseY, x(width, f), y(height, f), f)) return true;
                HandyMod.config.invScale = Math.max(30, Math.min(100, HandyMod.config.invScale + (vertical > 0 ? 5 : -5)));
                HandyMod.config.save();
                return false;
            });

            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                if (!pressed) return true;
                float f = factor(height);
                if (dragging) HandyMod.config.save();
                else if (inside(event.x(), event.y(), x(width, f), y(height, f), f))
                    open(client, screen, PhoneScreen.previewApp((event.x() - x(width, f)) / f - 7, (event.y() - y(height, f)) / f - 15));
                pressed = false;
                dragging = false;
                return false;
            });
        });
    }

    private static void open(Minecraft mc, Screen inventory, int app) {
        mc.execute(() -> {
            // nicht oeffnen, solange ein Gegenstand an der Maus haengt
            if (mc.player == null || !mc.player.containerMenu.getCarried().isEmpty()) return;
            mc.setScreen(new PhoneScreen(inventory, app));
        });
    }

    static float factor(int height) {
        return Math.min(HandyMod.config.invScale / 100f, height / (float) BOX_H);
    }

    static int x(int width, float f) {
        int x = HandyMod.config.invX < 0 ? 4 : HandyMod.config.invX;
        return Math.max(0, Math.min(width - (int) (BOX_W * f), x));
    }

    static int y(int height, float f) {
        int y = HandyMod.config.invY < 0 ? (height - (int) (BOX_H * f)) / 2 : HandyMod.config.invY;
        return Math.max(0, Math.min(height - (int) (BOX_H * f), y));
    }

    private static boolean inside(double mx, double my, int x, int y, float f) {
        return mx >= x && mx < x + BOX_W * f && my >= y && my < y + BOX_H * f;
    }
}
