package org.vaadin.example.nobundle;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;

/**
 * Help for the current view: how the application runs now, and for a
 * {@link PageHelp} view its groups of cases and the setups that cover them.
 * <p>
 * A plain HTML {@code dialog}, opened and closed by its {@code open}
 * attribute from the server. That needs no JavaScript, so it works with any
 * CSP mode and any Flow build, like the rest of {@link MainLayout}. It opens
 * below the top of the page, as the "running in development mode" notice of
 * the development tools covers the top right corner, where Close is.
 */
@Tag("dialog")
public class HelpDialog extends Component implements HasComponents, HasStyle {

    public HelpDialog() {
        setId("help");
        getStyle().set("position", "fixed").set("top", "8em")
                .set("max-height", "calc(100vh - 10em)")
                .set("width", "min(60em, 90vw)")
                .set("overflow", "auto").set("z-index", "10")
                .set("border", "1px solid gray").set("border-radius", "6px")
                .set("box-shadow", "0 4px 24px rgba(0,0,0,0.3)")
                .set("padding", "1em 1.5em");
    }

    /** Shows the help for the given view. */
    public void open(Component view) {
        removeAll();
        NativeButton close = new NativeButton("Close", event -> close());
        close.setId("help-close");
        close.getStyle().set("float", "right");
        add(close);

        Setup setup = Setup.current();
        add(new H3("How the application runs now"));
        add(new Paragraph(setup.describe()));

        if (view instanceof PageHelp page) {
            PageHelp.Help help = page.help();
            add(new H3("The cases of this page"));
            help.groups().forEach(group -> {
                Span cases = new Span(group.cases() + ": ");
                cases.getStyle().set("font-weight", "bold");
                Paragraph paragraph = new Paragraph(cases,
                        new Span(group.text()));
                paragraph.getStyle().set("margin", "0.4em 0");
                add(paragraph);
            });

            add(new H3("Setups for this page"));
            add(new Paragraph("Run all of them to check a Flow version, from"
                    + " the js-definition-no-bundle folder. Replace VERSION"
                    + " with the version under test, for example 25.5-SNAPSHOT,"
                    + " or leave the option out for the version in pom.xml."
                    + " Stop the application before starting the next one. "
                    + help.note()));
            PageHelp.SetupOption current = help.current(setup);
            for (PageHelp.SetupOption option : help.setups()) {
                boolean here = option == current;
                Span name = new Span(option.name()
                        + (here ? "  \u2190 running now" : ""));
                name.getStyle().set("font-weight", "bold");
                Pre commands = new Pre(option.commands());
                commands.getStyle().set("margin", "0.2em 0 0 1em")
                        .set("background", "#f4f4f4").set("padding", "0.3em")
                        .set("white-space", "pre-wrap");
                Div entry = new Div(name, new Div(option.covers()), commands);
                entry.getStyle().set("margin", "0.6em 0")
                        .set("padding-left", "0.5em");
                if (here) {
                    entry.getStyle().set("border-left", "4px solid green");
                }
                add(entry);
            }
        } else {
            add(new Paragraph("This page has no help of its own yet."));
        }
        getElement().setAttribute("open", true);
    }

    public void close() {
        getElement().removeAttribute("open");
        removeAll();
    }
}
