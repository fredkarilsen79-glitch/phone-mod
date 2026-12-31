package de.handymod;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Gemerkte Oberflaechenfarben: pro Chunk 16 x 16 Werte (0 = unbekannt). */
public class MapStore {
    private static final int MAX_CHUNKS = 40_000;
    private final LinkedHashMap<Long, int[]> chunks = new LinkedHashMap<>(16, 0.75f, false);
    public boolean dirty = false;

    private static long key(int cx, int cz) { return (long) cx << 32 | cz & 0xFFFFFFFFL; }

    public void put(int cx, int cz, int[] colors) {
        long k = key(cx, cz);
        if (Arrays.equals(chunks.get(k), colors)) return;
        chunks.remove(k);                        // neu hinten einsortieren
        chunks.put(k, colors);
        if (chunks.size() > MAX_CHUNKS) {        // den aeltesten vergessen
            Iterator<Long> it = chunks.keySet().iterator();
            it.next();
            it.remove();
        }
        dirty = true;
    }

    public int get(int x, int z) {
        int[] c = chunks.get(key(x >> 4, z >> 4));
        return c == null ? 0 : c[(z & 15) * 16 + (x & 15)];
    }

    public int size() { return chunks.size(); }

    /** Kopie zum Speichern im Hintergrund (die Felder werden nie nachtraeglich geaendert). */
    public Map<Long, int[]> snapshot() { dirty = false; return new LinkedHashMap<>(chunks); }

    public static synchronized void write(Path file, Map<Long, int[]> data) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp))))) {
            out.writeInt(data.size());
            for (var e : data.entrySet()) {
                out.writeLong(e.getKey());
                for (int v : e.getValue()) out.writeInt(v);
            }
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public static synchronized MapStore read(Path file) {
        MapStore store = new MapStore();
        if (!Files.exists(file)) return store;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file))))) {
            int n = Math.min(MAX_CHUNKS, in.readInt());
            for (int i = 0; i < n; i++) {
                long k = in.readLong();
                int[] c = new int[256];
                for (int j = 0; j < 256; j++) c[j] = in.readInt();
                store.chunks.put(k, c);
            }
        } catch (IOException e) { System.err.println("HandyMod: Karte " + e); }
        return store;
    }
}
