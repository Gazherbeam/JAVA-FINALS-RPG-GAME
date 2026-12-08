package main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.List;

import main.SpellList.Spell;

/**
 * The Spells screen opened from the in-game menu (Menu > Spells).
 *
 *  - Browse:  UP/DOWN moves over your spells (the details update as you hover).
 *  - Assign:  ENTER on a spell lets you pick a quick-cast key (X / C / V) with LEFT/RIGHT.
 *             ENTER on an empty or different key binds the spell there.
 *             ENTER on the key the spell is already on removes it (deselect).
 *
 * GamePanel sends the keys to handleInput(...); UI.drawCategoryDetails() calls draw(...).
 * To add spells, edit SpellList.java (there is a template at the top of defaults()).
 */
public class SpellMenu {

    private static final int ROW_H = 64;       // height of one list row
    private static final int PITCH = 72;       // distance from one row to the next
    private static final int VISIBLE = 5;      // rows shown at once

    private final GamePanel gp;

    private int index = 0;                     // the spell being hovered
    private boolean assigning = false;         // true while choosing a quick-cast key
    private int slotIndex = 0;                 // the key being hovered while assigning
    private String message = "";

    private final Color emptyColor = new Color(120, 90, 60);
    private final Color lightInk   = new Color(255, 239, 190);   // text on a selected (dark) row

    public SpellMenu(GamePanel gp) {
        this.gp = gp;
    }

    // ===== INPUT =====

    // Returns true when the player backs out of the Spells screen entirely.
    public boolean handleInput(boolean up, boolean down, boolean left, boolean right,
                               boolean confirm, boolean back) {
        List<Spell> spells = gp.spells.getSpells();
        int n = spells.size();

        if (n == 0) {
            if (back) {
                message = "";
                return true;
            }
            return false;
        }
        if (index >= n) index = n - 1;

        if (!assigning) {
            if (up)   index = (index + n - 1) % n;
            if (down) index = (index + 1) % n;
            if (up || down) message = "";

            if (confirm) {
                int bound = gp.spells.getBoundSlot(spells.get(index).id);
                slotIndex = bound >= 0 ? bound : 0;
                message = "";
                assigning = true;
            }
            if (back) {
                message = "";
                return true;
            }
            return false;
        }

        int slots = gp.spells.getBindCount();
        if (left  || up)   slotIndex = (slotIndex + slots - 1) % slots;
        if (right || down) slotIndex = (slotIndex + 1) % slots;

        if (back) {
            assigning = false;
            return false;
        }
        if (confirm) {
            Spell spell = spells.get(index);
            String key = gp.spells.getBindName(slotIndex);
            if (gp.spells.getBoundSlot(spell.id) == slotIndex) {
                gp.spells.clearBind(slotIndex);
                message = spell.name + " removed from " + key + ".";
            } else {
                gp.spells.bindSpell(spell.id, slotIndex);
                message = spell.name + " assigned to " + key + ".";
            }
            assigning = false;
        }
        return false;
    }

    // ===== DRAWING =====

    public void draw(UI ui) {
        Graphics2D g2 = ui.g2;
        List<Spell> spells = gp.spells.getSpells();
        int n = spells.size();
        if (index >= n) index = Math.max(0, n - 1);

        int pw = 690, ph = 560;
        int px = (gp.screenWidth - pw) / 2, py = 110;

        ui.drawRibbon("SPELLS", 24);
        ui.drawOrnatePanel(px, py, pw, ph);

        if (n == 0) {
            g2.setFont(ui.fontMid);
            ui.drawCentered("No spells learned yet.", py + 180, ui.inkDark);
            ui.drawHint("ESC: Back to menu");
            return;
        }

        Spell hovered = spells.get(index);

        int top = py + 30;
        int leftX = px + 25, leftW = 300;
        int rightX = leftX + leftW + 25;
        int rightW = px + pw - 25 - rightX;

        // ----- left column: the spell list -----
        g2.setFont(ui.fontSmall);
        g2.setColor(ui.inkDark);
        g2.drawString("KNOWN SPELLS", leftX, top + 8);
        drawSpellList(ui, spells, leftX, top + 22, leftW, top + 8);

        // ----- right column: details of the hovered spell, then the quick-cast keys -----
        g2.setFont(ui.fontSmall);
        g2.setColor(ui.inkDark);
        g2.drawString("DETAILS", rightX, top + 8);
        drawDetails(ui, hovered, rightX, top + 22, rightW);

        g2.setFont(ui.fontSmall);
        g2.setColor(ui.inkDark);
        g2.drawString("QUICK CAST", rightX, top + 254);
        drawQuickKeys(ui, hovered, rightX, top + 262, rightW);

        // ----- bottom: what ENTER will do -----
        int boxX = px + 25, boxW = pw - 50;
        int boxY = top + 22 + VISIBLE * PITCH + 10;
        int boxH = py + ph - 25 - boxY;
        drawBox(g2, boxX, boxY, boxW, boxH, false);

        g2.setColor(ui.inkDark);
        g2.setFont(ui.fontSmall);
        ui.drawWrapped(helpText(hovered), boxX + 18, boxY + 34, boxW - 36, 18);

        if (!message.isEmpty()) {
            g2.setFont(ui.fontSmall);
            ui.drawCentered(message, py + ph + 20, ui.inkLight);
        }

        ui.drawHint(assigning
                ? "LEFT/RIGHT: Pick key     ENTER: Assign / Remove     ESC: Cancel"
                : "UP/DOWN: Browse     ENTER: Choose key     ESC: Back to menu");
    }

    // What pressing ENTER will do right now.
    private String helpText(Spell hovered) {
        if (!assigning) {
            return "Press ENTER to choose which quick-cast key (X, C or V) " + hovered.name + " goes on.";
        }

        String key = gp.spells.getBindName(slotIndex);
        if (gp.spells.getBoundSlot(hovered.id) == slotIndex) {
            return hovered.name + " is already on " + key + ". Press ENTER to remove it from " + key + ".";
        }

        Spell current = gp.spells.getBoundSpell(slotIndex);
        String text = "Press ENTER to put " + hovered.name + " on " + key + ".";
        if (current != null) {
            text += " " + current.name + " leaves " + key + ".";
        }
        return text;
    }

    private void drawSpellList(UI ui, List<Spell> spells, int x, int y0, int w, int headerY) {
        Graphics2D g2 = ui.g2;

        int n = spells.size();
        int first = Math.max(0, Math.min(index - 2, n - VISIBLE));
        int shown = Math.min(VISIBLE, n);

        for (int r = 0; r < shown; r++) {
            int idx = first + r;
            Spell spell = spells.get(idx);
            int y = y0 + r * PITCH;
            boolean selected = idx == index;
            drawBox(g2, x, y, w, ROW_H, selected);

            ui.drawSpellIcon(spell, x + 12, y + 12, 40, true);

            int bound = gp.spells.getBoundSlot(spell.id);
            int nameWidth = w - 62 - 18 - (bound >= 0 ? 30 : 0);
            drawFitted(ui, spell.name, x + 62, y + 28, nameWidth, selected ? lightInk : ui.inkDark);

            g2.setFont(ui.fontSmall);
            g2.setColor(selected ? lightInk : ui.inkDark);
            g2.drawString(spell.manaCost > 0 ? spell.manaCost + " MP" : "FREE", x + 62, y + 51);

            if (bound >= 0) {
                // Small gold badge with the key this spell is on.
                String key = gp.spells.getBindName(bound);
                int bx = x + w - 18 - 22, by = y + 8;
                g2.setColor(new Color(47, 27, 16, 235));
                g2.fillRoundRect(bx, by, 22, 20, 6, 6);
                g2.setColor(new Color(244, 210, 112));
                g2.setStroke(new BasicStroke(2));
                g2.drawRoundRect(bx, by, 22, 20, 6, 6);
                g2.setFont(ui.fontSmall);
                g2.drawString(key, bx + (22 - g2.getFontMetrics().stringWidth(key)) / 2, by + 15);
            }
        }

        // Scroll hints when the list is longer than what fits.
        g2.setFont(ui.fontSmall);
        g2.setColor(ui.inkDark);
        String arrows = (first > 0 ? "^" : " ") + " " + (first + VISIBLE < n ? "v" : " ");
        g2.drawString(arrows, x + w - g2.getFontMetrics().stringWidth(arrows), headerY);
    }

    private void drawDetails(UI ui, Spell spell, int x, int y, int w) {
        Graphics2D g2 = ui.g2;
        drawBox(g2, x, y, w, 210, false);

        ui.drawSpellIcon(spell, x + 18, y + 18, 56, true);

        drawFitted(ui, spell.name, x + 90, y + 38, w - 108, ui.inkDark);

        g2.setFont(ui.fontSmall);
        g2.setColor(ui.inkDark);
        g2.drawString("Cost: " + (spell.manaCost > 0 ? spell.manaCost + " MP" : "Free"), x + 90, y + 60);

        int bound = gp.spells.getBoundSlot(spell.id);
        g2.drawString(bound >= 0 ? "Key: " + gp.spells.getBindName(bound) : "Key: not bound", x + 90, y + 78);

        g2.drawString(String.format(java.util.Locale.US, "Cooldown: %.1fs", spell.cooldown / 60.0),
                x + 18, y + 106);

        ui.drawWrapped(spell.description, x + 18, y + 134, w - 36, 16);
    }

    private void drawQuickKeys(UI ui, Spell hovered, int x, int y, int w) {
        Graphics2D g2 = ui.g2;

        int count = gp.spells.getBindCount();
        int gap = 10;
        int boxW = (w - gap * (count - 1)) / count;
        int boxH = 96;
        int hoveredBound = gp.spells.getBoundSlot(hovered.id);

        for (int i = 0; i < count; i++) {
            int bx = x + i * (boxW + gap);
            boolean cursor = assigning && i == slotIndex;
            drawBox(g2, bx, y, boxW, boxH, cursor);

            if (!cursor && i == hoveredBound) {
                // Gold outline: the hovered spell is on this key.
                g2.setColor(new Color(244, 210, 112));
                g2.setStroke(new BasicStroke(3));
                g2.drawRoundRect(bx, y, boxW, boxH, 12, 12);
            }

            int cx = bx + boxW / 2;
            Color ink = cursor ? lightInk : ui.inkDark;

            g2.setFont(ui.fontSmall);
            g2.setColor(ink);
            String key = gp.spells.getBindName(i);
            g2.drawString(key, cx - g2.getFontMetrics().stringWidth(key) / 2, y + 22);

            Spell bound = gp.spells.getBoundSpell(i);
            if (bound != null) {
                ui.drawSpellIcon(bound, cx - 20, y + 30, 40, true);
                String name = shorten(g2, bound.name, boxW - 10);
                g2.setColor(ink);
                g2.drawString(name, cx - g2.getFontMetrics().stringWidth(name) / 2, y + 88);
            } else {
                g2.setColor(cursor ? new Color(205, 175, 135) : emptyColor);
                String empty = "Empty";
                g2.drawString(empty, cx - g2.getFontMetrics().stringWidth(empty) / 2, y + 62);
            }
        }
    }

    // ----- small helpers -----

    // A rounded box in the same style as the main menu's category list.
    private void drawBox(Graphics2D g2, int x, int y, int w, int h, boolean selected) {
        if (selected) {
            g2.setColor(new Color(92, 62, 34, 235));
            g2.fillRoundRect(x, y, w, h, 12, 12);
            g2.setColor(new Color(244, 210, 112));
        } else {
            g2.setColor(new Color(255, 245, 211, 110));
            g2.fillRoundRect(x, y, w, h, 12, 12);
            g2.setColor(new Color(92, 61, 34, 200));
        }
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(x, y, w, h, 12, 12);
    }

    // Cuts a name down with ".." until it fits the width (uses the current font).
    private String shorten(Graphics2D g2, String text, int maxWidth) {
        FontMetrics fm = g2.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) return text;
        while (text.length() > 1 && fm.stringWidth(text + "..") > maxWidth) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "..";
    }

    // Draws text in the medium font, or the small font if it would not fit the width.
    private void drawFitted(UI ui, String text, int x, int y, int maxWidth, Color color) {
        Graphics2D g2 = ui.g2;
        Font font = ui.fontMid;
        FontMetrics fm = g2.getFontMetrics(font);
        if (fm.stringWidth(text) > maxWidth) {
            font = ui.fontSmall;
        }
        g2.setFont(font);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }
}