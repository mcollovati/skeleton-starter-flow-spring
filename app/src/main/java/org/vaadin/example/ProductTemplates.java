package org.vaadin.example;

import com.vaadin.flow.data.renderer.CompiledLitTemplate;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface ProductTemplates extends JsSnippets {

    @JsExpression("return html`<span class='product-name' @click=${functions.select}>${item.name}</span>`;")
    CompiledLitTemplate name();
}
