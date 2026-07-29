package com.paramhunter.ui;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import burp.api.montoya.ui.editor.HttpRequestEditor;
import burp.api.montoya.ui.editor.HttpResponseEditor;

import com.paramhunter.model.Finding;
import com.paramhunter.util.ExportUtils;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;

public class ResultsTablePanel extends JPanel {
    private final MontoyaApi api;
    private final FindingsTableModel tableModel;
    private final JTable table;
    private final HttpRequestEditor requestViewer;
    private final HttpResponseEditor responseViewer;
    private final JLabel detailLabel;

    private final List<Finding> findings = new ArrayList<>();

    public ResultsTablePanel(MontoyaApi api) {
        this.api = api;
        setLayout(new BorderLayout());

        tableModel = new FindingsTableModel();
        table = new JTable(tableModel);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetail(table.getSelectedRow());
            }
        });

        JPopupMenu popup = new JPopupMenu();
        JMenuItem repeaterItem = new JMenuItem("Send to Repeater");
        repeaterItem.addActionListener(e -> sendToRepeater());
        JMenuItem copyCurlItem = new JMenuItem("Copy as curl");
        copyCurlItem.addActionListener(e -> copyAsCurl());
        JMenuItem copyRequestItem = new JMenuItem("Copy request");
        copyRequestItem.addActionListener(e -> copyRequest());
        JMenuItem falsePositiveItem = new JMenuItem("Mark as false positive");
        falsePositiveItem.addActionListener(e -> markFalsePositive());
        popup.add(repeaterItem);
        popup.add(copyCurlItem);
        popup.add(copyRequestItem);
        popup.add(falsePositiveItem);
        table.setComponentPopupMenu(popup);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(800, 200));

        JPanel detailPanel = new JPanel(new BorderLayout());
        detailLabel = new JLabel("Select a finding to view details");
        detailLabel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JSplitPane viewerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        requestViewer = api.userInterface().createHttpRequestEditor();
        responseViewer = api.userInterface().createHttpResponseEditor();
        viewerSplit.setLeftComponent(requestViewer.uiComponent());
        viewerSplit.setRightComponent(responseViewer.uiComponent());
        viewerSplit.setResizeWeight(0.5);

        detailPanel.add(detailLabel, BorderLayout.NORTH);
        detailPanel.add(viewerSplit, BorderLayout.CENTER);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, detailPanel);
        mainSplit.setResizeWeight(0.4);
        add(mainSplit, BorderLayout.CENTER);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton exportCsvBtn = new JButton("Export CSV");
        exportCsvBtn.addActionListener(e -> exportCsv());
        JButton exportJsonBtn = new JButton("Export JSON");
        exportJsonBtn.addActionListener(e -> exportJson());
        JButton exportMdBtn = new JButton("Export Markdown");
        exportMdBtn.addActionListener(e -> exportMarkdown());
        toolbar.add(exportCsvBtn);
        toolbar.add(exportJsonBtn);
        toolbar.add(exportMdBtn);
        add(toolbar, BorderLayout.SOUTH);
    }

    public void addFinding(Finding finding) {
        findings.add(finding);
        tableModel.fireTableDataChanged();
    }

    public void clearResults() {
        findings.clear();
        tableModel.fireTableDataChanged();
        detailLabel.setText("Select a finding to view details");
    }

    private void showDetail(int row) {
        if (row < 0 || row >= findings.size()) return;
        int modelRow = table.convertRowIndexToModel(row);
        Finding f = findings.get(modelRow);
        detailLabel.setText("Detail: " + f.getParamName() + " (" + f.getEvidenceType() + ")");

        String reqStr = f.getRequest();
        if (reqStr != null && !reqStr.isEmpty()) {
            try {
                HttpRequest req = HttpRequest.httpRequest(reqStr);
                requestViewer.setRequest(req);
            } catch (Exception e) {
                requestViewer.setRequest(HttpRequest.httpRequest("GET / HTTP/1.1\nHost: localhost"));
            }
        }

        String respSnippet = f.getResponseSnippet();
        if (respSnippet != null && !respSnippet.isEmpty()) {
            try {
                HttpResponse resp = HttpResponse.httpResponse(respSnippet);
                responseViewer.setResponse(resp);
            } catch (Exception e) {
                // ignore
            }
        }
    }

    private void sendToRepeater() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int modelRow = table.convertRowIndexToModel(row);
        Finding f = findings.get(modelRow);
        try {
            HttpRequest req = HttpRequest.httpRequest(f.getRequest());
            api.repeater().sendToRepeater(req, "ParamHunter: " + f.getParamName());
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Could not send to Repeater: " + e.getMessage());
        }
    }

    private void copyAsCurl() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int modelRow = table.convertRowIndexToModel(row);
        Finding f = findings.get(modelRow);
        String curl = toCurl(f.getRequest());
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(curl), null);
    }

    private void copyRequest() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int modelRow = table.convertRowIndexToModel(row);
        Finding f = findings.get(modelRow);
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(f.getRequest()), null);
    }

    private void markFalsePositive() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int modelRow = table.convertRowIndexToModel(row);
        findings.remove(modelRow);
        tableModel.fireTableDataChanged();
    }

    private String toCurl(String requestStr) {
        if (requestStr == null || requestStr.isEmpty()) return "";
        String[] lines = requestStr.split("\n", -1);
        if (lines.length == 0) return "";
        String[] requestLine = lines[0].split(" ", 3);
        String method = requestLine.length > 0 ? requestLine[0] : "GET";
        String url = requestLine.length > 1 ? requestLine[1] : "/";
        StringBuilder curl = new StringBuilder("curl -X ").append(method).append(" '").append(url).append("'");
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].contains(":")) {
                int colon = lines[i].indexOf(':');
                String name = lines[i].substring(0, colon).trim();
                String value = lines[i].substring(colon + 1).trim();
                if (!name.equalsIgnoreCase("Content-Length") && !name.equalsIgnoreCase("Host")) {
                    curl.append(" -H '").append(name).append(": ").append(value).append("'");
                }
            }
        }
        return curl.toString();
    }

    private void exportCsv() {
        String csv = ExportUtils.toCsv(findings);
        saveFile(csv, "csv");
    }

    private void exportJson() {
        String json = ExportUtils.toJson(findings);
        saveFile(json, "json");
    }

    private void exportMarkdown() {
        String md = ExportUtils.toMarkdown(findings);
        saveFile(md, "md");
    }

    private void saveFile(String content, String ext) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("paramhunter_results." + ext));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                java.nio.file.Files.writeString(chooser.getSelectedFile().toPath(), content);
                JOptionPane.showMessageDialog(this, "Saved to " + chooser.getSelectedFile().getName());
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error saving: " + e.getMessage());
            }
        }
    }

    private static class FindingsTableModel extends AbstractTableModel {
        private final List<Finding> data = new ArrayList<>();
        private final String[] columns = {"Parameter", "Injection Point", "Evidence Type", "Confidence", "Status Code", "Length \u0394"};

        @Override
        public int getRowCount() { return data.size(); }
        @Override
        public int getColumnCount() { return columns.length; }
        @Override
        public String getColumnName(int col) { return columns[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Finding f = data.get(row);
            return switch (col) {
                case 0 -> f.getParamName();
                case 1 -> f.getInjectionPoint().getDisplayName();
                case 2 -> f.getEvidenceType();
                case 3 -> f.getConfidence();
                case 4 -> f.getStatusCode();
                case 5 -> f.getContentLengthDelta();
                default -> "";
            };
        }

        public void add(Finding f) { data.add(f); fireTableRowsInserted(data.size() - 1, data.size() - 1); }
        public void remove(int row) { data.remove(row); fireTableRowsDeleted(row, row); }
        public Finding get(int row) { return data.get(row); }
        public void clear() { int size = data.size(); data.clear(); fireTableRowsDeleted(0, Math.max(0, size - 1)); }

        @Override
        public void fireTableDataChanged() {
            super.fireTableDataChanged();
        }
    }
}
