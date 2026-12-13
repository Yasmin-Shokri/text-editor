package gui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.prefs.Preferences;

/** Starts the editor window. Run > "Editor (GUI)". */
public class Main {
    private static final String PREF_DARK = "darkMode";
    private static final String PREF_FONT_SIZE = "fontSizeV2";
    private static final String PREF_SIDEBAR = "sidebarVisible";
    private static final String PREF_DIVIDER = "dividerLocation";
    private static final String PREF_EXPLORER = "explorerVisible";
    private static final String PREF_EXPLORER_DIVIDER = "explorerDividerLocation";
    private static final String PREF_EXPLORER_DIR = "explorerDir";
    private static final String PREF_MAXIMIZED = "maximized";
    private static final String PREF_X = "winX";
    private static final String PREF_Y = "winY";
    private static final String PREF_W = "winW";
    private static final String PREF_H = "winH";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // keep the default look
            }

            Preferences prefs = Preferences.userNodeForPackage(Main.class);
            JFrame frame = new JFrame("Untitled - Text Editor");
            EditorView view = new EditorView();
            frame.setJMenuBar(view.menuBar());
            frame.setContentPane(view);

            // Restore editor preferences
            view.setDarkMode(prefs.getBoolean(PREF_DARK, true));
            view.setEditorFontSize(prefs.getFloat(PREF_FONT_SIZE, 16.5f));
            int savedDivider = prefs.getInt(PREF_DIVIDER, -1);
            if (savedDivider > 100) {
                view.dividerAt(savedDivider);
            }
            view.setSidebarVisible(prefs.getBoolean(PREF_SIDEBAR, true));

            String savedDir = prefs.get(PREF_EXPLORER_DIR, "");
            if (!savedDir.isEmpty()) {
                File dir = new File(savedDir);
                if (dir.isDirectory()) {
                    view.explorer().setRootDirectory(dir);
                }
            }
            int savedExpDiv = prefs.getInt(PREF_EXPLORER_DIVIDER, 290);
            view.setExplorerDividerLocation(savedExpDiv);
            view.setExplorerVisible(prefs.getBoolean(PREF_EXPLORER, true));

            // Restore window bounds / maximized state
            int w = prefs.getInt(PREF_W, 1280);
            int h = prefs.getInt(PREF_H, 760);
            frame.setSize(Math.max(640, w), Math.max(420, h));
            int x = prefs.getInt(PREF_X, Integer.MIN_VALUE);
            int y = prefs.getInt(PREF_Y, Integer.MIN_VALUE);
            if (x != Integer.MIN_VALUE && y != Integer.MIN_VALUE) {
                frame.setLocation(x, y);
            } else {
                frame.setLocationRelativeTo(null);
            }
            if (prefs.getBoolean(PREF_MAXIMIZED, true)) {
                frame.setExtendedState(frame.getExtendedState() | JFrame.MAXIMIZED_BOTH);
            }

            final Rectangle[] normalBounds = { frame.getBounds() };
            frame.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentMoved(ComponentEvent e) {
                    if ((frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) == 0) {
                        normalBounds[0] = frame.getBounds();
                    }
                }

                @Override
                public void componentResized(ComponentEvent e) {
                    if ((frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) == 0) {
                        normalBounds[0] = frame.getBounds();
                    }
                }
            });

            Runnable savePrefs = () -> {
                boolean maximized = (frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) != 0;
                prefs.putBoolean(PREF_MAXIMIZED, maximized);
                Rectangle b = normalBounds[0];
                if (b != null && b.width > 0 && b.height > 0) {
                    prefs.putInt(PREF_X, b.x);
                    prefs.putInt(PREF_Y, b.y);
                    prefs.putInt(PREF_W, b.width);
                    prefs.putInt(PREF_H, b.height);
                }
                prefs.putBoolean(PREF_DARK, view.isDarkMode());
                prefs.putFloat(PREF_FONT_SIZE, view.canvas().fontSize());
                prefs.putBoolean(PREF_SIDEBAR, view.isSidebarVisible());
                prefs.putInt(PREF_DIVIDER, view.dividerLocation());
                prefs.putBoolean(PREF_EXPLORER, view.isExplorerVisible());
                prefs.putInt(PREF_EXPLORER_DIVIDER, view.explorerDividerLocation());
                if (view.explorer().rootDirectory() != null) {
                    prefs.put(PREF_EXPLORER_DIR, view.explorer().rootDirectory().getAbsolutePath());
                }
            };

            frame.addWindowStateListener(e -> {
                if ((e.getOldState() & JFrame.MAXIMIZED_BOTH) != 0
                        && (e.getNewState() & JFrame.MAXIMIZED_BOTH) == 0) {
                    SwingUtilities.invokeLater(() -> frame.setLocationRelativeTo(null));
                }
            });

            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent e) {
                    if (view.confirmDiscardIfDirty()) {
                        savePrefs.run();
                        view.stopTerminal();
                        frame.dispose();
                    }
                }

                @Override
                public void windowClosed(WindowEvent e) {
                    savePrefs.run();
                }
            });

            frame.setVisible(true);
            if (savedDivider <= 100) {
                SwingUtilities.invokeLater(view::fitRightPanelToTabs);
            }
            view.canvas().requestFocusInWindow();
        });
    }
}
