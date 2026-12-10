package com.acme.addon;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsSnippets;

/**
 * Not used by the application (vaadin/flow#27077). With {@code optimizeBundle}
 * the production build must leave out both the definition and the bundled
 * filter and event data of the event, because no route reaches this class.
 */
public class UnusedDefinition extends Div {

    @JsDefinition
    public interface UnusedJs extends JsInvokers {
        @JsExpression("return 'acme-unused-definition'")
        PendingJavaScriptResult unusedMarker();
    }

    /**
     * The shorthand of vaadin/flow#27441 in a definition that no route
     * reaches: its function ({@code this.acmeUnusedShorthand()}) may not be in
     * the bundle either.
     */
    @JsDefinition
    public interface UnusedShorthandJs extends JsInvokers {
        void acmeUnusedShorthand();
    }

    /**
     * Imports a module of the add-on with {@code @JsDefinitionImport}
     * (vaadin/flow#27423) in a definition that no route reaches: neither its
     * function nor {@code acme-unused-import.js} may be in the bundle.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./acme-unused-import.js", exports = "marker")
    public interface UnusedImportJs extends JsInvokers {
        @JsExpression("return marker")
        PendingJavaScriptResult unusedImportMarker();
    }

    /**
     * A snippet that imports a module of the add-on (vaadin/flow#27853), in a
     * definition that no route reaches: neither its function nor
     * {@code acme-unused-snippet-import.js} may be in the bundle.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./acme-unused-snippet-import.js", exports = "unusedSnippetMarker")
    public interface UnusedSnippetImportJs extends JsSnippets {
        @JsExpression("return unusedSnippetMarker();")
        JsFunction unusedSnippet();
    }

    @DomEvent(value = "keydown", filter = "event.key === 'AcmeUnusedKey'")
    public static class UnusedEvent extends ComponentEvent<UnusedDefinition> {
        public UnusedEvent(UnusedDefinition source, boolean fromClient,
                @EventData("'acme-unused-event-data'") String data) {
            super(source, fromClient);
        }
    }
}
