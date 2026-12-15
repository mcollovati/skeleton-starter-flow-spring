package org.vaadin.example.bundledurlimport;

import com.acme.addon.unbundled.UnbundledUrlImportJs;

import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/**
 * Profile {@code bundled-url-import}: a route names {@code UnbundledUrlImportJs}, so the production build
 * puts its dynamic {@code import()} of an absolute URL into the bundle
 * (vaadin/flow#27884, S15).
 */
@Route("bundled-url-import")
@Uses(UnbundledUrlImportJs.class)
public class BundledUrlImportView extends Div {
}
