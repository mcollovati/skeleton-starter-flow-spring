package org.vaadin.example.nobundle;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.router.RouteConfiguration;
import com.vaadin.flow.router.RouterLayout;
import com.vaadin.flow.router.RouterLink;

/**
 * A menu on the left with every page of the build, and a button that opens
 * the {@link HelpDialog} of the page shown. Pages of a profile are listed only
 * when the profile is on: they are looked up by path, so this class compiles
 * with any profile (the seed profile leaves out NoBundleView). Only Flow HTML
 * components, so the menu works with any CSP mode.
 */
@Layout
public class MainLayout extends Div implements RouterLayout {

    private final Div content = new Div();
    private final HelpDialog help = new HelpDialog();
    private Component currentView;

    public MainLayout() {
        Nav menu = new Nav();
        menu.getStyle().set("float", "left").set("width", "14em")
                .set("padding-right", "1em");
        NativeButton helpButton = new NativeButton("? Help for this page",
                event -> help.open(currentView));
        helpButton.setId("help-open");
        menu.add(helpButton);
        group(menu, "Definitions without a bundle build",
                "", "P1-P8: the add-on's calls and snippets",
                "hot", "Hotswap (H1-H4)",
                "import-forms", "import() forms (profile import-forms)",
                "string-fallback",
                "@JsStringFallback (profile string-fallback)",
                "requires-bundle", "requiresBundle (profile requires-bundle)",
                "requires-bundle-control",
                "Without requiresBundle (profile requires-bundle-control)",
                "requires-bundle-hot",
                "requiresBundle by hotswap (profile requires-bundle-hot)");
        group(menu, "CSP mode (#28172, #28173)", "mode",
                "Mode, build setting and override");
        group(menu, "Routes that need a bundle",
                "needs-import", "@JsDefinitionImport",
                "needs-relative-import", "import() of a ./ path",
                "needs-package-import", "import() of a package",
                "needs-requires-bundle", "requiresBundle (#28107)");
        content.getStyle().set("margin-left", "15em");
        add(menu, content, help);
    }

    /**
     * Adds a group with a link for each route of the build, given as pairs
     * of path and text. Routes of profiles that are off are left out, and
     * the title too when none is left.
     */
    private static void group(Nav menu, String title, String... pairs) {
        RouteConfiguration routes = RouteConfiguration.forApplicationScope();
        Paragraph heading = new Paragraph(title);
        heading.getStyle().set("font-weight", "bold")
                .set("margin", "1em 0 0.3em");
        boolean any = false;
        for (int i = 0; i < pairs.length; i += 2) {
            String text = pairs[i + 1];
            var view = routes.getRoute(pairs[i]);
            if (view.isPresent()) {
                if (!any) {
                    menu.add(heading);
                    any = true;
                }
                RouterLink link = new RouterLink(text, view.get());
                link.getStyle().set("display", "block");
                menu.add(link);
            }
        }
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
