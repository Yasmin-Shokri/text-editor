package gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * VS Code-style integrated terminal panel backed by the system shell.
 */
class TerminalPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private Theme theme = Theme.DARK;
    private File workingDir;
    private final JPanel header = new JPanel(new BorderLayout());
    private final JLabel titleLabel = new JLabel("TERMINAL");
    private final JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    private final JButton clearBtn = new JButton("Clear");
    private final JButton restartBtn = new JButton("Restart");
    private final JButton closeBtn = new JButton();
    private final JTextArea output = new JTextArea();
    private final JScrollPane scroll = new JScrollPane(output);
    private final JPanel inputRow = new JPanel(new BorderLayout(6, 0));
    private final JLabel promptLabel = new JLabel("$");
    private final JTextField inputField = new JTextField();

    private final List<String> cmdHistory = new ArrayList<>();
    private int historyIdx = -1;
    private Process process;
    private BufferedWriter processIn;

    TerminalPanel(File workingDir, Runnable onClose) {
        super(new BorderLayout(0, 0));
        this.workingDir = workingDir != null && workingDir.isDirectory() ? workingDir : new File(".");
        setPreferredSize(new Dimension(600, 210));
        setMinimumSize(new Dimension(200, 100));

        clearBtn.setFocusable(false);
        clearBtn.addActionListener(e -> output.setText(""));
        restartBtn.setFocusable(false);
        restartBtn.addActionListener(e -> restartShell());
        closeBtn.setFocusable(false);
        closeBtn.setToolTipText("Close Terminal (Ctrl+`)");
        closeBtn.addActionListener(e -> {
            if (onClose != null) {
                onClose.run();
            }
        });

        headerButtons.add(clearBtn);
        headerButtons.add(restartBtn);
        headerButtons.add(closeBtn);
        header.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 8));
        header.add(titleLabel, BorderLayout.WEST);
        header.add(headerButtons, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        add(scroll, BorderLayout.CENTER);

        inputRow.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        inputRow.add(promptLabel, BorderLayout.WEST);
        inputRow.add(inputField, BorderLayout.CENTER);
        add(inputRow, BorderLayout.SOUTH);

        inputField.addActionListener(e -> sendCommand());
        inputField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) {
                    navigateHistory(-1);
                    e.consume();
                } else if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                    navigateHistory(1);
                    e.consume();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_L) {
                    output.setText("");
                    e.consume();
                } else if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_C) {
                    inputField.setText("");
                    e.consume();
                }
            }
        });

        applyTheme();
        startShell();
    }

    void setTheme(Theme theme) {
        this.theme = theme;
        applyTheme();
    }

    private void applyTheme() {
        theme.stylePanel(this);
        theme.stylePanel(header);
        theme.stylePanel(headerButtons);
        theme.stylePanel(inputRow);
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border()));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, theme.border()),
                BorderFactory.createEmptyBorder(4, 12, 4, 8)));

        titleLabel.setFont(Theme.uiFont(Font.BOLD, 12f));
        titleLabel.setForeground(theme.softText());

        theme.styleFlatButton(clearBtn);
        theme.styleFlatButton(restartBtn);
        theme.styleFlatButton(closeBtn);
        closeBtn.setIcon(theme.icon(Theme.IconType.CLOSE, 16));

        output.setFont(Theme.monoFont(Font.PLAIN, 14.5f));
        theme.styleTextArea(output);
        theme.styleScrollPane(scroll, theme.canvasBg(), false);
        scroll.setBorder(null);

        promptLabel.setFont(Theme.monoFont(Font.BOLD, 14.5f));
        promptLabel.setForeground(theme.treeAccent());
        theme.styleTextField(inputField);
        inputRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, theme.border()),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        repaint();
    }

    void focusInput() {
        inputField.requestFocusInWindow();
    }

    boolean hasTerminalFocus() {
        return inputField.isFocusOwner() || output.isFocusOwner();
    }

    void setWorkingDirectory(File dir) {
        if (dir != null && dir.isDirectory()) {
            this.workingDir = dir;
        }
    }

    private void startShell() {
        stopShell();
        try {
            boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
            ProcessBuilder pb = isWindows
                    ? new ProcessBuilder("powershell.exe")
                    : new ProcessBuilder("/bin/bash");
            pb.directory(workingDir);
            pb.redirectErrorStream(true);
            process = pb.start();
            processIn = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
            if (!isWindows) {
                processIn.write("ls() { command ls -C -T 0 -w \"${COLUMNS:-80}\" \"$@\"; }\n");
                processIn.flush();
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            Thread t = new Thread(() -> {
                try {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String text = line.stripTrailing();
                        SwingUtilities.invokeLater(() -> {
                            output.append(text + "\n");
                            output.setCaretPosition(output.getDocument().getLength());
                        });
                    }
                } catch (Exception ignored) {
                    // stream closed
                }
            }, "EditorTerminalReader");
            t.setDaemon(true);
            t.start();
        } catch (Exception e) {
            output.append("Failed to start shell: " + e.getMessage() + "\n");
        }
    }

    private void restartShell() {
        output.setText("");
        startShell();
        focusInput();
    }

    void stopShell() {
        if (process != null) {
            process.destroyForcibly();
            process = null;
            processIn = null;
        }
    }

    private void sendCommand() {
        String cmd = inputField.getText();
        inputField.setText("");
        if (!cmd.trim().isEmpty()) {
            cmdHistory.add(cmd);
            historyIdx = cmdHistory.size();
        }
        if (cmd.trim().equals("clear") || cmd.trim().equals("cls")) {
            output.setText("");
            return;
        }
        output.append("$ " + cmd + "\n");
        output.setCaretPosition(output.getDocument().getLength());
        if (processIn != null) {
            try {
                String toSend = cmd;
                boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
                if (!isWindows && cmd.trim().matches("ls(\\s.*)?")) {
                    int charWidth = output.getFontMetrics(output.getFont()).charWidth('m');
                    int usable = output.getWidth() - output.getInsets().left - output.getInsets().right;
                    toSend = "COLUMNS=" + Math.max(20, usable / charWidth) + "; " + cmd;
                }
                processIn.write(toSend);
                processIn.newLine();
                processIn.flush();
            } catch (Exception e) {
                output.append("Error: " + e.getMessage() + "\n");
            }
        }
    }

    private void navigateHistory(int dir) {
        if (cmdHistory.isEmpty())
            return;
        historyIdx = Math.max(0, Math.min(cmdHistory.size(), historyIdx + dir));
        if (historyIdx < cmdHistory.size()) {
            inputField.setText(cmdHistory.get(historyIdx));
        } else {
            inputField.setText("");
        }
    }
}
