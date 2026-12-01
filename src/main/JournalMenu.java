package main;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * The Journal screen opened from the in-game menu (Menu > Journal).
 *
 * Shows the current quest and its progress so you don't have to rely only on the HUD line.
 * The HUD quest text (drawn in UI.drawPlayOverlay) is left as it was.
 *
 * GamePanel sends keys to handleInput(...); UI.drawCategoryDetails() calls draw(...).
 * To list more quests later, add more entries in drawQuestEntry(...) calls inside draw(...).
 */
public class JournalMenu {

    private final GamePanel gp;

    private final Color barFill  = new Color(93, 145, 76);
    private final Color barGold  = new Color(244, 210, 112);

    // Readable pixel font (the same one the dialogue box uses). It is crispest at 16 / 32 px.
    private Font textFont(UI ui, float size) {
        return ui.fontTextBox.deriveFont(Font.PLAIN, size);
    }

    public JournalMenu(GamePanel gp) {
        this.gp = gp;
    }

    // ===== INPUT =====

    // Returns true when the player backs out of the Journal screen.
    public boolean handleInput(boolean up, boolean down, boolean confirm, boolean back) {
        return back;
    }

    // ===== DRAWING =====

    public void draw(UI ui) {
        Graphics2D g2 = ui.g2;

        int pw = 690, ph = 560;
        int px = (gp.screenWidth - pw) / 2, py = 110;

        ui.drawRibbon("JOURNAL", 24);
        ui.drawOrnatePanel(px, py, pw, ph);

        g2.setFont(textFont(ui, 16f));
        g2.setColor(ui.inkDark);
        ui.drawCentered("Your current quests and their progress", py + 38, ui.inkDark);

        int rowX = px + 25, rowW = pw - 50;
        int rowY = py + 65;

        drawQuestEntry(ui, rowX, rowY, rowW,
                Quest.NAME,
                "Monsters leave junk behind when they fall. Collect " + Quest.REQUIRED
                        + " pieces of Trash or scrap. Hand them in and the quest starts over.",
                gp.quest.getProgress(), Quest.REQUIRED, gp.quest.timesCompleted);

        ui.drawHint("ESC: Back to menu");
    }

    private void drawQuestEntry(UI ui, int x, int y, int w, String name, String description,
                                int progress, int required, int timesDone) {
        Graphics2D g2 = ui.g2;
        int h = 210;
        int pad = 34;                       // keeps text clear of the thick frame

        ui.drawRow(x, y, w, h, false);

        // Quest name
        g2.setFont(textFont(ui, 32f));
        g2.setColor(ui.inkDark);
        g2.drawString(name, x + pad, y + 50);

        // Description
        g2.setFont(textFont(ui, 16f));
        g2.setColor(ui.inkDark);
        ui.drawWrapped(description, x + pad, y + 82, w - pad * 2, 20);

        // Progress bar
        int barX = x + pad, barY = y + 130, barW = w - pad * 2, barH = 26;
        g2.setColor(new Color(59, 36, 18, 200));
        g2.fillRect(barX, barY, barW, barH);
        int filled = required <= 0 ? 0 : (int) (barW * (Math.min(progress, required) / (double) required));
        if (filled > 0) {
            g2.setColor(barFill);
            g2.fillRect(barX, barY, filled, barH);
        }
        g2.setColor(barGold);
        g2.setStroke(new BasicStroke(2));
        g2.drawRect(barX, barY, barW, barH);

        // Progress text centred on the bar
        g2.setFont(textFont(ui, 16f));
        String text = progress + " / " + required;
        int tw = g2.getFontMetrics().stringWidth(text);
        g2.setColor(Color.WHITE);
        g2.drawString(text, barX + (barW - tw) / 2, barY + 19);

        // Times completed
        g2.setColor(ui.inkDark);
        g2.drawString("Times completed: " + timesDone, x + pad, y + 184);
    }
}