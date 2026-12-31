# HandyMod (Fabric, Minecraft Java 26.1.2)

Stand: Server, Chat-Verbindung und Spiellogik sind getestet. Der Mod selbst wurde noch NICHT
kompiliert oder im Spiel ausprobiert. Bei Build-Fehlern die Meldung schicken.

## 1. Mod bauen
Ohne Installation: neues GitHub-Repository anlegen, den ganzen Inhalt dieses Ordners hochladen
(auch den versteckten Ordner `.github`), unter "Actions" auf den Lauf klicken und
`handymod-jar` herunterladen.

Am PC: Java 25 (JDK) und Gradle 9.4.0 installieren, im Ordner `gradle build`. Die JAR heißt `handymod-1.0.0.jar` und liegt in `build/libs`.

## 2. Installieren
Fabric Loader und Fabric API für 26.1.2 installieren, JAR in den Ordner `mods` legen.
Nur du brauchst den Mod, der Minecraft-Server nicht. Manche Server verbieten Mods wie
Höhlenkarten: vorher die Regeln lesen.

## 3. Chat-Server
`node server/server.js` (Node 18 oder neuer). Für Freunde über das Internet auf einem
Hoster oder VPS mit HTTPS laufen lassen. Mit `CODE=geheim` kommen nur Leute mit dem Code rein.
Im Handy unter "Optionen" die Adresse eintragen, z. B. `http://localhost:8080`, dann "Verbinden".
Alle, die miteinander chatten wollen, brauchen dieselbe Adresse.

Hinweis: Der Server prüft nicht, ob ein Minecraft-Name wirklich dir gehört. Nur mit Freunden
nutzen (Code setzen). Der Server-Betreiber kann alle Nachrichten lesen.

## Bedienung
- Handy öffnen: H (änderbar in der Steuerung)
- Laufen mit offenem Handy: unter "Optionen" einschalten (auf vielen Servern verboten!)
- Chat: auf "An: alle" klicken, um eine Person privat anzuschreiben
- Snake: WASD oder Pfeiltasten
- Karte: "Y-Modus: AN" zeigt die Ebene auf deiner Höhe
- Fotos: `config/handymod/fotos`
- Eigener Hintergrund: PNG als `config/handymod/hintergrund.png`
- Selfie: Kamera -> "Selfie"
- Foto verschicken: im Chat Empfänger wählen, dann in der Galerie "Senden". Im Chat auf "[Foto ansehen]" klicken.
- Foto als Hintergrund: Galerie -> "Hintergrund"
- Spiele: Snake, Tic-Tac-Toe, 2048, Memory
- Karte: Mausrad = Zoom, Maus ziehen = verschieben, "Mitte" = zurueck zu dir
- Karte im Einzelspieler: Blockname eingeben (z. B. diamond) und "Los"; "Y -" / "Y +" = andere Hoehe
- Shop (nur Donut SMP): suchen oeffnet /ah, verkaufen nutzt /ah sell mit dem Item in der Hand
- Neue Spiele: Flieger, Bloecke, Minensucher, Vier gewinnt
- Taschenrechner: App "Rechner"
- Eigene Bilder (PNG, JPG, BMP, GIF) in config/handymod/fotos legen (Galerie -> "Ordner")
- Wegpunkte: Karte -> "Punkte", Name eingeben und "+"
- Teleport (nur Einzelspieler, anfangs aus): Optionen -> "Wegpunkt-TP: AN", dann "TP" beim Wegpunkt
- Position: Optionen -> "Position" (Links, Mitte, Rechts)
- Handy im Inventar: Optionen -> "Im Inventar: AN"; am Rand halten zum Verschieben, innen klicken zum Oeffnen
- Groesse: Optionen -> "Größe"; im Inventar mit dem Mausrad ueber dem Handy
- Seed (nur eigene Welt): Notizen -> "Seed als Notiz" (wird auch kopiert)
- App Store: Apps laden/loeschen. Startseite: Apps mit der Maus ziehen, an den Rand = andere Seite, Mausrad = blaettern
- Inventar: auf eine App klicken oeffnet das volle Handy dort; daneben klicken = zurueck
- Einstellungen auch ueber Mod Menu -> HandyMod -> Zahnrad
- Geladene Apps und ihre Plaetze stehen in config/handymod/config.json
- Besuchte Chunks bleiben auf der Karte (dunkler), gespeichert in config/handymod/karten
- Taschenlampe: App "Lampe" (im Store laden). Realistisch oder Fullbright; Fackel in der Hand leuchtet
- Neue Apps im Store: Lampe, Status, Ruestung, Bauen, Lager
- Alle Spiele (auch Pong, Farben, Lichter) sind in der Spiele-App
