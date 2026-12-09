package main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central place for map-to-map teleports.
 * A Portal is a tile on one map that sends the player to a spawn tile on another map.
 * Add portals in registerDefaults(), or from anywhere with gp.mapManager.addPortal(...).
 * Map paths are the same strings TileManager uses, e.g. "/maps/Landfill.txt".
 */
public class MapManager {

    public static final class Portal {
        public final String sourceMap;
        public final int col, row;               // source tile
        public final String destMap;
        public final int destCol, destRow;       // spawn tile on the destination map

        public Portal(String sourceMap, int col, int row,
                      String destMap, int destCol, int destRow) {
            this.sourceMap = sourceMap;
            this.col = col;
            this.row = row;
            this.destMap = destMap;
            this.destCol = destCol;
            this.destRow = destRow;
        }
    }

    // Ticks after a teleport during which portals are ignored (30 ticks = 0.5 s)
    private static final int TRANSITION_COOLDOWN = 30;

    // Boss fight gate: the arena portal stays sealed until the "Trash or scrap" quest
    // has been completed this many times. Set to 0 to turn the lock off.
    private static final String BOSS_MAP = "/maps/BossArena.txt";
    private static final String BOSS_MUSIC = "BossBattle.wav";     // plays in the boss arena
    private static final String NORMAL_MUSIC = "Battle01.wav";     // plays everywhere else (same as GamePanel's default)
    private static final int BOSS_QUEST_COMPLETIONS_NEEDED = 1;

    private final GamePanel gp;
    private final Map<String, List<Portal>> portals = new HashMap<>();
    private volatile Portal pending;      // set by the key handler, applied on the game thread
    private int cooldownTimer = 0;

    private final MapTransitions transitions;

    public MapManager(GamePanel gp) {
        this.gp = gp;
        this.transitions = new MapTransitions(gp);
        registerDefaults();
    }

    // ===== PORTAL REGISTRY =====

    // PLACEHOLDER test portals. Replace or extend with your real doors / exits.
    private void registerDefaults() {
        addLink("/maps/RuinedTown.txt", 8, 10, 10, 10,
                "/maps/Landfill.txt", 12, 10, 12, 12);
        // Swamp <-> Ruined Town (Ruined Town already links to Landfill above)
        addLink("/maps/TheSwamp.txt", 8, 12, 8, 14,
                "/maps/RuinedTown.txt", 36, 12, 34, 12);
        // Boss arena: portal 2 tiles east of the Swamp start, arena exit at its bottom-middle
        addLink("/maps/TheSwamp.txt", 12, 10, 12, 12,
                "/maps/BossArena.txt", 22, 27, 22, 25);
    }

    public void addPortal(String sourceMap, int col, int row,
                          String destMap, int destCol, int destRow) {
        if (sourceMap == null || destMap == null) {
            throw new IllegalArgumentException("Portal maps are required");
        }
        portals.computeIfAbsent(sourceMap, k -> new ArrayList<>())
                .add(new Portal(sourceMap, col, row, destMap, destCol, destRow));
    }

    // Two portals that lead to each other.
    // aCol/aRow = portal tile on map A, aSpawnCol/aSpawnRow = where you land on A when coming back.
    public void addLink(String mapA, int aCol, int aRow, int aSpawnCol, int aSpawnRow,
                        String mapB, int bCol, int bRow, int bSpawnCol, int bSpawnRow) {
        addPortal(mapA, aCol, aRow, mapB, bSpawnCol, bSpawnRow);
        addPortal(mapB, bCol, bRow, mapA, aSpawnCol, aSpawnRow);
    }

    // ===== INTERACTION =====

    // Portal within one tile of the player on the current map, or null.
    private Portal findNearby() {
        List<Portal> list = portals.get(gp.tileM.currentMapPath);
        if (list == null) return null;
        int ts = gp.tileSize;
        for (Portal p : list) {
            long dx = gp.Player.centerX() - (p.col * ts + ts / 2);
            long dy = gp.Player.centerY() - (p.row * ts + ts / 2);
            if (dx * dx + dy * dy <= (long) ts * ts) return p;
        }
        return null;
    }

    // Call when the player presses the interact key. Returns true if a teleport was queued.
    public boolean tryInteract() {
        if (cooldownTimer > 0 || pending != null || transitions.isActive()) return false;
        Portal p = findNearby();
        if (p == null) return false;

        // Portals into the boss arena are locked and need a confirmation
        if (BOSS_MAP.equals(p.destMap)) {
            if (gp.quest.timesCompleted < BOSS_QUEST_COMPLETIONS_NEEDED) {
                gp.dialogue.start(new Conversation(
                        new Conversation.Line("Sealed Portal", "A terrifying aura leaks out of this portal. You are not ready yet."),
                        new Conversation.Line("Sealed Portal", "Finish the \"" + Quest.NAME + "\" quest at least once (collect "
                                + Quest.REQUIRED + " pieces) to open it.")));
                return true;
            }
            gp.confirmPrompt.show("WARNING", "You are about to fight the boss. Do you want to enter?",
                    () -> beginTeleport(p));
            return true;
        }

        beginTeleport(p);
        return true;
    }

    // fade out, teleport at full black, fade back in
    private void beginTeleport(Portal p) {
        pending = p;
        transitions.start(() -> {
            Portal target = pending;
            pending = null;
            if (target != null) teleport(target);
        });
    }

    // Call once per update (game thread). Runs a queued teleport.
    public void update() {
        if (cooldownTimer > 0) cooldownTimer--;
        transitions.update();
    }

    // Call this LAST in GamePanel's paintComponent so the fade covers everything.
    public void drawFade(Graphics2D g2) {
        transitions.draw(g2);
    }

    private void teleport(Portal p) {
        if (getClass().getResource(p.destMap) == null) {
            System.err.println("MapManager: destination map not found: " + p.destMap);
            return;
        }
        boolean wasBossArena = BOSS_MAP.equals(gp.tileM.currentMapPath);
        gp.tileM.loadMap(p.destMap);
        if (!p.destMap.equals(gp.tileM.currentMapPath)) {
            System.err.println("MapManager: failed to load " + p.destMap);
            return;
        }

        gp.Player.placeOnTile(gp, p.destCol, p.destRow);
        gp.Player.ghosts.clear();
        gp.Player.updateCamera();

        gp.enemyM.enemies.clear();
        gp.enemyM.projectiles.clear();
        gp.enemyM.magicProjectiles.clear();

        // Music: boss theme in the arena, back to the normal theme when leaving it
        if (BOSS_MAP.equals(p.destMap)) {
            gp.music.play(BOSS_MUSIC);
        } else if (wasBossArena) {
            gp.music.play(NORMAL_MUSIC);
        }

        cooldownTimer = TRANSITION_COOLDOWN;
    }

    // ===== DRAWING =====

    // Marker on each portal of the current map, plus a prompt when the player is close.
    public void draw(Graphics2D g2) {
        List<Portal> list = portals.get(gp.tileM.currentMapPath);
        if (list == null) return;
        int ts = gp.tileSize;
        Portal near = findNearby();

        for (Portal p : list) {
            int cx = p.col * ts + ts / 2 - gp.Player.camX;
            int cy = p.row * ts + ts / 2 - gp.Player.camY;
            if (cx < -ts || cx > gp.screenWidth + ts || cy < -ts || cy > gp.screenHeight + ts) continue;

            int r = ts / 3;
            int[] xs = {cx, cx + r, cx, cx - r};
            int[] ys = {cy - r, cy, cy + r, cy};
            g2.setColor(new Color(244, 210, 112, 120));
            g2.fillPolygon(xs, ys, 4);
            g2.setColor(new Color(244, 210, 112));
            g2.setStroke(new BasicStroke(2));
            g2.drawPolygon(xs, ys, 4);
            g2.setStroke(new BasicStroke(1));

            if (p == near && cooldownTimer <= 0) {
                g2.setFont(gp.ui.fontSmall);
                FontMetrics fm = g2.getFontMetrics();
                String prompt = "E: Enter";
                g2.setColor(new Color(0, 0, 0, 200));
                g2.drawString(prompt, cx - fm.stringWidth(prompt) / 2 + 1, cy - ts / 2 + 1);
                g2.setColor(Color.WHITE);
                g2.drawString(prompt, cx - fm.stringWidth(prompt) / 2, cy - ts / 2);
            }
        }
    }
}