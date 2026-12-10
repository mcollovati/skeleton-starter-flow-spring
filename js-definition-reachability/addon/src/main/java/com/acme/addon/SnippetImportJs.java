package com.acme.addon;

import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

/**
 * Add-on snippets that use what modules of the add-on jar export, through
 * {@link JsDefinitionImport} (vaadin/flow#27853). The same modules as
 * {@link ImportBox.ImportBoxJs}: {@code acme-format.js} (in
 * {@code META-INF/frontend}) and {@code acme-label.js} (in
 * {@code META-INF/resources/frontend}).
 * <p>
 * A snippet runs synchronously, so the browser takes the modules when it
 * receives the snippet. With #27821 they are loaded with the views that reach
 * this interface.
 */
@JsDefinition
@JsDefinitionImport(from = "./acme-format.js", defaultExport = "format", exports = "upper")
@JsDefinitionImport(from = "./acme-label.js", namespace = "labels")
public interface SnippetImportJs extends JsSnippets {

    /** N1: a default export and a named export, a capture and a parameter. */
    @JsExpression("return upper(format($0 + ' ' + text));")
    @JsFunctionParameterNames("text")
    JsFunction formatter(String prefix);

    /** N2: a namespace, with the default export reached through it. */
    @JsExpression("return labels.label(text) + ' ' + labels.version + ' ' + labels.default;")
    @JsFunctionParameterNames("text")
    JsFunction labeller();

    /** N3: event data. */
    @JsExpression("return format(event.type + ':' + $0);")
    DomEventData<String> formattedEventType(String suffix);

    /** N4: a filter. */
    @JsExpression("return format(element.dataset.mode) === $0;")
    DomEventFilter modeIs(String formattedMode);

    /**
     * N5: the function that the snippet gives keeps the {@code this} and the
     * {@code arguments} of its caller.
     */
    @JsExpression("return [this && this.id, arguments.length, format(value)].join(' ');")
    @JsFunctionParameterNames("value")
    JsFunction describeCall();

    /**
     * N6: a local {@code const} with the name of an import. The JavaScript of
     * the snippet is the body of an inner function, so it hides the import
     * there, and is valid.
     */
    @JsExpression("const upper = (s) => 'local:' + s; return upper(format($0));")
    JsFunction localShadow(String text);
}
