package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S15b: like {@link UnbundledUrlImportJs}, with {@code /* @vite-ignore *&#47;}
 * so that Vite leaves the import alone when the definition is bundled
 * (profile {@code bundled-url-import-ignored}).
 */
@JsDefinition
public interface UnbundledUrlImportIgnoredJs extends JsInvokers {

    @JsExpression("const module = await import(/* @vite-ignore */ '/acme/unbundled-probe.js'); this.textContent = 'S15b:' + module.probe();")
    void absoluteImport();
}
