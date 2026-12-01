package org.vaadin.example.importonclass;

import com.vaadin.flow.js.JsDefinitionImport;

/**
 * {@code @JsDefinitionImport} on a class, which no definition can extend.
 * Nothing uses this class. Until vaadin/flow#27568 the build logged an error
 * ("Ignoring @JsDefinitionImport on this class") and went on. With the PR
 * (f3a32ff7f8) an optimized production build checks only the classes a route
 * reaches, so it passes; development mode checks every class and stops.
 * Added by the {@code import-on-class} profile only.
 */
@JsDefinitionImport(from = "./app-format.js", defaultExport = "format")
public class ImportOnClass {
}
