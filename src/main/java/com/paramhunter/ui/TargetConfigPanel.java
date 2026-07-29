package com.paramhunter.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.ui.editor.HttpRequestEditor;

import com.paramhunter.model.InjectionPoint;
import com.paramhunter.model.ScanConfig;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class TargetConfigPanel extends JPanel {
    private final MontoyaApi api;
    private final ScanConfig config;

    private JTextField methodField;
    private JTextField urlField;
    private HttpRequestEditor requestEditor;
    private JCheckBox queryCb, bodyCb, jsonCb, headersCb, cookiesCb;
    private JComboBox<String> wordlistCombo;
    private JLabel candidateCountLabel;
    private JSpinner chunkSizeSpinner;
    private JCheckBox autoChunkCb;
    private JSpinner concurrencySpinner;
    private JSpinner delaySpinner;
    private JSpinner timeoutSpinner;
    private JSpinner retrySpinner;
    private JCheckBox scopeOnlyCb;
    private JCheckBox reflectSignalsCb;
    private JCheckBox headerCookieFuzzCb;
    private JTextArea customHeadersArea;

    public TargetConfigPanel(MontoyaApi api, ScanConfig config) {
        this.api = api;
        this.config = config;
        setLayout(new BorderLayout());

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topRow.add(new JLabel("Method:"));
        methodField = new JTextField("GET", 6);
        topRow.add(methodField);
        topRow.add(new JLabel("URL:"));
        urlField = new JTextField(60);
        topRow.add(urlField);

        JPanel requestPanel = new JPanel(new BorderLayout());
        requestPanel.setBorder(new TitledBorder("Request Editor"));
        requestEditor = api.userInterface().createHttpRequestEditor();
        requestPanel.add(requestEditor.uiComponent(), BorderLayout.CENTER);

        JPanel injectionPanel = new JPanel();
        injectionPanel.setBorder(new TitledBorder("Injection Points"));
        queryCb = new JCheckBox("Query params", true);
        bodyCb = new JCheckBox("Body params", true);
        jsonCb = new JCheckBox("JSON body", false);
        headersCb = new JCheckBox("Headers", false);
        cookiesCb = new JCheckBox("Cookies", false);
        injectionPanel.add(queryCb);
        injectionPanel.add(bodyCb);
        injectionPanel.add(jsonCb);
        injectionPanel.add(headersCb);
        injectionPanel.add(cookiesCb);

        JPanel wordlistPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        wordlistPanel.setBorder(new TitledBorder("Wordlist"));
        wordlistCombo = new JComboBox<>(new String[]{"Small (~835)", "Medium (~10K)", "Large (~26K)", "Load custom..."});
        wordlistCombo.setSelectedIndex(1);
        wordlistPanel.add(wordlistCombo);
        wordlistPanel.add(new JLabel("  Candidates:"));
        candidateCountLabel = new JLabel("~10984");
        wordlistPanel.add(candidateCountLabel);
        JButton loadCustomBtn = new JButton("Browse...");
        loadCustomBtn.addActionListener(e -> loadCustomWordlist());
        wordlistPanel.add(loadCustomBtn);

        JPanel advancedPanel = new JPanel(new GridBagLayout());
        advancedPanel.setBorder(new TitledBorder("Advanced Options"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 5, 2, 5);
        gbc.anchor = GridBagConstraints.WEST;

        autoChunkCb = new JCheckBox("Auto chunk size", true);
        autoChunkCb.setToolTipText("Dynamically adjust batch size based on server response");
        gbc.gridx = 0; gbc.gridy = 0;
        advancedPanel.add(autoChunkCb, gbc);

        chunkSizeSpinner = new JSpinner(new SpinnerNumberModel(250, 1, 5000, 10));
        chunkSizeSpinner.setToolTipText("Number of parameters per request batch (when auto is off)");
        gbc.gridx = 1;
        advancedPanel.add(new JLabel("Chunk size:"), gbc);
        gbc.gridx = 2;
        advancedPanel.add(chunkSizeSpinner, gbc);

        concurrencySpinner = new JSpinner(new SpinnerNumberModel(10, 1, 50, 1));
        concurrencySpinner.setToolTipText("Number of concurrent threads for sending requests");
        gbc.gridx = 0; gbc.gridy = 1;
        advancedPanel.add(new JLabel("Concurrency:"), gbc);
        gbc.gridx = 1;
        advancedPanel.add(concurrencySpinner, gbc);

        delaySpinner = new JSpinner(new SpinnerNumberModel(0, 0, 10000, 50));
        delaySpinner.setToolTipText("Milliseconds to wait between requests (0 = no delay)");
        gbc.gridx = 0; gbc.gridy = 2;
        advancedPanel.add(new JLabel("Delay (ms):"), gbc);
        gbc.gridx = 1;
        advancedPanel.add(delaySpinner, gbc);

        timeoutSpinner = new JSpinner(new SpinnerNumberModel(10000, 1000, 60000, 1000));
        timeoutSpinner.setToolTipText("Request timeout in milliseconds");
        gbc.gridx = 0; gbc.gridy = 3;
        advancedPanel.add(new JLabel("Timeout (ms):"), gbc);
        gbc.gridx = 1;
        advancedPanel.add(timeoutSpinner, gbc);

        retrySpinner = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        retrySpinner.setToolTipText("Number of baseline retry attempts");
        gbc.gridx = 2; gbc.gridy = 3;
        advancedPanel.add(new JLabel("Baseline retries:"), gbc);
        gbc.gridx = 3;
        advancedPanel.add(retrySpinner, gbc);

        scopeOnlyCb = new JCheckBox("Restrict to in-scope only", true);
        scopeOnlyCb.setToolTipText("Only allow requests to in-scope targets");
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        advancedPanel.add(scopeOnlyCb, gbc);

        reflectSignalsCb = new JCheckBox("Include reflection-only signals", true);
        reflectSignalsCb.setToolTipText("Flag parameters whose name or canary value is reflected in the response");
        gbc.gridx = 2; gbc.gridy = 4; gbc.gridwidth = 2;
        advancedPanel.add(reflectSignalsCb, gbc);

        headerCookieFuzzCb = new JCheckBox("Enable header/cookie fuzzing", false);
        headerCookieFuzzCb.setToolTipText("Also inject parameters into HTTP headers and cookies (may cause noise)");
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 4;
        advancedPanel.add(headerCookieFuzzCb, gbc);

        JPanel customHeadersPanel = new JPanel(new BorderLayout());
        customHeadersPanel.setBorder(new TitledBorder("Custom Headers (one per line, e.g. Authorization: Bearer xxx)"));
        customHeadersArea = new JTextArea(3, 60);
        customHeadersArea.setToolTipText("Headers to include with every request (e.g. authentication tokens)");
        customHeadersPanel.add(new JScrollPane(customHeadersArea), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(advancedPanel, BorderLayout.NORTH);
        bottom.add(customHeadersPanel, BorderLayout.SOUTH);

        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.add(requestPanel, BorderLayout.CENTER);
        centerWrapper.add(injectionPanel, BorderLayout.SOUTH);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.add(topRow, BorderLayout.NORTH);
        leftPanel.add(centerWrapper, BorderLayout.CENTER);
        leftPanel.add(wordlistPanel, BorderLayout.SOUTH);

        add(leftPanel, BorderLayout.NORTH);
        add(bottom, BorderLayout.CENTER);

        updateFromConfig();
    }

    public void updateFromConfig() {
        methodField.setText(config.getMethod());
        urlField.setText(config.getUrl());
    }

    public void applyConfig() {
        config.setMethod(methodField.getText().trim());
        config.setUrl(urlField.getText().trim());

        List<InjectionPoint> enabled = new ArrayList<>();
        if (queryCb.isSelected()) enabled.add(InjectionPoint.QUERY);
        if (bodyCb.isSelected()) enabled.add(InjectionPoint.BODY);
        if (jsonCb.isSelected()) enabled.add(InjectionPoint.JSON);
        if (headersCb.isSelected()) enabled.add(InjectionPoint.HEADERS);
        if (cookiesCb.isSelected()) enabled.add(InjectionPoint.COOKIES);
        config.setEnabledInjectionPoints(enabled);

        switch (wordlistCombo.getSelectedIndex()) {
            case 0: config.setWordlistSize(ScanConfig.WordlistSize.SMALL); break;
            case 1: config.setWordlistSize(ScanConfig.WordlistSize.MEDIUM); break;
            case 2: config.setWordlistSize(ScanConfig.WordlistSize.LARGE); break;
            default: config.setWordlistSize(ScanConfig.WordlistSize.CUSTOM); break;
        }

        config.setAutoChunkSize(autoChunkCb.isSelected());
        config.setChunkSize((Integer) chunkSizeSpinner.getValue());
        config.setConcurrency((Integer) concurrencySpinner.getValue());
        config.setRequestDelayMs((Integer) delaySpinner.getValue());
        config.setTimeoutMs((Integer) timeoutSpinner.getValue());
        config.setStableBaselineRetries((Integer) retrySpinner.getValue());
        config.setRestrictToScope(scopeOnlyCb.isSelected());
        config.setIncludeReflectionSignals(reflectSignalsCb.isSelected());
        config.setEnableHeaderCookieFuzzing(headerCookieFuzzCb.isSelected());

        String customHeaders = customHeadersArea.getText();
        if (customHeaders != null && !customHeaders.trim().isEmpty()) {
            config.setCustomHeaders(List.of(customHeaders.split("\n")));
        }
    }

    private void loadCustomWordlist() {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            String path = chooser.getSelectedFile().getAbsolutePath();
            config.setCustomWordlistPath(path);
            wordlistCombo.setSelectedIndex(3);
            try {
                int count = com.paramhunter.util.WordlistLoader.loadWordlistFromFile(path).size();
                candidateCountLabel.setText("~" + count);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error loading wordlist: " + e.getMessage());
            }
        }
    }
}
