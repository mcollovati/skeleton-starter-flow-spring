package org.vaadin.example.initializers;

import java.util.List;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/**
 * Initializers that install a probe on their element ({@code this.$probe}) and
 * write each step to {@code window.__initLog} and to the log box of the view.
 */
@JsDefinition
public interface ProbeSnippets extends JsSnippets {

    String LOG = """
            const add = (entry) => {
                const log = (window.__initLog = window.__initLog || []);
                log.push(entry);
                const box = document.getElementById('init-log');
                if (box) { box.textContent = log.join('\\n'); }
            };
            """;

    String INSTALL = """
            this.$probe = $0;
            return () => {
                add('cleanup:' + $0);
                delete this.$probe;
            };""";

    @JsExpression(LOG + "add('init:' + $0);\n" + INSTALL)
    JsFunction install(String label);

    @JsExpression(LOG + "add('init:' + $0 + ':data=' + $1.join('|'));\n"
            + INSTALL)
    JsFunction installWithData(String label, List<String> data);

    @JsExpression(LOG + """
            add('init:' + $0 + ':other=' + ($1 instanceof Element
                ? ($1.isConnected ? 'connected' : 'detached') : String($1)));
            """ + INSTALL)
    JsFunction installWithOther(String label, Element other);

    /** Keeps its state under its own key, so two of them are independent. */
    @JsExpression(LOG + """
            add('init:' + $1);
            this['$' + $0] = $1;
            return () => {
                add('cleanup:' + $1);
                delete this['$' + $0];
            };""")
    JsFunction installKey(String key, String label);

    @JsExpression(LOG + "add('init:' + $0);\nreturn 42;")
    JsFunction returnsNumber(String label);

    @JsExpression(LOG + "add('init:' + $0);\n"
            + "return Promise.resolve(() => add('cleanup:' + $0));")
    JsFunction returnsPromise(String label);

    @JsExpression(LOG + "add('init:' + $0);\n"
            + "throw new Error('probe ' + $0 + ' throws');")
    JsFunction throwing(String label);

    /** The connector of {@link LabelBox}, with the text format as a capture. */
    @JsExpression("""
            const label = document.createElement('span');
            this.append(label);
            this.$labelBox = { setValue: (value) => {
                label.textContent = value + ' ' + $0;
            } };
            return () => {
                label.remove();
                delete this.$labelBox;
            };""")
    JsFunction labelConnector(String unit);
}
