package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S15: a dynamic {@code import()} of an absolute URL, as vaadin/flow#27885
 * suggests for JavaScript sent as a string. It works as a string, but when a
 * route reaches the definition the production build fails: Vite can not
 * resolve {@code /acme/unbundled-probe.js} (profile
 * {@code bundled-url-import}). So {@code uses-fix} does not name it.
 * <p>
 * Only in the add-on profile prod-only: development mode puts every definition
 * into the generated file, and there Vite fails on the URL too.
 */
@JsDefinition
public interface UnbundledUrlImportJs extends JsInvokers {

    @JsExpression("const module = await import('/acme/unbundled-probe.js'); this.textContent = 'S15:' + module.probe();")
    void absoluteImport();
}
