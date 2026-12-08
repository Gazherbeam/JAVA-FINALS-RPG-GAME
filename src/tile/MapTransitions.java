package main;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Fade-to-black screen transition used when changing maps.
 * start(action) fades to black, runs the action at the darkest point (load the map,
 * move the player, etc.), then fades back in.
 */
public class MapTransitions {

    private static final int FADE_TICKS = 20;   // 20 ticks = about 1/3 second each way. Higher = slower.

    private final GamePanel gp;
    private int timer = 0;           // > 0 fading to black, < 0 fading back in, 0 = idle
    private Runnable atBlack;        // runs once, when the screen is fully black

    public MapTransitions(GamePanel gp) {
        this.gp = gp;
    }

    public boolean isActive() { return timer != 0; }

    // Begins a transition. Ignored if one is already running.
    public void start(Runnable atBlack) {
        if (isActive()) return;
        this.atBlack = atBlack;
        timer = FADE_TICKS;
    }

    // Call once per game update.
    public void update() {
        if (timer > 0) {
            if (--timer == 0) {
                if (atBlack != null) atBlack.run();
                atBlack = null;
                timer = -FADE_TICKS;
            }
        } else if (timer < 0) {
            timer++;
        }
    }

    // Black overlay. Draw this LAST so it covers everything.
    public void draw(Graphics2D g2) {
        if (timer == 0) return;
        float a = timer > 0 ? 1f - timer / (float) FADE_TICKS : -timer / (float) FADE_TICKS;
        a = Math.max(0f, Math.min(1f, a));
        g2.setColor(new Color(0, 0, 0, (int) (a * 255)));
        g2.fillRect(0, 0, gp.screenWidth, gp.screenHeight);
    }
}