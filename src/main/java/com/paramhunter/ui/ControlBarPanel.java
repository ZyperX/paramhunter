package com.paramhunter.ui;

import javax.swing.*;
import java.awt.*;

public class ControlBarPanel extends JPanel {
    private final JButton startBtn;
    private final JButton pauseBtn;
    private final JButton stopBtn;
    private final JProgressBar progressBar;
    private final JLabel statusLabel;
    private final JLabel progressLabel;

    private final Runnable startAction;
    private final Runnable pauseAction;
    private final Runnable stopAction;

    public ControlBarPanel(Runnable startAction, Runnable pauseAction, Runnable stopAction) {
        this.startAction = startAction;
        this.pauseAction = pauseAction;
        this.stopAction = stopAction;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        startBtn = new JButton("Start Scan");
        pauseBtn = new JButton("Pause");
        stopBtn = new JButton("Stop");
        pauseBtn.setEnabled(false);
        stopBtn.setEnabled(false);

        startBtn.addActionListener(e -> startAction.run());
        pauseBtn.addActionListener(e -> pauseAction.run());
        stopBtn.addActionListener(e -> stopAction.run());

        buttonPanel.add(startBtn);
        buttonPanel.add(pauseBtn);
        buttonPanel.add(stopBtn);

        JPanel progressPanel = new JPanel(new BorderLayout(5, 0));
        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressLabel = new JLabel("Ready");
        statusLabel = new JLabel(" ");

        progressPanel.add(progressBar, BorderLayout.CENTER);
        progressPanel.add(progressLabel, BorderLayout.EAST);

        add(buttonPanel, BorderLayout.WEST);
        add(progressPanel, BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    public void setScanning(boolean scanning) {
        startBtn.setEnabled(!scanning);
        pauseBtn.setEnabled(scanning);
        stopBtn.setEnabled(scanning);
        if (!scanning) {
            pauseBtn.setText("Pause");
            statusLabel.setText(" ");
        }
    }

    public void setPaused(boolean paused) {
        pauseBtn.setText(paused ? "Resume" : "Pause");
        statusLabel.setText(paused ? "PAUSED" : " ");
    }

    public void updateProgress(int tested, int total, int currentBatch, int totalBatches) {
        if (total > 0) {
            int pct = (int) ((double) tested / total * 100);
            progressBar.setValue(Math.min(pct, 100));
            progressBar.setString(tested + " / " + total + " (" + pct + "%)");
        }
        progressLabel.setText("Batch " + currentBatch + "/" + totalBatches);
    }

    public void reset() {
        progressBar.setValue(0);
        progressBar.setString("0 / 0 (0%)");
        progressLabel.setText("Ready");
        statusLabel.setText(" ");
    }
}
