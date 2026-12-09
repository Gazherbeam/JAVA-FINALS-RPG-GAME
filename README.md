# JAVA RPG GAME

A 2D top-down action RPG written in Java (Swing). Clean up the trash-filled world, collect gear,
and take down the Trash Dragon.

**GitHub:** https://github.com/Gazherbeam/JAVA-FINALS-RPG-GAME

---

## How to run

### Requirements
- **Java JDK 17 or newer** (the project is set up with JDK 22). Check with `java -version`.
- No other libraries needed.

### Option 1: IntelliJ IDEA (easiest)
1. Download the repo (**Code > Download ZIP** on GitHub) and unzip it, or run
   `git clone https://github.com/YOUR-USERNAME/YOUR-REPO-NAME.git`.
2. In IntelliJ, choose **File > Open** and select the project folder.
3. Set the project SDK to your JDK (**File > Project Structure > Project > SDK**).
4. Make sure `res` is marked as a **Resources Root** and `src` as a **Sources Root**
   (right-click the folder > **Mark Directory as**). This is already set in the included `.iml` file.
5. Open `src/main/Main.java` and press the green **Run** button.

### Option 2: Command line
Run these from the project's root folder (the one containing `src` and `res`).

**Windows (Command Prompt):**
```
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp "out;res" main.Main
```

**macOS / Linux:**
```
javac -d out $(find src -name "*.java")
java -cp out:res main.Main
```

> The game loads its images, sounds and maps from the `res` folder, so `res` must be on the
> classpath (the `-cp` part above). If you only see colored squares or no sound, that is usually the cause.

---

## Controls

| Key | Action |
|-----|--------|
| Arrow keys | Move |
| **Z** | Attack |
| **X / C / V** | Cast spells (quick slots) |
| **E** | Interact (talk, read signs, use portals) |
| **Enter** / **J** | Confirm |
| **Esc** | Back / cancel |
| **I** | Open the menu (inventory, equipment, spells, journal) |
| H / G | Test damage / test heal (debug keys) |

## How to play
- Defeat enemies to gain XP, scrap, and a 20% chance of equipment drops.
- Complete the **"Trash or scrap"** quest at least once to unlock the boss portal.
- Travel between maps with portals (stand next to one and press **E**):
  Swamp <-> Ruined Town <-> Landfill. The **boss arena** portal is in the Swamp, just east of where you start.
- Defeat the Trash Dragon to see the ending.

## Project structure
```
src/main/     game loop, UI, menus, dialogue, quests, equipment, ending
src/entity/   player, enemies, projectiles
src/tile/     tile maps, portals, map transitions
res/          maps, sprites, fonts, audio
```
