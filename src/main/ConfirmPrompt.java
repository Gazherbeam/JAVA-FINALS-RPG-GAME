package main;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * A small Yes / No pop-up. The game pauses while it is open.
 * Use: gp.confirmPrompt.show("WARNING", "Are you sure?", () -> doTheThing());
 * The Runnable only runs if the player picks Yes. It starts on "No" so a stray key press is safe.
 */
public class ConfirmPrompt {

    private final GamePanel gp;
    private boolean active = false;
    private boolean yesSelected = false;
    private String title = "";
    private String message = "";
    private Runnable onYes;

    public ConfirmPrompt(GamePanel gp) {
        this.gp = gp;
    }

    public boolean isActive() { return active; }

    public void show(String title, String message, Runnable onYes) {
        this.title = title == null ? "" : title;
        this.message = message == null ? "" : message;
        this.onYes = onYes;
        this.yesSelected = false;      // default to No
        this.active = true;
    }

    // Call with every key press while the prompt is open. Swallows all keys.
    public void handleKey(int keyCode) {
        if (!active) return;
        switch (keyCode) {
            case KeyEvent.VK_LEFT:  yesSelected = true;  break;    // "Yes" is on the left
            case KeyEvent.VK_RIGHT: yesSelected = false; break;
            case KeyEvent.VK_UP:
            case KeyEvent.VK_DOWN:  yesSelected = !yesSelected; break;
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_E:
            case KeyEvent.VK_J: {
                boolean yes = yesSelected;
                Runnable action = onYes;
                active = false;
                onYes = null;
                if (yes && action != null) action.run();
                break;
            }
            case KeyEvent.VK_ESCAPE:
                active = false;           // Esc = No
                onYes = null;
                break;
            default:
                break;
        }
    }

    public void draw(Graphics2D g2) {
        if (!active) return;

        // dim the game behind the box
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(0, 0, gp.screenWidth, gp.screenHeight);

        int boxW = 560, boxH = 250;
        int boxX = (gp.screenWidth - boxW) / 2;
        int boxY = (gp.screenHeight - boxH) / 2;

        // same look as the dialogue box
        g2.setColor(new Color(12, 16, 25, 240));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 14, 14);
        g2.setColor(new Color(225, 190, 125));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 14, 14);
        g2.setColor(new Color(255, 235, 190));
        g2.drawRoundRect(boxX + 4, boxY + 4, boxW - 8, boxH - 8, 10, 10);

        // title
        g2.setFont(gp.ui.fontSpeaker);
        g2.setColor(new Color(255, 110, 90));
        FontMetrics tm = g2.getFontMetrics();
        g2.drawString(title, boxX + (boxW - tm.stringWidth(title)) / 2, boxY + 44);

        // message (wrapped, centered)
        g2.setFont(gp.ui.fontDialogue);
        g2.setColor(Color.WHITE);
        drawWrappedCentered(g2, message, boxX + boxW / 2, boxY + 88, boxW - 60, 26);

        // Yes / No buttons
        int btnW = 130, btnH = 42;
        int btnY = boxY + boxH - 90;
        drawButton(g2, "Yes", boxX + boxW / 2 - btnW - 25, btnY, btnW, btnH, yesSelected);
        drawButton(g2, "No", boxX + boxW / 2 + 25, btnY, btnW, btnH, !yesSelected);

        // hint
        g2.setFont(gp.ui.fontSmall);
        g2.setColor(new Color(220, 220, 220));
        String hint = "Arrows: choose    Enter: confirm    Esc: No";
        g2.drawString(hint, boxX + (boxW - g2.getFontMetrics().stringWidth(hint)) / 2, boxY + boxH - 18);
    }

    private void drawButton(Graphics2D g2, String text, int x, int y, int w, int h, boolean selected) {
        g2.setColor(selected ? new Color(255, 211, 130) : new Color(40, 46, 62));
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(new Color(225, 190, 125));
        g2.drawRoundRect(x, y, w, h, 10, 10);
        g2.setFont(gp.ui.fontDialogue);
        g2.setColor(selected ? new Color(20, 20, 20) : Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h + fm.getAscent()) / 2 - 4);
    }

    private void drawWrappedCentered(Graphics2D g2, String text, int centerX, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g2.getFontMetrics();
        StringBuilder current = new StringBuilder();
        int row = 0;
        for (String word : text.split("\\s+")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && current.length() > 0) {
                g2.drawString(current.toString(), centerX - fm.stringWidth(current.toString()) / 2, y + row * lineHeight);
                current.setLength(0);
                if (++row == 3) return;
            }
            if (current.length() > 0) current.append(' ');
            current.append(word);
        }
        g2.drawString(current.toString(), centerX - fm.stringWidth(current.toString()) / 2, y + row * lineHeight);
    }
}