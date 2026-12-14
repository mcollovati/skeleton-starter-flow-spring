package org.vaadin.example;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * The {@code @PWA} annotation adds the manifest and the icons, which Spring
 * Security must let an anonymous user load
 * ({@code RequestUtil.isPwaResource}).
 */
@PWA(name = "Spring Security without Boot", shortName = "PR 27805")
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
public class AppShell implements AppShellConfigurator {
}
