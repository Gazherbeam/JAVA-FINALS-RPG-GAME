package main;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        //TIP Press <shortcut actionId="ShowIntentionActions"/> with your caret at the highlighted text
        // to see how IntelliJ IDEA suggests fixing it.

        JFrame window = new JFrame();
        GamePanel gamepanel = new GamePanel();
        GraphicsDevice graphicsDevice = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getDefaultScreenDevice();
        final Rectangle[] windowedBounds = new Rectangle[1];

        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(false);
        window.setTitle("Cleaner's Sweep");

        window.add(gamepanel);

        InputMap inputMap = window.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = window.getRootPane().getActionMap();
        String fullscreenAction = "toggleFullscreen";
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), fullscreenAction);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, KeyEvent.ALT_DOWN_MASK), fullscreenAction);
        actionMap.put(fullscreenAction, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                toggleFullscreen(window, graphicsDevice, gamepanel, windowedBounds);
            }
        });

        // Keep keyboard input directed to the game panel when the window gains focus.
        window.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                gamepanel.requestFocusInWindow();
            }
        });

        window.pack();

        window.setLocationRelativeTo(null);
        window.setVisible(true);
        gamepanel.requestFocusInWindow();

        gamepanel.startGameThread();


    }

    private static void toggleFullscreen(JFrame window, GraphicsDevice graphicsDevice,
                                         GamePanel gamepanel, Rectangle[] windowedBounds) {
        SwingUtilities.invokeLater(() -> {
            if (!window.isUndecorated()) {
                windowedBounds[0] = window.getBounds();
                window.dispose();
                window.setUndecorated(true);
                window.setResizable(false);
                window.setBounds(graphicsDevice.getDefaultConfiguration().getBounds());
                window.setVisible(true);
            } else {
                window.dispose();
                window.setUndecorated(false);
                window.setResizable(false);
                window.setBounds(windowedBounds[0] != null
                        ? windowedBounds[0]
                        : new Rectangle(100, 100, gamepanel.screenWidth, gamepanel.screenHeight));
                window.setVisible(true);
            }
            window.requestFocus();
            gamepanel.requestFocusInWindow();
        });
    }
}