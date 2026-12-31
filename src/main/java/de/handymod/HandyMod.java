package de.handymod;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class HandyMod implements ClientModInitializer {
    public static Config config;
    public static final ChatClient chat = new ChatClient();

    private static boolean wasDead;
    private static int photoTicks = 0;
    private static boolean hudBefore;
    private static CameraType cameraBefore;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        InventoryPhone.register();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> MapMemory.saveNow());
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.handymod.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));
        final boolean[] started = {false};
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!started[0]) { started[0] = true; reconnect(mc); }
            while (open.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new PhoneScreen());
            tickPhoto(mc);
            MapMemory.tick(mc);
            Flashlight.tick(mc);
            boolean dead = mc.player != null && mc.player.isDeadOrDying();
            if (dead && !wasDead) {
                config.death = new int[]{mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()};
                config.save();
            }
            wasDead = dead;
        });
    }

    public static void reconnect(Minecraft mc) {
        chat.start(config.server, mc.getUser().getName(), config.code);
    }

    /** Closes phone, hides HUD, waits a few ticks, then takes a screenshot. */
    public static void takePhoto(Minecraft mc, boolean selfie) {
        if (photoTicks > 0) return;
        cameraBefore = mc.options.getCameraType();
        if (selfie) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        hudBefore = mc.options.hideGui;
        mc.options.hideGui = true;
        mc.setScreen(null);
        photoTicks = 10;
    }

    private static void tickPhoto(Minecraft mc) {
        if (photoTicks == 0 || --photoTicks > 0) return;
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> CompletableFuture.runAsync(() -> {
            try (image) {
                image.writeToFile(Config.PHOTOS.resolve("photo_" + System.currentTimeMillis() + ".png"));
            } catch (Exception e) {
                System.err.println("HandyMod: Photo " + e);
            }
        }));
        mc.options.hideGui = hudBefore;
        mc.options.setCameraType(cameraBefore);
        if (mc.player != null) mc.player.sendOverlayMessage(Component.literal("Photo saved"));
    }
}
