package main;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * A small message at the top of the screen, e.g. "Found Iron Sword  (Weapon)".
 * Use: gp.pickupNotice.show("text"). It fades out by itself and never blocks the game.
 */
public class PickupNotice {

    private static final long SHOW_MS = 3000;   // how long it stays
    private static final long FADE_MS = 500;    // fade-out at the end

    private final GamePanel gp;
    private String text = null;
    private long shownAt = 0;

    public PickupNotice(GamePanel gp) {
        this.gp = gp;
    }

    public void show(String message) {
        this.text = message;
        this.shownAt = System.currentTimeMillis();
    }

    public void draw(Graphics2D g2) {
        if (text == null) return;
        long age = System.currentTimeMillis() - shownAt;
        if (age >= SHOW_MS) { text = null; return; }

        float alpha = age < SHOW_MS - FADE_MS ? 1f : (SHOW_MS - age) / (float) FADE_MS;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));

        g2.setFont(gp.ui.fontDialogue);
        FontMetrics fm = g2.getFontMetrics();
        int padX = 18, boxH = 38;
        int boxW = fm.stringWidth(text) + padX * 2;
        int boxX = (gp.screenWidth - boxW) / 2;
        int boxY = 24;

        g2.setColor(new Color(12, 16, 25, a * 235 / 255));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g2.setColor(new Color(225, 190, 125, a));
        g2.drawRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g2.setColor(new Color(255, 255, 255, a));
        g2.drawString(text, boxX + padX, boxY + (boxH + fm.getAscent()) / 2 - 3);
    }
}