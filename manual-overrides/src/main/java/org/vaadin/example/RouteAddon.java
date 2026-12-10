package org.vaadin.example;

import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Span;

/** An add-on component in the route view (not in the layout) whose module compiles strings while it loads. */
@JsModule("./addon-route.js")
public class RouteAddon extends Span {
}
