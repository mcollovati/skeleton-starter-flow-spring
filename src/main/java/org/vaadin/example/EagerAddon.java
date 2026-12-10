package org.vaadin.example;

import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.html.Span;

/** An add-on component whose module compiles strings while it loads. */
@JsModule("./addon-eager.js")
public class EagerAddon extends Span {
}
