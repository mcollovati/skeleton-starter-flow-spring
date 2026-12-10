package org.vaadin.example.gridvisibility;

import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.contextmenu.GridContextMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.CompiledLitTemplate;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * LitRenderer and ContextMenu, the other two components that
 * vaadin/flow-components#10891 keeps on element calls because their calls can
 * carry component data:
 * <ul>
 * <li>LitRenderer sets its template with an element call on the container
 * ({@code LitRendererJs.setCompiledLitRenderer}). The captures of a declared
 * template ({@code $0}) travel in that call, the item properties through the
 * data channel of the container.</li>
 * <li>ContextMenu installs its target connector with an element call on the
 * target ({@code ContextMenuJs.initTargetConnector}), and the menu items
 * reach the browser when the menu is opened.</li>
 * </ul>
 * The strings SECRET-LR* and SECRET-CM* are markers: the test looks for them
 * in the server responses.
 */
@AnonymousAllowed @Route("renderer-menu-visibility")
public class RendererMenuVisibilityView extends VerticalLayout {

    public record Row(String name, String secret) {
    }

    /** Declared templates; the capture $0 is sent with the renderer. */
    @JsDefinition
    public interface VisibilityTemplates extends JsSnippets {

        @JsExpression("return html`<span class=\"lr-cell\">${$0}: ${item.secret}</span>`;")
        CompiledLitTemplate labelled(String label);

        @JsExpression("return html`<button class=\"lr-pick\" @click=${functions.pick}>${item.name}</button>`;")
        CompiledLitTemplate pickButton();
    }

    private static final VisibilityTemplates TEMPLATES = JsSnippets
            .of(VisibilityTemplates.class);

    public RendererMenuVisibilityView() {
        add(new H2("LitRenderer and ContextMenu, visible and hidden"));
        add(new Paragraph("Runs with vaadin.contentSecurityPolicy=strict. "
                + "No SECRET marker may be sent while its component is "
                + "hidden or its menu is closed."));
        rendererHiddenFromStart();
        rendererAddedWhileHidden();
        rendererFunctionAfterShown();
        virtualListRenderer();
        comboBoxRenderer();
        menuTargetHiddenFromStart();
        menuOpenOnChangedWhileHidden();
        menuTargetRemovedWhileHidden();
        menuItemAddedWhileHidden();
        gridContextMenuHiddenFromStart();
        add(new Paragraph("End of cases"));
    }

    // LR1: Grid hidden from the start, column with a declared template, a
    // capture and an item property
    private void rendererHiddenFromStart() {
        Grid<Row> grid = grid("lr1-grid", new Row("lr1-row", "SECRET-LR1-item"));
        grid.addColumn(LitRenderer.<Row> of(TEMPLATES.labelled("SECRET-LR1-cap"))
                .withProperty("secret", Row::secret)).setHeader("Template");
        grid.setVisible(false);
        section("LR1. Grid with a LitRenderer, hidden from the start", grid,
                button("lr1-show", "Show", () -> grid.setVisible(true)));
    }

    // LR2: hide, add a LitRenderer column with new items, show
    private void rendererAddedWhileHidden() {
        Grid<Row> grid = grid("lr2-grid", new Row("lr2-row", "lr2 public"));
        section("LR2. Hide, add a LitRenderer column and items, show", grid,
                button("lr2-hide-add", "Hide and add a column", () -> {
                    grid.setVisible(false);
                    grid.addColumn(LitRenderer
                            .<Row> of(TEMPLATES.labelled("SECRET-LR2-cap"))
                            .withProperty("secret", Row::secret))
                            .setHeader("Template");
                    grid.setItems(new Row("lr2-row", "SECRET-LR2-item"));
                }), button("lr2-show", "Show", () -> grid.setVisible(true)));
    }

    // LR3: a template function calls the server after hide and show
    private void rendererFunctionAfterShown() {
        Span picked = new Span("-");
        picked.setId("lr3-picked");
        Grid<Row> grid = grid("lr3-grid", new Row("lr3-row-1", "x"),
                new Row("lr3-row-2", "y"));
        grid.addColumn(LitRenderer.<Row> of(TEMPLATES.pickButton())
                .withProperty("name", Row::name)
                .withFunction("pick", row -> picked
                        .setText("picked=" + row.name())))
                .setHeader("Pick");
        section("LR3. Template function after hide and show", grid, picked,
                button("lr3-hide", "Hide", () -> grid.setVisible(false)),
                button("lr3-show", "Show", () -> grid.setVisible(true)));
    }

    // LR4: VirtualList with a LitRenderer, hidden from the start
    private void virtualListRenderer() {
        VirtualList<Row> list = new VirtualList<>();
        list.setId("lr4-list");
        list.setRenderer(LitRenderer.<Row> of(TEMPLATES.labelled("SECRET-LR4-cap"))
                .withProperty("secret", Row::secret));
        list.setItems(new Row("lr4-row", "SECRET-LR4-item"));
        list.setHeight("80px");
        list.setWidth("300px");
        list.setVisible(false);
        section("LR4. VirtualList with a LitRenderer, hidden from the start",
                list, button("lr4-show", "Show", () -> list.setVisible(true)));
    }

    // LR5: ComboBox with a LitRenderer, hidden from the start
    private void comboBoxRenderer() {
        ComboBox<Row> combo = new ComboBox<>("LR5");
        combo.setId("lr5-combo");
        combo.setItems(new Row("lr5-row", "SECRET-LR5-item"));
        combo.setItemLabelGenerator(Row::name);
        combo.setRenderer(LitRenderer.<Row> of(TEMPLATES.labelled("SECRET-LR5-cap"))
                .withProperty("secret", Row::secret));
        combo.setVisible(false);
        section("LR5. ComboBox with a LitRenderer, hidden from the start",
                combo, button("lr5-show", "Show", () -> combo.setVisible(true)));
    }

    // CM1: the target is hidden from the start
    private void menuTargetHiddenFromStart() {
        Div target = target("cm1-target");
        target.setVisible(false);
        Span clicked = result("cm1-clicked");
        ContextMenu menu = new ContextMenu(target);
        menu.addItem("SECRET-CM1 item",
                e -> clicked.setText("clicked=cm1"));
        section("CM1. ContextMenu, target hidden from the start", target,
                clicked,
                button("cm1-show", "Show", () -> target.setVisible(true)));
    }

    // CM2: hide the target, open on left click instead, show
    private void menuOpenOnChangedWhileHidden() {
        Div target = target("cm2-target");
        Span clicked = result("cm2-clicked");
        ContextMenu menu = new ContextMenu(target);
        menu.addItem("cm2 item", e -> clicked.setText("clicked=cm2"));
        section("CM2. Hide the target, open on click, show", target, clicked,
                button("cm2-hide-change", "Hide and open on click", () -> {
                    target.setVisible(false);
                    menu.setOpenOnClick(true);
                }), button("cm2-show", "Show", () -> target.setVisible(true)));
    }

    // CM3: hide the target, remove it, add it back hidden, show
    private void menuTargetRemovedWhileHidden() {
        Div target = target("cm3-target");
        Div holder = new Div(target);
        holder.setId("cm3-holder");
        Span clicked = result("cm3-clicked");
        ContextMenu menu = new ContextMenu(target);
        menu.addItem("cm3 item", e -> clicked.setText("clicked=cm3"));
        section("CM3. Remove the hidden target, add it back, show", holder,
                clicked, button("cm3-hide-remove", "Hide and remove", () -> {
                    target.setVisible(false);
                    holder.remove(target);
                }), button("cm3-add", "Add back", () -> holder.add(target)),
                button("cm3-show", "Show", () -> target.setVisible(true)));
    }

    // CM4: add an item and check it while the target is hidden
    private void menuItemAddedWhileHidden() {
        Div target = target("cm4-target");
        Span clicked = result("cm4-clicked");
        ContextMenu menu = new ContextMenu(target);
        menu.addItem("cm4 first", e -> clicked.setText("clicked=first"));
        section("CM4. Add and check an item while the target is hidden",
                target, clicked,
                button("cm4-hide-add", "Hide, add a checked item", () -> {
                    target.setVisible(false);
                    MenuItem item = menu.addItem("SECRET-CM4 added",
                            e -> clicked.setText("clicked=added "
                                    + e.getSource().isChecked()));
                    item.setCheckable(true);
                    item.setChecked(true);
                }), button("cm4-show", "Show", () -> target.setVisible(true)));
    }

    // CM5: GridContextMenu on a Grid hidden from the start
    private void gridContextMenuHiddenFromStart() {
        Grid<Row> grid = grid("cm5-grid", new Row("cm5-row-1", "a"),
                new Row("cm5-row-2", "b"));
        Span clicked = result("cm5-clicked");
        GridContextMenu<Row> menu = grid.addContextMenu();
        menu.addItem("SECRET-CM5 item", e -> clicked.setText("clicked="
                + e.getItem().map(Row::name).orElse("none")));
        grid.setVisible(false);
        section("CM5. GridContextMenu, Grid hidden from the start", grid,
                clicked, button("cm5-show", "Show", () -> grid.setVisible(true)));
    }

    private static Grid<Row> grid(String id, Row... rows) {
        Grid<Row> grid = new Grid<>();
        grid.setId(id);
        grid.addColumn(Row::name).setHeader("Name");
        grid.setItems(List.of(rows));
        grid.setHeight("130px");
        grid.setWidth("450px");
        return grid;
    }

    private static Div target(String id) {
        Div target = new Div(id + " (right click)");
        target.setId(id);
        target.getStyle().set("padding", "0.5em").set("background",
                "lightgray");
        return target;
    }

    private static Span result(String id) {
        Span span = new Span("-");
        span.setId(id);
        return span;
    }

    private static NativeButton button(String id, String text,
            Runnable action) {
        NativeButton button = new NativeButton(text, e -> action.run());
        button.setId(id);
        return button;
    }

    private void section(String title, Component... content) {
        add(new H4(title), new HorizontalLayout(content));
    }
}
