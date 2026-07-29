package com.paramhunter.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpHeader;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;

import java.util.stream.Collectors;

import com.paramhunter.engine.ParamDiscoveryEngine;
import com.paramhunter.engine.ParamDiscoveryEngine.ProgressInfo;
import com.paramhunter.engine.RequestSender;
import com.paramhunter.model.Finding;
import com.paramhunter.model.ScanConfig;
import com.paramhunter.util.WordlistLoader;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ParamHunterTab extends JPanel {
    private final MontoyaApi api;
    private final ScanConfig config;
    private final TargetConfigPanel targetConfigPanel;
    private final ControlBarPanel controlBar;
    private final LiveConsolePanel console;
    private final ResultsTablePanel resultsPanel;
    private final WordlistManager wordlistManager;

    private ParamDiscoveryEngine engine;
    private ExecutorService engineExecutor;
    private volatile boolean scanning = false;

    public ParamHunterTab(MontoyaApi api) {
        this.api = api;
        this.config = ScanConfig.createDefault();
        this.wordlistManager = new WordlistManager();
        this.targetConfigPanel = new TargetConfigPanel(api, config);
        this.controlBar = new ControlBarPanel(this::startScan, this::pauseScan, this::stopScan);
        this.console = new LiveConsolePanel();
        this.resultsPanel = new ResultsTablePanel(api);

        setLayout(new BorderLayout());

        JTabbedPane tabbedPane = new JTabbedPane();

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(targetConfigPanel, BorderLayout.CENTER);
        topPanel.add(controlBar, BorderLayout.SOUTH);

        tabbedPane.addTab("Target & Config", topPanel);
        tabbedPane.addTab("Live Console", console);
        tabbedPane.addTab("Results", resultsPanel);

        add(tabbedPane, BorderLayout.CENTER);
    }

    public void loadRequest(HttpRequestResponse requestResponse) {
        HttpRequest req = requestResponse.request();
        if (req != null) {
            config.setMethod(req.method());
            config.setUrl(req.url());
            config.setHeaders(req.headers().stream()
                    .map(h -> h.name() + ": " + h.value())
                    .collect(Collectors.joining("\n")));
            String body = req.bodyToString();
            config.setBody(body != null ? body : "");
            targetConfigPanel.updateFromConfig();
            console.log("Loaded request: " + req.method() + " " + req.url());
        }
    }

    private void startScan() {
        if (scanning) return;
        scanning = true;
        controlBar.setScanning(true);
        resultsPanel.clearResults();
        console.clear();

        targetConfigPanel.applyConfig();

        List<String> wordlist;
        try {
            wordlist = wordlistManager.loadWordlist(config);
        } catch (IOException e) {
            console.logError("Failed to load wordlist: " + e.getMessage());
            scanning = false;
            controlBar.setScanning(false);
            return;
        }

        console.log("Loaded " + wordlist.size() + " candidates");
        console.log("Target: " + config.getMethod() + " " + config.getUrl());

        RequestSender sender = new RequestSender(api.http());
        engine = new ParamDiscoveryEngine(sender, config);

        engine.setLogCallback(msg -> SwingUtilities.invokeLater(() -> console.log(msg)));
        engine.setFindingCallback(finding -> SwingUtilities.invokeLater(() -> resultsPanel.addFinding(finding)));
        engine.setProgressCallback(progress -> SwingUtilities.invokeLater(() ->
                controlBar.updateProgress(progress.tested, progress.total, progress.currentBatch, progress.totalBatches)));

        engineExecutor = Executors.newSingleThreadExecutor();
        engineExecutor.submit(() -> {
            try {
                engine.runDiscovery(wordlist);
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> console.logError("Engine error: " + e.getMessage()));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    scanning = false;
                    controlBar.setScanning(false);
                    console.log("Scan completed.");
                });
            }
        });
    }

    private void pauseScan() {
        if (engine != null && engine.isRunning()) {
            if (engine.isPaused()) {
                engine.resume();
                controlBar.setPaused(false);
                console.log("Resumed");
            } else {
                engine.pause();
                controlBar.setPaused(true);
                console.log("Paused");
            }
        }
    }

    private void stopScan() {
        if (engine != null) {
            engine.stop();
        }
        if (engineExecutor != null) {
            engineExecutor.shutdownNow();
        }
        scanning = false;
        controlBar.setScanning(false);
        console.log("Stopped by user");
    }
}
