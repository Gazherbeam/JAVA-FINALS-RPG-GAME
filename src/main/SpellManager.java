package main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import main.SpellList.Spell;
import main.SpellList.Effect;

public class SpellManager {

    private final GamePanel gp;

    private final Map<String, Spell> spells = new LinkedHashMap<>();

    // Quick-cast slots: X, C, V
    private final String[] quickBinds = new String[3];

    private final int[] cooldowns = new int[3];

    // Heavy Slam: how far it reaches (in pixels, from the player's centre) and its shockwave visual.
    private static final int SLAM_RADIUS = 110;
    private static final int SLAM_FLASH_TICKS = 18;
    private int slamTicks = 0;
    private int slamX, slamY;
    // Trash Spread: number of shots, total width of the cone, and how far each shot flies (in ticks).
    private static final int SCATTER_PELLETS = 5;
    private static final double SCATTER_CONE = Math.toRadians(50);
    private static final int SCATTER_RANGE = 30;

    public SpellManager(GamePanel gp) {
        this.gp = gp;

        for (Spell spell : SpellList.defaults()) {
            if (SpellList.unlockLevel(spell.id) <= gp.progression.level) {
                register(spell);
            }
        }

        quickBinds[0] = "dash";
        quickBinds[1] = "mend";
        quickBinds[2] = "arc_bolt";
    }

    public void register(Spell spell) {
        if (spell == null || spell.id == null
                || spell.id.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Spell and spell id are required"
            );
        }

        spells.put(spell.id, spell);
    }

    public List<Spell> getSpells() {
        return Collections.unmodifiableList(
                new ArrayList<>(spells.values())
        );
    }

    // Called after a level-up. Learns every spell unlocked at or below this level
    // and returns the newly learned ones (empty if there were none).
    public List<Spell> unlockForLevel(int level) {
        List<Spell> learned = new ArrayList<>();

        for (Spell spell : SpellList.defaults()) {
            if (!spells.containsKey(spell.id) && SpellList.unlockLevel(spell.id) <= level) {
                register(spell);
                learned.add(spell);
            }
        }

        return learned;
    }

    public Spell getSpell(String id) {
        return spells.get(id);
    }

    public Spell getBoundSpell(int slot) {
        if (slot < 0 || slot >= quickBinds.length) {
            return null;
        }

        return spells.get(quickBinds[slot]);
    }

    public String getBindName(int slot) {
        return new String[]{"X", "C", "V"}[slot];
    }

    public int getBindCount() {
        return quickBinds.length;
    }

    // Ticks left before the spell in this quick-cast slot can be used again (HUD uses this).
    public int getCooldown(int slot) {
        if (slot < 0 || slot >= cooldowns.length) {
            return 0;
        }

        return cooldowns[slot];
    }

    // Which quick-cast slot (0 = X, 1 = C, 2 = V) holds this spell, or -1 if it isn't bound.
    public int getBoundSlot(String spellId) {
        for (int i = 0; i < quickBinds.length; i++) {
            if (quickBinds[i] != null && quickBinds[i].equals(spellId)) {
                return i;
            }
        }

        return -1;
    }

    // Puts a spell on a quick-cast key. If it was already on another key,
    // the two keys swap spells so nothing is bound twice.
    public void bindSpell(String spellId, int slot) {
        if (!spells.containsKey(spellId) || slot < 0 || slot >= quickBinds.length) {
            return;
        }

        int oldSlot = getBoundSlot(spellId);
        String displaced = quickBinds[slot];

        quickBinds[slot] = spellId;

        if (oldSlot >= 0 && oldSlot != slot) {
            quickBinds[oldSlot] = displaced;
        }
    }

    // Empties a quick-cast key.
    public void clearBind(int slot) {
        if (slot < 0 || slot >= quickBinds.length) {
            return;
        }

        quickBinds[slot] = null;
    }

    public void assign(int spellIndex, int slot) {
        List<Spell> list = getSpells();

        if (spellIndex < 0 || spellIndex >= list.size()
                || slot < 0 || slot >= quickBinds.length) {
            return;
        }

        quickBinds[slot] = list.get(spellIndex).id;
    }

    public void update() {
        if (slamTicks > 0) {
            slamTicks--;
        }

        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) {
                cooldowns[i]--;
            }
        }
    }

    public boolean castBound(int slot) {
        Spell spell = getBoundSpell(slot);

        if (spell == null || cooldowns[slot] > 0) {
            return false;
        }

        if (gp.playerMP < spell.manaCost) {
            return false;
        }

        if (!apply(spell)) {
            return false;
        }

        gp.playerMP -= spell.manaCost;

        cooldowns[slot] = spell.cooldown;

        return true;
    }

    private boolean apply(Spell spell) {

        switch (spell.effect) {

            case DASH:
                if (!gp.Player.dashReady()) {
                    return false;
                }

                gp.Player.activateDashSpell();
                return true;

            case HEAL:
                if (gp.playerHP >= gp.playerMaxHP) {
                    return false;
                }

                gp.playerHP = Math.min(
                        gp.playerMaxHP,
                        gp.playerHP + spell.power
                );

                return true;

            case ARC_BOLT:

                gp.enemyM.magicProjectiles.add(
                        new entity.MagicProjectile(
                                gp,
                                gp.Player.centerX(),
                                gp.Player.centerY(),
                                gp.Player.direction,
                                spell.power
                        )
                );

                return true;

            case SLAM:
                int cx = gp.Player.centerX();
                int cy = gp.Player.centerY();

                // Strike everything in a square around the player, knocking enemies outward.
                gp.enemyM.hitEnemies(
                        new Rectangle(cx - SLAM_RADIUS, cy - SLAM_RADIUS,
                                SLAM_RADIUS * 2, SLAM_RADIUS * 2),
                        spell.power,
                        cx,
                        cy,
                        8
                );

                slamX = cx;
                slamY = cy;
                slamTicks = SLAM_FLASH_TICKS;
                return true;

            case SCATTER: {
                double facing;

                switch (gp.Player.direction) {
                    case "up":   facing = -Math.PI / 2; break;
                    case "down": facing =  Math.PI / 2; break;
                    case "left": facing =  Math.PI;     break;
                    default:     facing =  0;           break;
                }

                for (int i = 0; i < SCATTER_PELLETS; i++) {
                    // Spread the shots evenly from -half the cone to +half the cone.
                    double t = i / (double) (SCATTER_PELLETS - 1) - 0.5;

                    gp.enemyM.magicProjectiles.add(
                            new entity.MagicProjectile(
                                    gp,
                                    gp.Player.centerX(),
                                    gp.Player.centerY(),
                                    facing + t * SCATTER_CONE,
                                    spell.power,
                                    SCATTER_RANGE
                            )
                    );
                }

                return true;
            }

            default:
                return false;
        }
    }

    // Draws the Heavy Slam shockwave ring. GamePanel calls this right after drawing the player.
    public void drawEffects(Graphics2D g2) {
        if (slamTicks <= 0) {
            return;
        }

        double progress = 1.0 - slamTicks / (double) SLAM_FLASH_TICKS;   // 0 -> 1
        int radius = (int) (SLAM_RADIUS * (0.35 + 0.65 * progress));
        int alpha = (int) (200 * (1.0 - progress));

        int sx = slamX - gp.Player.camX;
        int sy = slamY - gp.Player.camY;

        java.awt.Stroke oldStroke = g2.getStroke();

        g2.setColor(new Color(255, 170, 80, alpha / 3));
        g2.fillOval(sx - radius, sy - radius, radius * 2, radius * 2);

        g2.setStroke(new BasicStroke(6f));
        g2.setColor(new Color(255, 210, 140, alpha));
        g2.drawOval(sx - radius, sy - radius, radius * 2, radius * 2);

        g2.setStroke(oldStroke);
    }
}