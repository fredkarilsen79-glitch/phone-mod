package de.handymod;

import com.google.gson.Gson;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public String server = "";
    public String code = "";
    public int background = 0;       // 0-4 Farben, 5 = eigenes Bild
    public boolean caveMap = false;
    public int markColor = 0;
    public boolean walk = false;     // Laufen mit offenem Handy
    public boolean leftHand = false; // Handy unten links (wie in der linken Hand)
    public boolean mapAction = false;// Umschauen & Abbauen während Map offen ist
    public int scale = 0;            // 0 = 100%, 1 = 85%, 2 = 70%, 3 = 55%

    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("handymod");
    public static final Path PHOTOS = DIR.resolve("fotos");

    public static Config load() {
        try {
            Files.createDirectories(PHOTOS);
            Path f = DIR.resolve("config.json");
            if (Files.exists(f)) {
                Config c = new Gson().fromJson(Files.readString(f), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) { System.err.println("HandyMod: Config " + e); }
        return new Config();
    }

    public void save() {
        try { Files.writeString(DIR.resolve("config.json"), new Gson().toJson(this)); }
        catch (Exception e) { System.err.println("HandyMod: Config " + e); }
    }
}
