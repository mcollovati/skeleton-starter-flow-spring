package org.vaadin.example.initializers;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/** Element calls that need what the initializer installs. */
@JsDefinition
public interface ProbeJs extends JsInvokers {

    @JsExpression(ProbeSnippets.LOG
            + "add('call:' + $0 + ':' + (this.$probe ? 'ok' : 'missing'));")
    void call(String label);

    /** Logs which initializer of the given key is installed. */
    @JsExpression(ProbeSnippets.LOG
            + "add('call:' + $0 + ':' + (this['$' + $0] || 'missing'));")
    void callKey(String key);

    @JsExpression("this.$labelBox.setValue($0);")
    void setLabelValue(int value);
}
