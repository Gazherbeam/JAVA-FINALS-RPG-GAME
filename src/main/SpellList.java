package main;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * EDITABLE SPELL REGISTRY.
 * Add, remove or change spell definitions here.
 */
public final class SpellList {
    private SpellList() { }

    public enum Effect {
        DASH, HEAL, ARC_BOLT, SLAM, SCATTER
    }

    public static final class Spell {
        public final String id;
        public final String name;
        public final String description;
        public final int manaCost;
        public final Effect effect;
        public final int cooldown;   // ticks before it can be cast again (60 ticks = 1 second)
        public final int power;      // HEAL: HP restored, ARC_BOLT: damage (DASH ignores it)

        // Short form: the cooldown and power fall back to the defaults for the effect.
        public Spell(String id, String name, String description,
                     int manaCost, Effect effect) {
            this(id, name, description, manaCost, effect,
                    defaultCooldown(effect), defaultPower(effect));
        }

        // Full form: you choose the cooldown and the power yourself.
        public Spell(String id, String name, String description,
                     int manaCost, Effect effect, int cooldown, int power) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.manaCost = manaCost;
            this.effect = effect;
            this.cooldown = cooldown;
            this.power = power;
        }
    }

    public static int unlockLevel(String id) {
        switch (id) {
            case "big_mend":     return 3;
            case "trash_spread": return 5;
            default:             return 1;
        }
    }

    private static int defaultCooldown(Effect effect) {
        return effect == Effect.DASH ? 40 : 18;
    }

    private static int defaultPower(Effect effect) {
        switch (effect) {
            case HEAL:     return 35;
            case ARC_BOLT: return 28;
            case SLAM:     return 40;
            default:       return 0;
        }
    }

    /*
     * =====================================================================
     *  HOW TO ADD A SPELL
     * =====================================================================
     *  1. Copy the template below into the list in defaults() (put it after
     *     the last spell, and add a comma after the spell before it).
     *
     *         new Spell(
     *                 "fire_bolt",                    // id: unique, lowercase, no spaces
     *                 "Fire Bolt",                    // name shown in the menus
     *                 "Hurl a bolt of fire ahead.",   // description shown in the Spells menu
     *                 12,                             // MP cost (0 = free)
     *                 Effect.ARC_BOLT,                // what it does: DASH, HEAL, ARC_BOLT or SLAM
     *                 30,                             // cooldown in ticks (60 ticks = 1 second)
     *                 40                              // power: HEAL = HP restored,
     *                                                 //        ARC_BOLT / SLAM = damage, DASH = unused
     *         )
     *
     *     (You can also leave out the last two numbers. The spell then uses the
     *      default cooldown and power for its effect, like the spells below.)
     *
     *  2. That is all. The spell appears in Menu > Spells, where you can bind
     *     it to X, C or V.
     *
     *  OPTIONAL ICON: put a PNG named after the id in res/spells/
     *     (example: res/spells/fire_bolt.png). Without one, the built-in icon
     *     for the spell's Effect is drawn.
     *
     *  A BRAND NEW KIND OF SPELL (not DASH, HEAL, ARC_BOLT or SLAM) also needs:
     *     a) its name added to the Effect enum above,
     *     b) a new "case" in SpellManager.apply() with what it does,
     *     c) (optional) a "case" in UI.drawSpellGlyph() for its built-in icon.
     * =====================================================================
     */
    public static List<Spell> defaults() {
        return Collections.unmodifiableList(Arrays.asList(
                new Spell(
                        "dash",
                        "Dash",
                        "Burst forward in the direction you are moving. Grants brief invulnerability.",
                        0,
                        Effect.DASH
                ),
                new Spell(
                        "mend",
                        "Mend",
                        "Restore 35 HP.",
                        15,
                        Effect.HEAL
                ),
                new Spell(
                        "arc_bolt",
                        "Arc Bolt",
                        "Release a short-range bolt of magic in front of you.",
                        10,
                        Effect.ARC_BOLT
                ),
                new Spell(
                        "heavy_slam",
                        "Heavy Slam",
                        "Smash the ground and strike every enemy around you.",
                        20,
                        Effect.SLAM,
                        5,
                        45
                ),                                    // <-- comma added here
                new Spell(
                        "big_mend",
                        "Big Mend",
                        "Restore 90 HP. Learned at level 3.",
                        30,
                        Effect.HEAL,
                        60,
                        90
                ),
                new Spell(
                        "trash_spread",
                        "Trash Spread",
                        "Fire a cone of scrap shots in front of you. Learned at level 5.",
                        20,
                        Effect.SCATTER,
                        45,
                        14
                )
        ));
    }
}