package org.vaadin.example.gridvisibility;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.gridpro.GridPro;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.ListDataProvider;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Grids that switch between visible and hidden, for vaadin/flow#27810 (JS
 * calls through the page wait while their element is hidden) and
 * vaadin/flow-components#10960 (the Grid connector setup is an optional
 * element call). The JS calls of a Grid now wait for its element, so their
 * order can change when the Grid is hidden. Each case changes the Grid while
 * it is hidden and checks what the browser shows after the Grid is shown.
 * <p>
 * Every Grid has an id (v1-grid, ...). {@link GridProbeJs} and
 * {@link PageGridProbeJs} write the order of the calls and whether the Grid
 * connector existed at that time into the {@code data-order} attribute of the
 * Grid, for example {@code e1:object,p1:object}.
 */
@AnonymousAllowed @Route("grid-visibility")
public class GridVisibilityView extends VerticalLayout {

    public GridVisibilityView() {
        add(new H2("Grids that switch between visible and hidden"));
        add(new Paragraph("Runs with vaadin.contentSecurityPolicy=strict. "
                + "No case may log a browser error or a CSP violation."));
        hiddenFromStart();
        hideChangeShowInSteps();
        hideChangeShowInOneRequest();
        changeThenHide();
        fastToggle();
        selectAndScrollWhileHidden();
        detailsWhileHidden();
        treeGridExpandWhileHidden();
        tabSheet();
        hiddenParentAndGrid();
        removeWhileHidden();
        columnsWhileHidden();
        refreshWhileHidden();
        callOrder();
        dialog();
        gridPro();
        add(new Paragraph("End of cases"));
    }

    // V1: hidden before it is attached; an element call is made at once and
    // must run after the connector exists
    private void hiddenFromStart() {
        Grid<String> grid = grid("v1-grid", rows("v1-row", 3));
        grid.setVisible(false);
        grid.getElement().executeJs(GridProbeJs.class).record("e1");
        section("V1. Hidden from the start, element call while hidden",
                grid, button("v1-show", "Show", () -> grid.setVisible(true)));
    }

    // V2: hide, change the items, show: three requests
    private void hideChangeShowInSteps() {
        Grid<String> grid = grid("v2-grid", rows("v2-row", 3));
        section("V2. Hide, change items, show (three requests)", grid,
                button("v2-hide", "Hide", () -> grid.setVisible(false)),
                button("v2-change", "Change items",
                        () -> grid.setItems(rows("v2-new", 4))),
                button("v2-show", "Show", () -> grid.setVisible(true)));
    }

    // V3: hide, change, show in the same request
    private void hideChangeShowInOneRequest() {
        Grid<String> grid = grid("v3-grid", rows("v3-row", 3));
        section("V3. Hide, change items, show (one request)", grid,
                button("v3-all", "Hide, change and show", () -> {
                    grid.setVisible(false);
                    grid.setItems(rows("v3-new", 2));
                    grid.setVisible(true);
                }));
    }

    // V4: change the items, then hide, in the same request
    private void changeThenHide() {
        Grid<String> grid = grid("v4-grid", rows("v4-row", 3));
        section("V4. Change items, then hide (one request)", grid,
                button("v4-change-hide", "Change and hide", () -> {
                    grid.setItems(rows("v4-new", 2));
                    grid.setVisible(false);
                }), button("v4-show", "Show", () -> grid.setVisible(true)));
    }

    // V5: every click switches the visibility and sets new items, so many
    // quick clicks put hide/show and data changes in many requests in a row
    private void fastToggle() {
        Grid<String> grid = grid("v5-grid", rows("v5-gen0-row", 2));
        int[] generation = { 0 };
        Span state = result("v5-state");
        section("V5. Toggle fast, new items each time", grid, state,
                button("v5-toggle", "Toggle", () -> {
                    generation[0]++;
                    grid.setVisible(!grid.isVisible());
                    grid.setItems(rows("v5-gen" + generation[0] + "-row", 2));
                    state.setText("gen=" + generation[0] + " visible="
                            + grid.isVisible());
                }));
    }

    // V6: select an item and scroll far down while hidden
    private void selectAndScrollWhileHidden() {
        Grid<String> grid = grid("v6-grid", rows("v6-row", 1000));
        Span selected = result("v6-selected");
        grid.asSingleSelect().addValueChangeListener(
                e -> selected.setText("selected=" + e.getValue()));
        section("V6. Select and scroll to row 500 while hidden", grid,
                selected,
                button("v6-hide-select-scroll", "Hide, select, scroll", () -> {
                    grid.setVisible(false);
                    grid.select("v6-row-500");
                    grid.scrollToIndex(499);
                }), button("v6-show", "Show", () -> grid.setVisible(true)));
    }

    // V7: open the details of a row while hidden
    private void detailsWhileHidden() {
        Grid<String> grid = grid("v7-grid", rows("v7-row", 3));
        grid.setItemDetailsRenderer(new com.vaadin.flow.data.renderer.ComponentRenderer<>(
                item -> new Span("details of " + item)));
        grid.setDetailsVisibleOnClick(false);
        section("V7. Open row details while hidden", grid,
                button("v7-hide-details", "Hide and open details", () -> {
                    grid.setVisible(false);
                    grid.setDetailsVisible("v7-row-2", true);
                }), button("v7-show", "Show", () -> grid.setVisible(true)));
    }

    // V8: expand a TreeGrid node while hidden
    private void treeGridExpandWhileHidden() {
        TreeGrid<String> tree = new TreeGrid<>();
        tree.setId("v8-grid");
        tree.addHierarchyColumn(s -> s).setHeader("Tree");
        tree.setItems(List.of("v8-root"), s -> s.equals("v8-root")
                ? List.of("v8-child-1", "v8-child-2") : List.of());
        tree.setHeight("150px");
        tree.setWidth("400px");
        section("V8. Expand a TreeGrid node while hidden", tree,
                button("v8-hide-expand", "Hide and expand", () -> {
                    tree.setVisible(false);
                    tree.expand("v8-root");
                }), button("v8-show", "Show", () -> tree.setVisible(true)));
    }

    // V9: a Grid on a TabSheet tab that is not selected; change it there
    private void tabSheet() {
        Grid<String> grid = grid("v9-grid", rows("v9-row", 3));
        TabSheet tabs = new TabSheet();
        tabs.setId("v9-tabs");
        tabs.add("v9-first", new Span("first tab"));
        tabs.add("v9-second", grid);
        tabs.setWidth("450px");
        section("V9. Grid on a tab that is not selected", tabs,
                button("v9-change", "Change items",
                        () -> grid.setItems(rows("v9-new", 2))),
                button("v9-select", "Select the Grid tab",
                        () -> tabs.setSelectedIndex(1)),
                button("v9-back", "Select the first tab",
                        () -> tabs.setSelectedIndex(0)));
    }

    // V10: the Grid and its parent are both hidden; the parent is shown
    // first, then the Grid
    private void hiddenParentAndGrid() {
        Grid<String> grid = grid("v10-grid", rows("v10-row", 3));
        Div parent = new Div(grid);
        parent.setId("v10-parent");
        section("V10. Hidden parent and hidden Grid", parent,
                button("v10-hide-both", "Hide both, change items", () -> {
                    parent.setVisible(false);
                    grid.setVisible(false);
                    grid.setItems(rows("v10-new", 2));
                }),
                button("v10-show-parent", "Show the parent",
                        () -> parent.setVisible(true)),
                button("v10-show-grid", "Show the Grid",
                        () -> grid.setVisible(true)));
    }

    // V11: remove the hidden Grid, change it, add it back hidden, show it
    private void removeWhileHidden() {
        Grid<String> grid = grid("v11-grid", rows("v11-row", 3));
        Div holder = new Div(grid);
        holder.setId("v11-holder");
        section("V11. Remove while hidden, change, add back, show", holder,
                button("v11-hide", "Hide", () -> grid.setVisible(false)),
                button("v11-remove-change", "Remove and change items", () -> {
                    holder.remove(grid);
                    grid.setItems(rows("v11-new", 2));
                }), button("v11-add", "Add back (still hidden)",
                        () -> holder.add(grid)),
                button("v11-show", "Show", () -> grid.setVisible(true)));
    }

    // V12: hide a column and add a new one while the Grid is hidden
    private void columnsWhileHidden() {
        Grid<String> grid = new Grid<>();
        grid.setId("v12-grid");
        grid.addColumn(s -> s).setHeader("v12-name").setKey("name");
        Grid.Column<String> extra = grid.addColumn(s -> s.length())
                .setHeader("v12-length").setKey("length");
        grid.setItems(rows("v12-row", 2));
        grid.setHeight("150px");
        grid.setWidth("400px");
        section("V12. Change the columns while hidden", grid,
                button("v12-hide-columns", "Hide, change columns", () -> {
                    grid.setVisible(false);
                    extra.setVisible(false);
                    grid.addColumn(s -> s.toUpperCase()).setHeader("v12-upper")
                            .setKey("upper");
                }), button("v12-show", "Show", () -> grid.setVisible(true)));
    }

    // V13: change an item in place and refresh it while hidden
    private void refreshWhileHidden() {
        List<String[]> items = new ArrayList<>();
        items.add(new String[] { "v13-a" });
        items.add(new String[] { "v13-b" });
        Grid<String[]> grid = new Grid<>();
        grid.setId("v13-grid");
        grid.addColumn(item -> item[0]).setHeader("Value");
        ListDataProvider<String[]> provider = new ListDataProvider<>(items);
        grid.setDataProvider(provider);
        grid.setHeight("150px");
        grid.setWidth("400px");
        section("V13. refreshItem and refreshAll while hidden", grid,
                button("v13-hide-refresh", "Hide, edit and refresh", () -> {
                    grid.setVisible(false);
                    items.get(0)[0] = "v13-a-edited";
                    provider.refreshItem(items.get(0));
                    items.add(new String[] { "v13-c-added" });
                    provider.refreshAll();
                }), button("v13-show", "Show", () -> grid.setVisible(true)));
    }

    // V14: element calls and page calls for the Grid, mixed with Grid
    // changes, while it is hidden. They must run in the order they were
    // made, and after the connector exists
    private void callOrder() {
        Grid<String> grid = grid("v14-grid", rows("v14-row", 200));
        section("V14. Order of element and page calls while hidden", grid,
                button("v14-hide-calls", "Hide, then calls", () -> {
                    grid.setVisible(false);
                    page().record(grid.getElement(), "p1");
                    grid.getElement().executeJs(GridProbeJs.class)
                            .record("e1");
                    grid.scrollToIndex(150);
                    page().record(grid.getElement(), "p2");
                    grid.setItems(rows("v14-new", 200));
                    grid.getElement().executeJs(GridProbeJs.class)
                            .record("e2");
                }), button("v14-show", "Show", () -> grid.setVisible(true)),
                button("v14-visible-calls", "Calls while visible", () -> {
                    grid.getElement().executeJs(GridProbeJs.class)
                            .record("e3");
                    page().record(grid.getElement(), "p3");
                }));
    }

    // V15: a Grid in a Dialog; the dialog is closed, the Grid changed, the
    // dialog opened again
    private void dialog() {
        Grid<String> grid = grid("v15-grid", rows("v15-row", 3));
        Dialog dialog = new Dialog(grid);
        dialog.setWidth("500px");
        section("V15. Grid in a Dialog", button("v15-open", "Open",
                dialog::open),
                button("v15-close-change", "Close and change items", () -> {
                    dialog.close();
                    grid.setItems(rows("v15-new", 2));
                }));
        add(dialog);
        // a button inside the dialog to close it
        NativeButton close = new NativeButton("Close and change items",
                e -> {
                    dialog.close();
                    grid.setItems(rows("v15-new", 2));
                });
        close.setId("v15-close-change-inside");
        dialog.add(close);
    }

    // V16: Grid Pro (vaadin/flow-components#10960): created hidden on a
    // click, then shown, edited, hidden and shown again. Created on a click
    // and not with the view: without #10960 Grid Pro stops the whole UI
    private void gridPro() {
        Div holder = new Div();
        holder.setId("v16-holder");
        Span edited = result("v16-edited");
        GridPro<?>[] current = new GridPro<?>[1];
        section("V16. Grid Pro created hidden, then edited", holder, edited,
                button("v16-create", "Create (hidden)", () -> {
                    GridPro<String[]> grid = new GridPro<>();
                    grid.setId("v16-grid");
                    grid.addEditColumn(item -> item[0])
                            .text((item, value) -> {
                                item[0] = value;
                                edited.setText("edited=" + value);
                            }).setHeader("Name");
                    grid.setItems(new String[] { "v16-row-1" },
                            new String[] { "v16-row-2" });
                    grid.setHeight("150px");
                    grid.setWidth("400px");
                    grid.setVisible(false);
                    holder.removeAll();
                    holder.add(grid);
                    current[0] = grid;
                    edited.setText("created");
                }),
                button("v16-show", "Show", () -> current[0].setVisible(true)),
                button("v16-hide", "Hide",
                        () -> current[0].setVisible(false)));
    }

    private PageGridProbeJs page() {
        return UI.getCurrent().getPage().executeJs(PageGridProbeJs.class);
    }

    private static Grid<String> grid(String id, List<String> items) {
        Grid<String> grid = new Grid<>();
        grid.setId(id);
        grid.addColumn(s -> s).setHeader("Name");
        grid.setItems(items);
        grid.setHeight("150px");
        grid.setWidth("400px");
        return grid;
    }

    private static List<String> rows(String prefix, int count) {
        return IntStream.rangeClosed(1, count).mapToObj(i -> prefix + "-" + i)
                .toList();
    }

    private static NativeButton button(String id, String text,
            Runnable action) {
        NativeButton button = new NativeButton(text, e -> action.run());
        button.setId(id);
        return button;
    }

    private static Span result(String id) {
        Span span = new Span("-");
        span.setId(id);
        return span;
    }

    private void section(String title, Component... content) {
        add(new H4(title), new HorizontalLayout(content));
    }
}
