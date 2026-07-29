package com.paramhunter;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.contextmenu.InvocationType;

import com.paramhunter.ui.ParamHunterTab;
import com.paramhunter.engine.ParamDiscoveryEngine;
import com.paramhunter.engine.RequestSender;
import com.paramhunter.model.ScanConfig;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ParamHunter implements BurpExtension {
    private MontoyaApi api;
    private ParamHunterTab mainTab;

    @Override
    public void initialize(MontoyaApi api) {
        this.api = api;
        api.extension().setName("ParamHunter");

        api.logging().logToOutput("ParamHunter initialized");

        mainTab = new ParamHunterTab(api);

        api.userInterface().registerSuiteTab("ParamHunter", mainTab);

        api.userInterface().registerContextMenuItemsProvider(new ContextMenuItemsProvider() {
            @Override
            public List<Component> provideMenuItems(ContextMenuEvent event) {
                List<Component> items = new ArrayList<>();

                if (event.isFrom(InvocationType.PROXY_HISTORY,
                        InvocationType.SITE_MAP_TREE,
                        InvocationType.SITE_MAP_TABLE,
                        InvocationType.MESSAGE_EDITOR_REQUEST,
                        InvocationType.MESSAGE_EDITOR_RESPONSE,
                        InvocationType.MESSAGE_VIEWER_REQUEST,
                        InvocationType.MESSAGE_VIEWER_RESPONSE)) {

                    JMenuItem sendItem = new JMenuItem("Send to ParamHunter");
                    sendItem.addActionListener(e -> {
                        HttpRequestResponse selected = null;
                        if (event.messageEditorRequestResponse().isPresent()) {
                            selected = event.messageEditorRequestResponse().get().requestResponse();
                        } else if (!event.selectedRequestResponses().isEmpty()) {
                            selected = event.selectedRequestResponses().get(0);
                        }

                        if (selected != null) {
                            mainTab.loadRequest(selected);
                        }
                    });
                    items.add(sendItem);
                }

                return items;
            }
        });

        api.logging().logToOutput("ParamHunter ready. Use right-click 'Send to ParamHunter' from Proxy/Repeater/Target.");
    }
}
