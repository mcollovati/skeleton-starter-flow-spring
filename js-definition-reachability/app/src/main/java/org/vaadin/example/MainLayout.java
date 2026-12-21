package org.vaadin.example;

import org.vaadin.example.imports.ImportView;
import org.vaadin.example.imports.MissingImportView;
import org.vaadin.example.shorthand.MissingShorthandView;
import org.vaadin.example.shorthand.ShorthandView;
import org.vaadin.example.snippetimports.SnippetImportView;
import org.vaadin.example.snippetimports.SnippetMissingModuleView;
import org.vaadin.example.stringfallback.StringFallbackView;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.RouteConfiguration;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;

/**
 * A menu on the left with every use case, used by all routes through
 * {@link Layout}, and a button that opens the {@link HelpDialog} of the view
 * shown. Only Flow HTML components, so the menu works with any Flow build that
 * the tests run on.
 */
@Layout
public class MainLayout extends Div implements RouterLayout {

    private final Div content = new Div();

    private final HelpDialog help = new HelpDialog();

    private Component currentView;

    public MainLayout() {
        Nav menu = new Nav();
        menu.addClassName("menu");
        NativeButton helpButton = new NativeButton("? Help for this page",
                event -> openHelp());
        helpButton.setId("help-open");
        menu.add(helpButton);
        menu.add(group("Add-on CSP fallbacks (#26153)"));
        menu.add(link("Cases 1-15", CasesView.class));
        menu.add(link("AutoFocus without catching", PlainView.class));
        menu.add(group("Optimized bundle (#27077, #27078)"));
        menu.add(link("Definition used only by reflection",
                MissingDefinitionView.class));
        menu.add(link("Direct call to a string fallback",
                DirectFallbackView.class));
        menu.add(group("Methods without @JsExpression (#27441)"));
        menu.add(link("Shorthand calls and refusals", ShorthandView.class));
        menu.add(link("Shorthand definition used only by reflection",
                MissingShorthandView.class));
        menu.add(group("Imports from modules (#27423)"));
        menu.add(link("Imports, calls and refusals", ImportView.class));
        menu.add(link("Importing definition used only by reflection",
                MissingImportView.class));
        menu.add(group("Imports in snippets (#27853)"));
        menu.add(link("Snippet imports, calls and refusals",
                SnippetImportView.class));
        menu.add(link("Snippets whose module another route loads",
                SnippetMissingModuleView.class));
        menu.add(group("Definitions the bundle lacks (#27884)"));
        menu.add(link("Calls, snippets and refusals",
                StringFallbackView.class));
        // Only with the module-invokers profile. Looked up by path, so this
        // class compiles without the profile
        RouteConfiguration routes = RouteConfiguration.forApplicationScope();
        routes.getRoute("module-calls").ifPresent(calls -> {
            menu.add(group("Module definitions (#27425)"));
            menu.add(link("Module calls, order, fallback, rules", calls));
            routes.getRoute("module-other").ifPresent(
                    other -> menu.add(link("Other view (F1, M10)", other)));
            routes.getRoute("module-start").ifPresent(
                    start -> menu.add(link("Start view (M2)", start)));
        });

        content.addClassName("content");
        addClassName("main-layout");
        add(menu, content, help);
    }

    /**
     * Opens the help for the view shown now: how the application runs, and
     * for a {@link PageHelp} view its cases and setups.
     */
    public void openHelp() {
        help.open(currentView);
    }

    private static Paragraph group(String title) {
        Paragraph paragraph = new Paragraph(title);
        paragraph.addClassName("menu-group");
        return paragraph;
    }

    private static RouterLink link(String text,
            Class<? extends Component> view) {
        return new RouterLink(text, view);
    }

    @Override
    public void showRouterLayoutContent(HasElement view) {
        content.getElement().removeAllChildren();
        help.close();
        currentView = view instanceof Component component ? component : null;
        if (view != null) {
            content.getElement().appendChild(view.getElement());
        }
    }
}
