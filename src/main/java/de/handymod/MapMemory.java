package de.handymod;

import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;

/** Merkt sich die Oberflaeche aller Chunks in deiner Naehe, pro Welt und Dimension. */
public final class MapMemory {
    private MapMemory() {}

    private static MapStore store = new MapStore();
    private static Path file;
    private static Object level;
    private static int next, ticks;

    public static int color(int x, int z) { return store.get(x, z); }

    public static void tick(Minecraft mc) {
        if (mc.level != level) {                       // Welt, Server oder Dimension gewechselt
            save();
            level = mc.level;
            file = null;
            store = new MapStore();
        }
        if (mc.level == null || mc.player == null || !HandyMod.config.rememberMap) return;
        if (file == null) {
            var own = mc.getSingleplayerServer();
            var other = mc.getCurrentServer();
            String world = own != null ? "welt_" + own.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName()
                    : other != null ? "server_" + other.ip.toLowerCase(Locale.ROOT) : null;
            if (world == null) return;
            String name = (world + "_" + mc.level.dimension().identifier().getPath()).replaceAll("[^\\p{L}\\p{N}._-]", "_");
            file = Config.DIR.resolve("karten").resolve(name + ".dat");
            store = MapStore.read(file);
        }
        // pro Tick 4 Chunks im Umkreis auffrischen
        int radius = 7, side = radius * 2 + 1;
        int px = mc.player.getBlockX() >> 4, pz = mc.player.getBlockZ() >> 4;
        for (int n = 0; n < 4; n++) {
            next = (next + 1) % (side * side);
            int cx = px + next % side - radius, cz = pz + next / side - radius;
            if (mc.level.hasChunk(cx, cz)) scan(mc, cx, cz);
        }
        if (++ticks >= 1200) { ticks = 0; save(); }    // jede Minute speichern
    }

    private static void scan(Minecraft mc, int cx, int cz) {
        var world = mc.level;
        int[] colors = new int[256];
        boolean any = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
            int x = cx * 16 + dx, z = cz * 16 + dz;
            int start = world.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            for (int y = start; y >= Math.max(world.getMinY(), start - 32); y--) {
                var state = world.getBlockState(pos.set(x, y, z));
                MapColor color = state.getMapColor(world, pos);
                if (color == MapColor.NONE) continue;
                colors[dz * 16 + dx] = 0xFF000000 | color.col;
                any = true;
                break;
            }
        }
        if (any) store.put(cx, cz, colors);            // noch leere Chunks ueberschreiben nichts
    }

    public static void save() {
        if (file == null || !store.dirty) return;
        Path target = file;
        var data = store.snapshot();
        CompletableFuture.runAsync(() -> write(target, data));
    }

    /** Beim Beenden sofort schreiben. */
    public static void saveNow() {
        if (file != null && store.dirty) write(file, store.snapshot());
    }

    private static void write(Path target, java.util.Map<Long, int[]> data) {
        try { MapStore.write(target, data); }
        catch (Exception e) { System.err.println("HandyMod: Karte " + e); }
    }
}
