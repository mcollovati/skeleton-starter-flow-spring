package org.vaadin.example.snippetimports;

import org.vaadin.example.Helps;
import org.vaadin.example.PageHelp;

import org.vaadin.example.snippetimports.AppSnippetImports.StatusJs;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;

/**
 * The only route that reaches {@link OtherRouteSnippetJs} (vaadin/flow#27853):
 * it uses a snippet when it is shown. The link goes back to
 * {@link SnippetMissingModuleView} through the router, in the same UI.
 */
@Route("snippet-other")
public class SnippetOtherView extends Div implements PageHelp {

    @Override
    public PageHelp.Help help() {
        return Helps.SNIPPET_MISSING_MODULE;
    }

    public SnippetOtherView() {
        Span status = new Span("waiting");
        status.setId("other-status");
        status.addAttachListener(event -> status.getElement()
                .executeJs(StatusJs.class).apply(JsSnippets
                        .of(OtherRouteSnippetJs.class).marker("other"),
                        "ignored"));
        Anchor back = new Anchor("snippet-missing-module",
                "Back to the view that uses the snippets by reflection");
        back.getElement().setAttribute("router-link", true);
        back.setId("back");
        add(new Div(status), back);
    }
}
