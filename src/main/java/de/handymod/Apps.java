package de.handymod;

import java.util.Arrays;

/** Liste aller Apps und ihre Plaetze auf den Seiten (9 pro Seite, -1 = leer). */
public final class Apps {
    private Apps() {}

    public static final String[] NAMES = {"Chat", "Spiele", "Karte", "Kamera", "Galerie", "Optionen", "Notizen", "Shop", "Rechner",
            "Store", "Uhr", "Würfel", "Nether", "Pong", "Farben", "Lichter",
            "Lampe", "Status", "Rüstung", "Bauen", "Lager"};
    public static final int SETTINGS = 5, STORE = 9, FIRST_EXTRA = 10, PER_PAGE = 9;

    /** Diese Nummern sind jetzt Spiele und keine eigenen Apps mehr. */
    public static boolean isGame(int id) { return id >= 13 && id <= 15; }

    public static boolean removable(int id) { return id != SETTINGS && id != STORE; }

    /** Repariert eine gespeicherte Anordnung: keine Doppelten, ganze Seiten, Store und Optionen immer da. */
    public static int[] normalize(int[] saved) {
        if (saved == null || saved.length == 0) saved = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9};
        int[] out = new int[Math.min(8, (saved.length + PER_PAGE - 1) / PER_PAGE) * PER_PAGE];
        Arrays.fill(out, -1);
        boolean[] seen = new boolean[NAMES.length];
        for (int i = 0; i < out.length && i < saved.length; i++) {
            int id = saved[i];
            if (id >= 0 && id < NAMES.length && !isGame(id) && !seen[id]) { out[i] = id; seen[id] = true; }
        }
        for (int id : new int[]{SETTINGS, STORE}) if (!seen[id]) out = install(out, id);
        return out;
    }

    public static boolean installed(int[] layout, int id) {
        for (int v : layout) if (v == id) return true;
        return false;
    }

    public static int[] install(int[] layout, int id) {
        if (installed(layout, id)) return layout;
        for (int i = 0; i < layout.length; i++) if (layout[i] < 0) { layout[i] = id; return layout; }
        int[] bigger = resize(layout, layout.length + PER_PAGE);
        bigger[layout.length] = id;
        return bigger;
    }

    public static void uninstall(int[] layout, int id) {
        if (!removable(id)) return;
        for (int i = 0; i < layout.length; i++) if (layout[i] == id) layout[i] = -1;
    }

    /** Verschiebt eine App; liegt am Ziel schon eine, tauschen die beiden. */
    public static int[] move(int[] layout, int from, int to) {
        if (from < 0 || from >= layout.length || to < 0 || to >= 8 * PER_PAGE) return layout;
        if (to >= layout.length) layout = resize(layout, (to / PER_PAGE + 1) * PER_PAGE);
        int t = layout[to];
        layout[to] = layout[from];
        layout[from] = t;
        return layout;
    }

    private static int[] resize(int[] a, int length) {
        int[] b = Arrays.copyOf(a, length);
        Arrays.fill(b, a.length, length, -1);
        return b;
    }
}
