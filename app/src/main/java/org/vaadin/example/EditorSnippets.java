package org.vaadin.example;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface EditorSnippets extends JsSnippets {

    /** Locates the input of the editor panel to listen for shortcuts on. */
    @JsExpression("return this.querySelector('input');")
    JsFunction editorInput();
}
