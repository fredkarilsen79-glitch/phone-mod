# HandyMod (Fabric, Minecraft Java 26.1.2)

Status: Server, chat connection, and game logic are tested. The mod itself has NOT yet been compiled or tested in-game. Send the error message if any build errors occur.

## 1. Building the Mod
Without local installation: Create a new GitHub repository, upload the entire contents of this folder (including the hidden `.github` folder), click on the workflow run under "Actions", and download `handymod-jar`.

On PC: Install Java 25 (JDK) and Gradle 9.4.0, then run `gradle build` inside the folder. The JAR is named `handymod-1.0.0.jar` and will be located in `build/libs`.

## 2. Installation
Install Fabric Loader and Fabric API for 26.1.2, then place the JAR into your `mods` folder. Only you need the mod; the Minecraft server does not need it. Some servers prohibit mods like cave maps: read the server rules beforehand.

## 3. Chat Server
Run `node server/server.js` (Node 18 or newer). To play with friends over the internet, host it on a server or VPS with HTTPS. Setting `CODE=secret` restricts access to people who know the code.
In the phone under "Settings", enter the server address (e.g., `http://localhost:8080`) and click "Connect". Everyone who wants to chat together must use the same address.

Note: The server does not verify whether a Minecraft username actually belongs to you. Use only with friends (set a code). The server operator can read all messages.

## Controls & Features
- Open phone: `H` (rebindable in Minecraft Controls)
- Walk with phone open: Enable under "Settings" (prohibited on many servers!)
- Chat: Click "To: all" to message a specific player privately
- Snake: `WASD` or Arrow keys
- Map: "Cave" mode displays the layer at your current elevation
- Photos folder: `config/handymod/fotos`
- Custom wallpaper: Place a PNG at `config/handymod/hintergrund.png`
- Selfie: Camera -> "Selfie"
- Send photo: Select a recipient in Chat, then click "Send" in the Gallery. Click `[View photo]` in Chat to open it.
- Set photo as wallpaper: Gallery -> "Wallpaper"
- Built-in Games: Snake, Flier, Bricks, Mines, Connect 4, 2048, Memory, Tic-Tac-Toe, Pong, Colors, Lights
- Map controls: Mouse wheel = Zoom, Click & drag = Pan, "Center" = Snap back to player
- Map in Singleplayer: Enter block name (e.g., `diamond`) and click "Go"; `Y -` / `Y +` = Adjust elevation slice
- Shop (Donut SMP only): Searching runs `/ah`, selling runs `/ah sell` with the item in your main hand
- Calculator: Open the "Calc" app
- Custom images (PNG, JPG, BMP, GIF): Place in `config/handymod/fotos` (Gallery -> "Folder")
- Waypoints: Map -> "Points", enter a name and click `+`
- Teleport (Singleplayer only, disabled by default): Settings -> "Waypoint TP: ON", then click "TP" next to a waypoint
- Phone position: Settings -> "Position" (Left, Center, Right)
- Inventory Phone: Settings -> "In Inventory: ON"; drag by the outer frame to move, click inside to open
- Scale: Settings -> "Size"; in the inventory, scroll the mouse wheel while hovering over the phone
- World Seed (Singleplayer only): Notes -> "Save Seed" (also copies to clipboard)
- App Store: Install or uninstall apps. Home screen: Drag apps with the mouse, drag to the screen edge to switch pages, scroll mouse wheel to flip pages
- Inventory shortcut: Clicking an app opens the full phone directly to that app; clicking outside closes back to the inventory
- Settings are also accessible via Mod Menu -> HandyMod -> Gear icon
- Installed apps and slot positions are saved in `config/handymod/config.json`
- Explored chunks remain saved on the surface map (shaded darker), stored in `config/handymod/karten`
- Flashlight: Install "Lamp" from the Store. Choose Realistic or Fullbright; holding a torch or light-emitting block also emits client-side light
- Extra Store Apps: Clock, Dice, Nether, Lamp, Status, Armor, Build, Storage
