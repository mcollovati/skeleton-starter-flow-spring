package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * R1: a method that must run from the bundle (vaadin/flow#27889), for example
 * because the build has to transpile it. No route reaches it, so the bundle
 * lacks it, and it must not be sent as a string: it behaves like N1. Only in
 * the profile requires-bundle, as only Flow with that change has the
 * attribute.
 */
@JsDefinition
public interface UnbundledRequiresBundleJs extends JsInvokers {

    @JsExpression(value = "this.textContent = 'R1:' + 'bundled';", requiresBundle = true)
    void mark();
}
