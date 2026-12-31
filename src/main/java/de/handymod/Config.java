package de.handymod;

import com.google.gson.Gson;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public String server = "";
    public String code = "";
    public int background = 0;       // 0-4 Farben, 5 = eigenes Bild
    public boolean caveMap = false;
    public int[] layout;                      // App-Plaetze auf den Seiten
    public boolean rememberMap = true;        // besuchte Chunks auf der Karte merken
    public boolean lamp = false;              // Taschenlampe an
    public boolean lampFullbright = false;    // false = realistisch
    public boolean handLight = true;          // Fackel in der Hand leuchtet
    public int[] death;                       // letzter Tod: x, y, z
    public int homePage;                      // zuletzt offene Seite
    public int markColor = 0;
    public int phonePos = 1;                  // 0 links, 1 Mitte, 2 rechts
    public boolean inventoryPhone = false;    // kleines Handy im Inventar
    public int invX = -1, invY = -1;          // seine Position (-1 = links)
    public int invScale = 55;                 // Groesse im Inventar in Prozent
    public int phoneScale = 100;              // Groesse ausserhalb in Prozent
    public boolean waypointTp = false;   // Teleport zu Wegpunkten (nur Einzelspieler)
    public int snakeBest, flierBest, breakoutBest, best2048;
    public boolean walk = false;    // Laufen mit offenem Handy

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
