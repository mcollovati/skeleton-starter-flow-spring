package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

/** Index of all cases. */
@Route("")
public class MainView extends Div {

    public MainView() {
        add(new H1("CSS imported with ?inline (vaadin/flow#28210)"));
        add(new Div(new RouterLink("The case of the issue", IssueView.class)));
        add(new Div(new RouterLink("TypeScript module", TypeScriptView.class)));
        add(new Div(new RouterLink("Workaround: CSS imported by a nested module",
                NestedView.class)));
        add(new Div(new RouterLink("Plain CSS import", PlainView.class)));
        add(new Div(new RouterLink("Same CSS: plain import first, then ?inline",
                PlainThenInlineView.class)));
        add(new Div(new RouterLink("Same CSS: ?inline first, then plain import",
                InlineThenPlainView.class)));
        add(new Div(new RouterLink("Same CSS: @CssImport and ?inline",
                CssImportView.class)));
        add(new Div(
                new RouterLink("CSS in the themes folder, imported but not used",
                        UnusedThemeView.class)));
    }
}
