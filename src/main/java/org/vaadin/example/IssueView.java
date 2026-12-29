package org.vaadin.example;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.router.Route;

@Route("issue")
public class IssueView extends CaseView {

    @Tag("my-element")
    @JsModule("./my-element.js")
    static class TestElement extends Component {
    }

    public IssueView() {
        super("The case of the issue", "issue", false,
                new TestElement());
    }
}
