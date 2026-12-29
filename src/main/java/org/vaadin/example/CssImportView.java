package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("css-import")
public class CssImportView extends CaseView {

    @Tag("css-import-element")
    @CssImport("./css-import.css")
    @JsModule("./css-import-element.js")
    static class TestElement extends Component {
    }

    public CssImportView() {
        super("Same CSS: @CssImport and ?inline", "css-import", true,
                new TestElement());
    }
}
