package de.handymod;

import com.google.gson.Gson;
import java.nio.file.*;
import java.util.*;

/** Wegpunkte, getrennt nach Welt/Server und Dimension. */
public final class Waypoints {
    public static class Point {
        public String world, dim, name;
        public int x, y, z;
    }

    private static final Path FILE = Config.DIR.resolve("wegpunkte.json");
    private static List<Point> all;

    private Waypoints() {}

    public static List<Point> all() {
        if (all == null) {
            all = new ArrayList<>();
            try {
                if (Files.exists(FILE)) {
                    Point[] read = new Gson().fromJson(Files.readString(FILE), Point[].class);
                    if (read != null) all.addAll(Arrays.asList(read));
                }
            } catch (Exception e) { System.err.println("HandyMod: Wegpunkte " + e); }
        }
        return all;
    }

    public static void add(Point p) { all().add(p); save(); }

    public static void remove(Point p) { all().remove(p); save(); }

    private static void save() {
        try { Files.writeString(FILE, new Gson().toJson(all)); }
        catch (Exception e) { System.err.println("HandyMod: Wegpunkte " + e); }
    }
}
