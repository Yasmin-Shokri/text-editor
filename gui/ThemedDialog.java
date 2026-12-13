package gui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.Arrays;

/**
 * Fully themed modal dialogs (confirm, text prompt, file open/save, folder
 * picker)
 * matching the active Tokyo Night / Tokyo Night Day theme.
 */
final class ThemedDialog {
    static final int YES = 0;
    static final int NO = 1;
    static final int CANCEL = 2;

    enum FileMode {
        OPEN_FILE, SAVE_FILE, OPEN_FOLDER
    }

    private ThemedDialog() {
    }

    static int confirm(Component parent, Theme theme, String title, String message,
            String yesText, String noText, String cancelText) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        final int[] result = { CANCEL };

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
        theme.stylePanel(content);

        JLabel msg = new JLabel(message);
        msg.setFont(Theme.uiFont(Font.PLAIN, 14.5f));
        msg.setForeground(theme.text());
        content.add(msg, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        theme.stylePanel(buttons);

        JButton cancelBtn = new JButton(cancelText);
        JButton noBtn = new JButton(noText);
        JButton yesBtn = new JButton(yesText);
        theme.styleButton(cancelBtn);
        theme.styleButton(noBtn);
        theme.styleButton(yesBtn);

        cancelBtn.addActionListener(e -> {
            result[0] = CANCEL;
            dialog.dispose();
        });
        noBtn.addActionListener(e -> {
            result[0] = NO;
            dialog.dispose();
        });
        yesBtn.addActionListener(e -> {
            result[0] = YES;
            dialog.dispose();
        });

        buttons.add(cancelBtn);
        buttons.add(noBtn);
        buttons.add(yesBtn);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(yesBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(400, dialog.getHeight()));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return result[0];
    }

    static String prompt(Component parent, Theme theme, String title, String message, String initialValue) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        final String[] result = { null };

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        theme.stylePanel(content);

        JLabel label = new JLabel(message);
        label.setFont(Theme.uiFont(Font.PLAIN, 14f));
        label.setForeground(theme.text());
        content.add(label, BorderLayout.NORTH);

        JTextField field = new JTextField(initialValue == null ? "" : initialValue, 26);
        theme.styleTextField(field);
        field.selectAll();
        content.add(field, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        theme.stylePanel(buttons);
        JButton cancel = new JButton("Cancel");
        JButton ok = new JButton("OK");
        theme.styleButton(cancel);
        theme.styleButton(ok);
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> {
            result[0] = field.getText();
            dialog.dispose();
        });
        field.addActionListener(e -> ok.doClick());
        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    dialog.dispose();
                }
            }
        });
        buttons.add(cancel);
        buttons.add(ok);
        content.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        field.requestFocusInWindow();
        dialog.setVisible(true);
        return result[0];
    }

    static File chooseFile(Component parent, Theme theme, FileMode mode, File initialDir, File initialFile) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        String title = mode == FileMode.SAVE_FILE ? "Save File"
                : (mode == FileMode.OPEN_FOLDER ? "Open Folder" : "Open File");
        JDialog dialog = new JDialog(owner, title, JDialog.ModalityType.APPLICATION_MODAL);
        final File[] chosen = { null };

        File startDir = initialDir != null && initialDir.isDirectory() ? initialDir : new File(".").getAbsoluteFile();
        try {
            startDir = startDir.getCanonicalFile();
        } catch (Exception ignored) {
            // keep as-is
        }
        final File[] currentDir = { startDir };

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        theme.stylePanel(content);

        // Top navigation bar: Up, Home, Path field
        JPanel navBar = new JPanel(new BorderLayout(8, 0));
        theme.stylePanel(navBar);
        JPanel navBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        theme.stylePanel(navBtns);
        JButton upBtn = new JButton("Up");
        JButton homeBtn = new JButton("Home");
        theme.styleButton(upBtn);
        theme.styleButton(homeBtn);
        navBtns.add(upBtn);
        navBtns.add(homeBtn);
        navBar.add(navBtns, BorderLayout.WEST);

        JTextField pathField = new JTextField(currentDir[0].getAbsolutePath());
        theme.styleTextField(pathField);
        navBar.add(pathField, BorderLayout.CENTER);
        content.add(navBar, BorderLayout.NORTH);

        // Directory listing
        DefaultListModel<File> listModel = new DefaultListModel<>();
        JList<File> fileList = new JList<>(listModel);
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fileList.setFixedCellHeight(30);
        theme.styleList(fileList);
        fileList.setCellRenderer(new FileRowRenderer(theme));
        JScrollPane scroll = new JScrollPane(fileList);
        scroll.setPreferredSize(new Dimension(620, 360));
        theme.styleScrollPane(scroll, theme.listBg(), false);
        content.add(scroll, BorderLayout.CENTER);

        // Bottom: Filename field + Open/Save/Cancel buttons
        JPanel south = new JPanel(new BorderLayout(0, 10));
        theme.stylePanel(south);

        JPanel nameRow = new JPanel(new BorderLayout(10, 0));
        theme.stylePanel(nameRow);
        JLabel nameLabel = new JLabel(mode == FileMode.OPEN_FOLDER ? "Folder:" : "File name:");
        nameLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));
        nameLabel.setForeground(theme.text());
        JTextField nameField = new JTextField(initialFile != null ? initialFile.getName()
                : (mode == FileMode.OPEN_FOLDER ? currentDir[0].getName() : ""));
        theme.styleTextField(nameField);
        nameRow.add(nameLabel, BorderLayout.WEST);
        nameRow.add(nameField, BorderLayout.CENTER);
        south.add(nameRow, BorderLayout.NORTH);

        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        theme.stylePanel(actionRow);
        JButton cancelBtn = new JButton("Cancel");
        JButton actionBtn = new JButton(mode == FileMode.SAVE_FILE ? "Save"
                : (mode == FileMode.OPEN_FOLDER ? "Select Folder" : "Open"));
        theme.styleButton(cancelBtn);
        theme.styleButton(actionBtn);
        actionRow.add(cancelBtn);
        actionRow.add(actionBtn);
        south.add(actionRow, BorderLayout.SOUTH);
        content.add(south, BorderLayout.SOUTH);

        Runnable loadDir = () -> {
            listModel.clear();
            pathField.setText(currentDir[0].getAbsolutePath());
            File[] entries = currentDir[0].listFiles();
            if (entries != null) {
                Arrays.sort(entries, (a, b) -> {
                    if (a.isDirectory() != b.isDirectory()) {
                        return a.isDirectory() ? -1 : 1;
                    }
                    return a.getName().compareToIgnoreCase(b.getName());
                });
                for (File f : entries) {
                    if (mode == FileMode.OPEN_FOLDER && !f.isDirectory()) {
                        continue;
                    }
                    listModel.addElement(f);
                }
            }
            if (mode == FileMode.OPEN_FOLDER) {
                nameField.setText(currentDir[0].getName());
            }
        };

        Runnable confirmAction = () -> {
            String typed = nameField.getText().trim();
            if (mode == FileMode.OPEN_FOLDER) {
                File sel = fileList.getSelectedValue();
                chosen[0] = (sel != null && sel.isDirectory()) ? sel : currentDir[0];
                dialog.dispose();
                return;
            }
            if (typed.isEmpty()) {
                File sel = fileList.getSelectedValue();
                if (sel != null && sel.isDirectory()) {
                    currentDir[0] = sel;
                    loadDir.run();
                }
                return;
            }
            File target = new File(typed);
            if (!target.isAbsolute()) {
                target = new File(currentDir[0], typed);
            }
            if (target.isDirectory()) {
                currentDir[0] = target;
                nameField.setText("");
                loadDir.run();
                return;
            }
            if (mode == FileMode.OPEN_FILE && !target.exists()) {
                return;
            }
            chosen[0] = target;
            dialog.dispose();
        };

        upBtn.addActionListener(e -> {
            File p = currentDir[0].getParentFile();
            if (p != null) {
                currentDir[0] = p;
                loadDir.run();
            }
        });
        homeBtn.addActionListener(e -> {
            currentDir[0] = new File(System.getProperty("user.home", "."));
            loadDir.run();
        });
        pathField.addActionListener(e -> {
            File f = new File(pathField.getText().trim());
            if (f.isDirectory()) {
                currentDir[0] = f;
                loadDir.run();
            }
        });

        fileList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                File sel = fileList.getSelectedValue();
                if (sel != null && (!sel.isDirectory() || mode == FileMode.OPEN_FOLDER)) {
                    nameField.setText(sel.getName());
                }
            }
        });
        fileList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    File sel = fileList.getSelectedValue();
                    if (sel != null) {
                        if (sel.isDirectory()) {
                            currentDir[0] = sel;
                            if (mode != FileMode.OPEN_FOLDER) {
                                nameField.setText("");
                            }
                            loadDir.run();
                        } else if (mode != FileMode.OPEN_FOLDER) {
                            chosen[0] = sel;
                            dialog.dispose();
                        }
                    }
                }
            }
        });

        cancelBtn.addActionListener(e -> dialog.dispose());
        actionBtn.addActionListener(e -> confirmAction.run());
        nameField.addActionListener(e -> confirmAction.run());
        nameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    dialog.dispose();
                }
            }
        });

        loadDir.run();
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(actionBtn);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        nameField.requestFocusInWindow();
        dialog.setVisible(true);
        return chosen[0];
    }

    private static final class FileRowRenderer extends JPanel implements ListCellRenderer<File> {
        private static final long serialVersionUID = 1L;
        private final Theme theme;
        private final JLabel nameLabel = new JLabel();
        private final JLabel metaLabel = new JLabel();

        FileRowRenderer(Theme theme) {
            super(new BorderLayout(8, 0));
            this.theme = theme;
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            nameLabel.setFont(Theme.uiFont(Font.PLAIN, 14f));
            nameLabel.setIconTextGap(8);
            metaLabel.setFont(Theme.monoFont(Font.PLAIN, 12.5f));
            add(nameLabel, BorderLayout.CENTER);
            add(metaLabel, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends File> list, File value, int index,
                boolean isSelected, boolean cellHasFocus) {
            setBackground(isSelected ? theme.selectionBg() : theme.listBg());
            boolean dir = value.isDirectory();
            nameLabel.setText(value.getName());
            nameLabel.setIcon(new DialogFileIcon(theme, dir));
            nameLabel.setForeground(isSelected ? theme.selectionFg()
                    : (dir ? theme.treeAccent() : theme.text()));
            if (dir) {
                metaLabel.setText("folder");
            } else {
                long bytes = value.length();
                metaLabel.setText(bytes < 1024 ? bytes + " B" : (bytes / 1024) + " KB");
            }
            metaLabel.setForeground(isSelected ? theme.selectionFg() : theme.softText());
            return this;
        }
    }

    private static final class DialogFileIcon implements javax.swing.Icon {
        private final Theme theme;
        private final boolean dir;

        DialogFileIcon(Theme theme, boolean dir) {
            this.theme = theme;
            this.dir = dir;
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component c, java.awt.Graphics g0, int x, int y) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            g.setStroke(new java.awt.BasicStroke(1.4f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            if (dir) {
                g.setColor(theme.treeAccent());
                g.drawRoundRect(1, 3, 13, 10, 2, 2);
                g.drawLine(2, 5, 6, 5);
                g.drawLine(6, 5, 8, 3);
            } else {
                g.setColor(theme.softText());
                g.drawRoundRect(3, 1, 10, 13, 2, 2);
                g.drawLine(6, 5, 10, 5);
                g.drawLine(6, 8, 10, 8);
            }
            g.dispose();
        }
    }
}
