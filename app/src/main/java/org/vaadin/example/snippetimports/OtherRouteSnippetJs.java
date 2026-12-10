package org.vaadin.example.snippetimports;

import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/**
 * Snippets that only {@link SnippetOtherView} reaches (vaadin/flow#27853), so
 * {@code app-snippet-other.js} is only in the chunk of {@code /snippet-other}.
 * {@link SnippetMissingModuleView} gets this interface through reflection, so
 * it does not reach it.
 */
@JsDefinition
@JsDefinitionImport(from = "./app-snippet-other.js", exports = "mark")
public interface OtherRouteSnippetJs extends JsSnippets {

    /** M1 */
    @JsExpression("return mark($0);")
    JsFunction marker(String text);

    /** M2 */
    @JsExpression("return mark(event.type);")
    DomEventData<String> eventMark();

    /** M3 */
    @JsExpression("return mark('x') === 'mark:x';")
    DomEventFilter marked();
}
