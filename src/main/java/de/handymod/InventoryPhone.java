package de.handymod;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Kleines Handy im Inventar: am Rand ziehen zum Verschieben, innen klicken zum Oeffnen. */
public final class InventoryPhone {
    private InventoryPhone() {}

    private static final int W = 62, H = 100, EDGE = 8;
    private static boolean pressed, dragging;
    private static double grabX, grabY;

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen)) return;
            pressed = false;
            dragging = false;

            ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, delta) -> {
                if (!HandyMod.config.inventoryPhone) return;
                int x = x(width), y = y(height);
                boolean edge = inside(mouseX, mouseY, x, y) && onEdge(mouseX, mouseY, x, y);
                g.fill(x, y, x + W, y + H, dragging || edge ? 0xFFFFD54F : 0xFF8A8F9C);   // Rand = Griff
                g.fill(x + 3, y + 3, x + W - 3, y + H - 3, 0xFF07070A);
                g.fillGradient(x + EDGE, y + EDGE, x + W - EDGE, y + H - EDGE, 0xFF3A2D7D, 0xFF0E1030);
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                g.centeredText(client.font, time, x + W / 2, y + 22, 0xFFFFFFFF);
                g.centeredText(client.font, "Öffnen", x + W / 2, y + 62, 0xFF80D8FF);
            });

            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (!HandyMod.config.inventoryPhone || event.button() != 0) return true;
                int x = x(width), y = y(height);
                if (!inside(event.x(), event.y(), x, y)) return true;
                pressed = true;
                if (onEdge(event.x(), event.y(), x, y)) {
                    dragging = true;
                    grabX = event.x() - x;
                    grabY = event.y() - y;
                }
                return false;
            });

            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> {
                if (!dragging) return !pressed;
                HandyMod.config.invX = (int) (event.x() - grabX);
                HandyMod.config.invY = (int) (event.y() - grabY);
                return false;
            });

            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                if (!pressed) return true;
                if (dragging) HandyMod.config.save();
                else if (inside(event.x(), event.y(), x(width), y(height))) open(client);
                pressed = false;
                dragging = false;
                return false;
            });
        });
    }

    private static void open(Minecraft mc) {
        mc.execute(() -> {
            if (mc.player == null) return;
            mc.player.closeContainer();
            mc.setScreen(new PhoneScreen());
        });
    }

    private static int x(int width) {
        int x = HandyMod.config.invX < 0 ? width - W - 8 : HandyMod.config.invX;
        return Math.max(0, Math.min(width - W, x));
    }

    private static int y(int height) {
        int y = HandyMod.config.invY < 0 ? (height - H) / 2 : HandyMod.config.invY;
        return Math.max(0, Math.min(height - H, y));
    }

    private static boolean inside(double mx, double my, int x, int y) {
        return mx >= x && mx < x + W && my >= y && my < y + H;
    }

    private static boolean onEdge(double mx, double my, int x, int y) {
        return mx < x + EDGE || mx >= x + W - EDGE || my < y + EDGE || my >= y + H - EDGE;
    }
}
