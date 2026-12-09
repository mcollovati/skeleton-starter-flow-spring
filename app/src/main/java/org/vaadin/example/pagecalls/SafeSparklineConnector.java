package org.vaadin.example.pagecalls;

import java.util.List;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * The sparkline connector as the Page Javadoc of vaadin/flow#27810
 * recommends: the setup call has no owner and carries no data, the data goes
 * in a held call.
 */
@JsDefinition
@JsDefinitionImport(from = "./sparkline.js")
public interface SafeSparklineConnector extends JsModuleInvokers {
    // Runs this.setup($0): draws an empty chart, no data
    void setup(@OptionalElement Element sparkline);

    // Runs this.update($0, $1)
    void update(Element sparkline, List<Integer> values);
}
