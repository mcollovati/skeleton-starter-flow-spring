package org.vaadin.example.bundledurlimportignored;

import com.acme.addon.unbundled.UnbundledUrlImportIgnoredJs;

import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/**
 * Profile {@code bundled-url-import-ignored}: a route names {@code UnbundledUrlImportIgnoredJs}, so the production build
 * puts its dynamic {@code import()} of an absolute URL into the bundle
 * (vaadin/flow#27884, S15).
 */
@Route("bundled-url-import-ignored")
@Uses(UnbundledUrlImportIgnoredJs.class)
public class BundledUrlImportView extends Div {
}
