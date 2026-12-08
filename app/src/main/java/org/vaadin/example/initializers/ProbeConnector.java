package org.vaadin.example.initializers;

import java.util.List;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

@JsDefinition
@JsDefinitionImport(from = "./initializer-probe.js")
public interface ProbeConnector extends JsModuleInvokers {

    void install(Element element, String label);

    void installLater(Element element, String label);

    void installBad(Element element, String label);

    void pageCall(Element element, String label);

    void installWithData(Element element, String label, List<String> data);

    void installWith(Element element, String label, Element other);

    void installThrows(Element element, String label);
}
