package org.vaadin.example;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * The PWA files check three different matchers of the security integration:
 * <ul>
 * <li>{@code sw.js}: permitted by a path that is fixed when the filter chain is
 * built</li>
 * <li>the icons, not at the default path: {@code RequestUtil.isCustomWebIcon},
 * for each request</li>
 * <li>the manifest, not at the default path: {@code RequestUtil.isPwaResource},
 * for each request</li>
 * </ul>
 */
@PWA(name = "Vaadin servlet mapping", shortName = "PR 27892", iconPath = "img/app.png", manifestPath = "app.webmanifest")
@StyleSheet(Lumo.STYLESHEET)
public class AppShell implements AppShellConfigurator {
}
