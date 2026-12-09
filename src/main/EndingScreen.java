package main;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The finale. Call gp.ending.start() when the boss dies.
 * The screen fades to black, then shows each page of text (fading in and out between pages).
 * Press Enter / E / J to move to the next page. After the last page the game returns to the title screen.
 */
public class EndingScreen {

    // ===== THE TEXT: each row is one page, each string in a row is one paragraph =====
    private static final String[][] PAGES = {
            {"You have become victorious"},
            {"The trash dragon has finally been defeated",
                    "And all the trash in the world have been receded to nothing"},
            {"Now, the world is growing grass and flowers once more",
                    "Thanks to your efforts"},
            {"Thank you for playing"}
    };

    private static final int FADE_TO_BLACK_TICKS = 90;   // 60 ticks = 1 second
    private static final int TEXT_FADE_TICKS = 45;       // fade in / fade out of each page

    private enum Phase { OFF, FADE_TO_BLACK, FADE_IN, HOLD, FADE_OUT }

    private final GamePanel gp;
    private Phase phase = Phase.OFF;
    private int timer = 0;
    private int page = 0;

    public EndingScreen(GamePanel gp) {
        this.gp = gp;
    }

    public boolean isActive() { return phase != Phase.OFF; }

    public void start() {
        if (phase != Phase.OFF) return;
        phase = Phase.FADE_TO_BLACK;
        timer = 0;
        page = 0;
    }

    // Call once per game tick (even while the world is paused).
    public void update() {
        switch (phase) {
            case FADE_TO_BLACK:
                if (++timer >= FADE_TO_BLACK_TICKS) {
                    phase = Phase.FADE_IN;
                    timer = 0;
                    gp.music.play("Epilogue.wav");   // ending music starts with the first page
                }
                break;
            case FADE_IN:
                if (++timer >= TEXT_FADE_TICKS) { phase = Phase.HOLD; timer = 0; }
                break;
            case HOLD:
                timer++;   // only used to blink the hint
                break;
            case FADE_OUT:
                if (++timer >= TEXT_FADE_TICKS) {
                    timer = 0;
                    if (page >= PAGES.length - 1) {
                        finish();
                    } else {
                        page++;
                        phase = Phase.FADE_IN;
                    }
                }
                break;
            default:
                break;
        }
    }

    // Enter / E / J goes to the next page once the current one has finished fading in.
    public void handleKey(int keyCode) {
        if (phase != Phase.HOLD) return;
        if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_E || keyCode == KeyEvent.VK_J) {
            phase = Phase.FADE_OUT;
            timer = 0;
        }
    }

    // Back to the title screen with the world reset, so the game can be played again.
    private void finish() {
        phase = Phase.OFF;
        gp.tileM.loadMap("/maps/TheSwamp.txt");
        gp.Player.setDefaultValues();
        gp.Player.updateCamera();
        gp.playerHP = gp.playerMaxHP;
        gp.playerMP = gp.playerMaxMP;
        gp.enemyM.respawnAll();
        gp.gameState = gp.titleState;
        gp.ui.menuIndex = 0;
        gp.music.play("MainMenu.wav");
    }

    public void draw(Graphics2D g2) {
        if (phase == Phase.OFF) return;

        // black background
        float bg = phase == Phase.FADE_TO_BLACK ? timer / (float) FADE_TO_BLACK_TICKS : 1f;
        g2.setColor(new Color(0, 0, 0, clamp255(bg)));
        g2.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
        if (phase == Phase.FADE_TO_BLACK) return;

        // text opacity
        float a;
        if (phase == Phase.FADE_IN)       a = timer / (float) TEXT_FADE_TICKS;
        else if (phase == Phase.FADE_OUT) a = 1f - timer / (float) TEXT_FADE_TICKS;
        else                              a = 1f;

        String[] paragraphs = PAGES[page];
        boolean single = paragraphs.length == 1;
        Font font = gp.ui.fontDialogue.deriveFont(Font.PLAIN, single ? 32f : 22f);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int maxWidth = gp.screenWidth - 140;
        int lineHeight = single ? 44 : 34;
        int paragraphGap = 26;

        // wrap every paragraph, then center the whole block vertically
        List<List<String>> wrapped = new ArrayList<>();
        int totalLines = 0;
        for (String p : paragraphs) {
            List<String> lines = wrap(p, fm, maxWidth);
            wrapped.add(lines);
            totalLines += lines.size();
        }
        int blockH = totalLines * lineHeight + (paragraphs.length - 1) * paragraphGap;
        int y = (gp.screenHeight - blockH) / 2 + fm.getAscent();

        g2.setColor(new Color(255, 255, 255, clamp255(a)));
        for (List<String> lines : wrapped) {
            for (String line : lines) {
                g2.drawString(line, (gp.screenWidth - fm.stringWidth(line)) / 2, y);
                y += lineHeight;
            }
            y += paragraphGap;
        }

        // blinking hint once the page is ready
        if (phase == Phase.HOLD && (timer / 30) % 2 == 0) {
            g2.setFont(gp.ui.fontSmall);
            g2.setColor(new Color(170, 170, 170));
            String hint = page >= PAGES.length - 1 ? "Press Enter to return to the title screen" : "Press Enter";
            g2.drawString(hint, (gp.screenWidth - g2.getFontMetrics().stringWidth(hint)) / 2, gp.screenHeight - 50);
        }
    }

    private List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            } else {
                if (current.length() > 0) current.append(' ');
                current.append(word);
            }
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    private int clamp255(float a) {
        return Math.max(0, Math.min(255, (int) (a * 255)));
    }
}