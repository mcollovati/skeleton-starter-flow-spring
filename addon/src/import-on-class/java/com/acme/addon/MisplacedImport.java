package com.acme.addon;

import com.vaadin.flow.js.JsDefinitionImport;

/**
 * An add-on class with {@code @JsDefinitionImport}, which works only on
 * interfaces (vaadin/flow#27568). Only the addon-import-on-class-reached
 * profile of the application uses it. Added by the
 * {@code import-on-class} profile of the add-on only.
 */
@JsDefinitionImport(from = "./acme-format.js", defaultExport = "format")
public class MisplacedImport {
}
