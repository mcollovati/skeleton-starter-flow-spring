package org.vaadin.example.initializers.lazy;

import org.vaadin.example.initializers.ProbeJs;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.dom.Element;

/**
 * A box whose initializer calls a module that only LazyProbeView reaches.
 * InitializersView creates it through reflection, before that view was shown.
 */
public class LazyProbe extends Div {

    public LazyProbe() {
        super("lazy");
        Element element = getElement();
        element.addJsInitializer(LazyProbeConnector.class,
                (connector, el) -> connector.install(el, "lazy"));
        // An element call that needs the connector
        element.executeJs(ProbeJs.class).call("lazy");
    }
}
