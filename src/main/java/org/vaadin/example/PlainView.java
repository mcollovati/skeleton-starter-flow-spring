package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("plain")
public class PlainView extends CaseView {

    @Tag("plain-element")
    @JsModule("./plain-element.js")
    static class TestElement extends Component {
    }

    public PlainView() {
        super("Plain CSS import", "plain", true,
                new TestElement());
    }
}
