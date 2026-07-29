package com.paramhunter.ui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class LiveConsolePanel extends JPanel {
    private final JTextPane textPane;
    private final StyledDocument doc;
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MAX_LINES = 5000;

    public LiveConsolePanel() {
        setLayout(new BorderLayout());

        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setBackground(new Color(30, 30, 30));
        doc = textPane.getStyledDocument();

        JScrollPane scrollPane = new JScrollPane(textPane);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane, BorderLayout.CENTER);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton clearBtn = new JButton("Clear");
        clearBtn.addActionListener(e -> clear());
        toolbar.add(clearBtn);
        add(toolbar, BorderLayout.NORTH);
    }

    public void log(String message) {
        appendMessage(message, Color.GRAY);
    }

    public void logInfo(String message) {
        appendMessage(message, Color.CYAN);
    }

    public void logSignal(String message) {
        appendMessage(message, new Color(255, 165, 0));
    }

    public void logFinding(String message) {
        appendMessage(message, new Color(0, 200, 0));
    }

    public void logError(String message) {
        appendMessage(message, Color.RED);
    }

    private void appendMessage(String message, Color color) {
        SwingUtilities.invokeLater(() -> {
            try {
                if (doc.getLength() > 0) {
                    doc.insertString(doc.getLength(), "\n", null);
                }

                String timestamp = LocalTime.now().format(timeFormatter);
                String line = "[" + timestamp + "] " + message;

                SimpleAttributeSet attrs = new SimpleAttributeSet();
                StyleConstants.setForeground(attrs, color);
                StyleConstants.setFontFamily(attrs, "Monospaced");
                StyleConstants.setFontSize(attrs, 12);

                doc.insertString(doc.getLength(), line, attrs);

                int elementCount = doc.getDefaultRootElement().getElementCount();
                if (elementCount > MAX_LINES) {
                    int endOffset = doc.getDefaultRootElement().getElement(elementCount - MAX_LINES).getEndOffset();
                    doc.remove(0, endOffset);
                }

                textPane.setCaretPosition(doc.getLength());
            } catch (BadLocationException e) {
                // ignore
            }
        });
    }

    public void clear() {
        SwingUtilities.invokeLater(() -> {
            try {
                doc.remove(0, doc.getLength());
            } catch (BadLocationException e) {
                // ignore
            }
        });
    }
}
