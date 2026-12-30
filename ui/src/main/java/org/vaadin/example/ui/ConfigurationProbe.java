package org.vaadin.example.ui;

import java.util.function.Supplier;

import com.vaadin.flow.server.InitParameters;
import com.vaadin.flow.server.VaadinContext;
import com.vaadin.flow.server.startup.ApplicationConfiguration;

/** Describes the configuration in lines that a script can read. */
public final class ConfigurationProbe {

    private ConfigurationProbe() {
    }

    public static String describe(VaadinContext context) {
        ApplicationConfiguration config = ApplicationConfiguration.get(context);
        return "PROBE productionMode=" + config.isProductionMode() + "\n"
                + "PROBE projectFolder="
                + valueOf(() -> config.getProjectFolder()) + "\n"
                + "PROBE frontendFolder="
                + valueOf(() -> config.getFrontendFolder()) + "\n"
                + "PROBE nodeVersion=" + config.getStringProperty(
                        InitParameters.NODE_VERSION, "(default)");
    }

    private static String valueOf(Supplier<Object> value) {
        try {
            return String.valueOf(value.get());
        } catch (RuntimeException e) {
            return "FAILS: " + e.getMessage().lines().findFirst().orElse("");
        }
    }
}
