package org.vaadin.example.importonclassreached;

import com.vaadin.flow.js.JsDefinitionImport;

/**
 * {@code @JsDefinitionImport} on a class that a route uses
 * ({@link ReachedImportOnClassView}). The build must stop on it
 * (vaadin/flow#27568). Added by the {@code import-on-class-reached} profile.
 */
@JsDefinitionImport(from = "./app-format.js", defaultExport = "format")
public class ReachedImportOnClass {

    public String name() {
        return "reached";
    }
}
