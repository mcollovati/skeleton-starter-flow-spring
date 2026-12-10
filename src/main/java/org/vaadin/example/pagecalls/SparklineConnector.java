package org.vaadin.example.pagecalls;

import java.util.List;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The functions of sparkline.js. update depends on init, so the guide says to
 * use JsModuleInvokers.
 */
@JsDefinition
@JsDefinitionImport(from = "./sparkline.js")
public interface SparklineConnector extends JsModuleInvokers {

    // Runs this.init($0, $1), where this is the module
    void init(Element sparkline, List<Integer> values);

    // Runs this.update($0, $1)
    void update(Element sparkline, List<Integer> values);
}
