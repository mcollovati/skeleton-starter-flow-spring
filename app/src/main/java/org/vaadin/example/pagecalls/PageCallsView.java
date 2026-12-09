package org.vaadin.example.pagecalls;

import java.util.List;

import com.acme.widgets.Gauge;
import org.vaadin.example.MainLayout;
import org.vaadin.example.Sparkline;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.gridpro.GridPro;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Video;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Checks of vaadin/flow#27769: a call through the page with an element or a
 * component argument waits while that element is hidden or not attached.
 * <p>
 * The values with 4 digits (4242, 5353, ...) and the strings SECRET-* are
 * markers: the check script looks for them in the server responses, to see
 * when the data of a hidden component reaches the browser.
 */
@Route(value = "page-calls", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Page calls")
public class PageCallsView extends VerticalLayout {

    public PageCallsView() {
        add(new H2("Page calls for hidden elements (vaadin/flow#27769)"));
        hiddenFromStart();
        hideThenUpdate();
        updateThenHide();
        hiddenGauge();
        orderWithElementCall();
        move();
        updateAndRemove();
        hideUpdateThenRemove();
        safeConnector();
        notAttached();
        optionalElement();
        componentParameter();
        hiddenComponents();
        stringFallback();
        elementOptional();
        twoOwners();
        misplacedOptional();
        disabledOwner();
        disabledMedia();
        gridPro();
        add(new Paragraph("End of checks"));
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

    // A: hidden before it is attached, the connector init carries 4242
    private void hiddenFromStart() {
        Sparkline spark = new Sparkline();
        spark.setId("a-spark");
        spark.setValues(List.of(1, 4242, 3));
        spark.setVisible(false);
        section("A. Sparkline hidden from the start", spark,
                button("a-show", "Show", () -> spark.setVisible(true)));
    }

    // B: hide, then update with 5353 in the same request
    private void hideThenUpdate() {
        Sparkline spark = new Sparkline();
        spark.setId("b-spark");
        spark.setValues(List.of(1, 2, 3));
        section("B. Hide, then update", spark,
                button("b-hide-update", "Hide and update", () -> {
                    spark.setVisible(false);
                    spark.setValues(List.of(1, 2, 5353, 4));
                }), button("b-show", "Show", () -> spark.setVisible(true)));
    }

    // C: update with 5454, then hide in the same request
    private void updateThenHide() {
        Sparkline spark = new Sparkline();
        spark.setId("c-spark");
        spark.setValues(List.of(1, 2, 3));
        section("C. Update, then hide in the same request", spark,
                button("c-update-hide", "Update and hide", () -> {
                    spark.setValues(List.of(1, 2, 5454, 4, 5));
                    spark.setVisible(false);
                }), button("c-show", "Show", () -> spark.setVisible(true)));
    }

    // D: in-house add-on, init and setValue (7171) held, run in order
    private void hiddenGauge() {
        Gauge gauge = new Gauge();
        gauge.setId("d-gauge");
        gauge.setWidth("200px");
        gauge.setValue(7171);
        gauge.setVisible(false);
        section("D. Gauge hidden from the start", gauge,
                button("d-show", "Show", () -> gauge.setVisible(true)));
    }

    // E: page call of the connector, then an element call that reads what
    // the connector wrote, both while hidden
    private void orderWithElementCall() {
        Sparkline spark = new Sparkline();
        spark.setId("e-spark");
        spark.setValues(List.of(1, 2));
        section("E. Page call, then element call, while hidden", spark,
                button("e-hide-calls", "Hide, update (6 points), read", () -> {
                    spark.setVisible(false);
                    spark.setValues(List.of(1, 2, 3, 4, 5, 6));
                    spark.getElement().executeJs(ReadPointsJs.class)
                            .readPoints();
                }), button("e-show", "Show", () -> spark.setVisible(true)));
    }

    // F: update with 6464, then move to another layout in the same request
    private void move() {
        Sparkline spark = new Sparkline();
        spark.setId("f-spark");
        spark.setValues(List.of(1, 2, 3));
        Div left = new Div(spark);
        left.setId("f-left");
        Div right = new Div();
        right.setId("f-right");
        section("F. Update, then move", left, right,
                button("f-move", "Update and move", () -> {
                    spark.setValues(List.of(1, 6464, 3, 4));
                    right.add(spark);
                }));
    }

    // G: update with 7575, then remove in the same request; add back later
    private void updateAndRemove() {
        Sparkline spark = new Sparkline();
        spark.setId("g-spark");
        spark.setValues(List.of(1, 2, 3));
        Div holder = new Div(spark);
        holder.setId("g-holder");
        section("G. Update, then remove", holder,
                button("g-update-remove", "Update and remove", () -> {
                    spark.setValues(List.of(1, 7575, 3, 4, 5));
                    holder.remove(spark);
                }), button("g-add", "Add back", () -> holder.add(spark)));
    }

    // G2: hide and update with 8686, a response is written, then remove in a
    // later request; add back. The held update is dropped on detach.
    private void hideUpdateThenRemove() {
        Sparkline spark = new Sparkline();
        spark.setId("g2-spark");
        spark.setValues(List.of(1, 2, 3));
        Div holder = new Div(spark);
        holder.setId("g2-holder");
        section("G2. Hide and update, remove later", holder,
                button("g2-hide-update", "Hide and update", () -> {
                    spark.setVisible(false);
                    spark.setValues(List.of(1, 8686, 3));
                }), button("g2-remove", "Remove", () -> holder.remove(spark)),
                button("g2-add", "Add back and show", () -> {
                    holder.add(spark);
                    spark.setVisible(true);
                }));
    }

    // S: same steps as G, with the connector pattern the Page Javadoc
    // recommends (owner-less setup call, data in a held call)
    private void safeConnector() {
        SafeSparkline spark = new SafeSparkline();
        spark.setId("s-spark");
        spark.setValues(List.of(1, 2, 3));
        Div holder = new Div(spark);
        holder.setId("s-holder");
        section("S. Update, then remove, owner-less setup", holder,
                button("s-update-remove", "Update and remove", () -> {
                    spark.setValues(List.of(1, 9797, 3, 4, 5));
                    holder.remove(spark);
                }), button("s-add", "Add back", () -> holder.add(spark)));
    }

    // H: a page call made before the element is attached
    private void notAttached() {
        Div holder = new Div();
        holder.setId("h-holder");
        Div later = new Div("attached later");
        later.setId("h-later");
        Div sameRequest = new Div("attached in the same request");
        sameRequest.setId("h-same");
        section("H. Call before attach", holder,
                button("h-call", "Call (not attached)",
                        () -> getUI().ifPresent(ui -> ui.getPage()
                                .executeJs(MarkJs.class)
                                .mark(later.getElement(), "SECRET-H1"))),
                button("h-attach", "Attach", () -> holder.add(later)),
                button("h-same-request", "Call and attach",
                        () -> getUI().ifPresent(ui -> {
                            ui.getPage().executeJs(MarkJs.class)
                                    .mark(sameRequest.getElement(),
                                            "SECRET-H2");
                            holder.add(sameRequest);
                        })),
                button("h-never", "Call, never attached",
                        () -> getUI().ifPresent(ui -> ui.getPage()
                                .executeJs(MarkJs.class)
                                .mark(new Div().getElement(), "SECRET-H3"))));
    }

    // I: @OptionalElement on a parameter and on a method. The client keeps
    // the id of a hidden element back, so each one is in a box with an id
    private void optionalElement() {
        Div owner = new Div("owner");
        owner.setId("i-owner");
        Div other = new Div("other (hidden from the start)");
        other.setVisible(false);
        Div hiddenTarget = new Div("target (hidden from the start)");
        hiddenTarget.setVisible(false);
        Div laterHidden = new Div("target (hidden after it was shown)");
        section("I. @OptionalElement", owner, box("i-other-box", other),
                box("i-hidden-box", hiddenTarget),
                box("i-later-box", laterHidden),
                button("i-hide-later", "Hide the third",
                        () -> laterHidden.setVisible(false)),
                button("i-param", "Param: never shown",
                        () -> page().markBoth(owner.getElement(),
                                other.getElement(), "SECRET-I1")),
                button("i-param-bound", "Param: hidden after shown",
                        () -> page().markBoth(owner.getElement(),
                                laterHidden.getElement(), "SECRET-I5")),
                button("i-param-hidden-owner",
                        "Hidden owner, visible optional",
                        () -> page().markBoth(other.getElement(),
                                owner.getElement(), "SECRET-I2")),
                button("i-method", "Method: never shown",
                        () -> page().markAnyway(hiddenTarget.getElement(),
                                "SECRET-I3")),
                button("i-method-bound", "Method: hidden after shown",
                        () -> page().markAnyway(laterHidden.getElement(),
                                "SECRET-I6")),
                button("i-method-detached", "Method: never attached",
                        () -> page().markAnyway(new Div().getElement(),
                                "SECRET-I4")),
                button("i-show", "Show other",
                        () -> other.setVisible(true)),
                button("i-show-target", "Show target",
                        () -> hiddenTarget.setVisible(true)));
    }

    private static Div box(String id, Component content) {
        Div box = new Div(content);
        box.setId(id);
        return box;
    }

    // J: a Component parameter owns the call too
    private void componentParameter() {
        Span target = new Span("component");
        target.setVisible(false);
        section("J. Component parameter", box("j-box", target),
                button("j-call", "Call (hidden)",
                        () -> page().markComponent(target, "SECRET-J1")),
                button("j-show", "Show", () -> target.setVisible(true)));
    }

    // O: Vaadin components whose connector is set up through the page, in
    // a container that is hidden from the start, then shown
    private void hiddenComponents() {
        Grid<String> grid = new Grid<>();
        grid.addColumn(s -> s).setHeader("Name");
        grid.setItems("o-grid-row-1", "o-grid-row-2");
        grid.setHeight("120px");
        TreeGrid<String> tree = new TreeGrid<>();
        tree.addHierarchyColumn(s -> s).setHeader("Tree");
        tree.setItems(List.of("o-tree-root"), s -> s.equals("o-tree-root")
                ? List.of("o-tree-child") : List.of());
        tree.expand("o-tree-root");
        tree.setHeight("120px");
        VirtualList<String> list = new VirtualList<>();
        list.setRenderer(new ComponentRenderer<Span, String>(s -> new Span(s)));
        list.setItems("o-list-1", "o-list-2");
        list.setHeight("60px");
        ComboBox<String> combo = new ComboBox<>("Combo",
                List.of("o-combo-1", "o-combo-2"));
        DatePicker date = new DatePicker("Date");
        TimePicker time = new TimePicker("Time");
        Tabs tabs = new Tabs(new Tab("o-tab-1"), new Tab("o-tab-2"));
        Div container = new Div(grid, tree, list, combo, date, time, tabs);
        container.setWidth("600px");
        container.setVisible(false);
        section("O. Vaadin components in a hidden container",
                box("o-box", container),
                button("o-show", "Show", () -> container.setVisible(true)));
    }

    // Q: an add-on's string page call with an element, matched by a
    // @JsStringFallback declaration (Page.executeJs(String, Object...))
    @SuppressWarnings("deprecation")
    private void stringFallback() {
        Span target = new Span("fallback target");
        target.setVisible(false);
        section("Q. String page call matched by @JsStringFallback",
                box("q-box", target),
                button("q-call", "Call (hidden)",
                        () -> getUI().get().getPage().executeJs(
                                "$0.dataset.marked = $1", target.getElement(),
                                "SECRET-Q1")),
                button("q-show", "Show", () -> target.setVisible(true)));
    }

    // R: element calls. vaadin/flow#27810 refuses an interface with an
    // @OptionalElement method; an @OptionalElement parameter is accepted and
    // has no effect, the element the call runs on still owns the call
    private void elementOptional() {
        Span never = new Span("hidden from the start");
        never.setVisible(false);
        Span later = new Span("hidden after shown");
        Span other = new Span("visible parameter");
        other.setId("r-other");
        Span methodResult = result("r-method");
        section("R. Element call, @OptionalElement", box("r-never-box", never),
                box("r-later-box", later), other, methodResult,
                button("r-method-try", "Try the method", () -> {
                    try {
                        later.getElement().executeJs(ElementOptionalJs.class)
                                .markAnyway("R-METHOD");
                        methodResult.setText("element: accepted");
                    } catch (IllegalArgumentException e) {
                        methodResult.setText(
                                "element: refused: " + e.getMessage());
                    }
                }),
                button("r-hide-later", "Hide the second",
                        () -> later.setVisible(false)),
                button("r-call", "Call both", () -> {
                    never.getElement().executeJs(ElementOptionalParamJs.class)
                            .markWith(other.getElement(), "SECRET-R1");
                    later.getElement().executeJs(ElementOptionalParamJs.class)
                            .markWith(other.getElement(), "SECRET-R2");
                }),
                button("r-show", "Show both", () -> {
                    never.setVisible(true);
                    later.setVisible(true);
                }));
    }

    // K: two element parameters without @OptionalElement
    private void twoOwners() {
        Div first = new Div("first");
        first.setId("k-first");
        Div second = new Div("second");
        second.setId("k-second");
        Span pageResult = result("k-page");
        Span elementResult = result("k-element");
        section("K. Two owners", first, second, pageResult, elementResult,
                button("k-try", "Try", () -> {
                    try {
                        getUI().get().getPage().executeJs(TwoOwnersJs.class)
                                .link(first.getElement(), second.getElement());
                        pageResult.setText("page: accepted");
                    } catch (IllegalArgumentException e) {
                        pageResult.setText("page: refused: " + e.getMessage());
                    }
                    try {
                        first.getElement().executeJs(TwoOwnersJs.class)
                                .link(first.getElement(), second.getElement());
                        elementResult.setText("element: accepted");
                    } catch (IllegalArgumentException e) {
                        elementResult
                                .setText("element: refused: " + e.getMessage());
                    }
                }));
    }

    // L: @OptionalElement on a String parameter
    private void misplacedOptional() {
        Span pageResult = result("l-page");
        Span elementResult = result("l-element");
        section("L. Misplaced @OptionalElement", pageResult, elementResult,
                button("l-try", "Try", () -> {
                    try {
                        getUI().get().getPage()
                                .executeJs(MisplacedOptionalJs.class);
                        pageResult.setText("page: accepted");
                    } catch (IllegalArgumentException e) {
                        pageResult.setText("page: refused: " + e.getMessage());
                    }
                    try {
                        getElement().executeJs(MisplacedOptionalJs.class);
                        elementResult.setText("element: accepted");
                    } catch (IllegalArgumentException e) {
                        elementResult
                                .setText("element: refused: " + e.getMessage());
                    }
                }));
    }

    // M: the answer of a page call for a disabled element
    private void disabledOwner() {
        Div target = new Div("disabled target");
        target.setId("m-target");
        target.getElement().setEnabled(false);
        Span pageResult = result("m-page");
        Span elementResult = result("m-element");
        Span optionalResult = result("m-optional");
        section("M. Disabled owner", target, pageResult, elementResult,
                optionalResult, button("m-ping", "Ping", () -> {
                    pageResult.setText("page: waiting");
                    elementResult.setText("element: waiting");
                    page().ping(target.getElement())
                            .then(v -> pageResult.setText("page: " + v));
                    target.getElement().executeJs(ReadPointsJs.class).ping()
                            .then(v -> elementResult
                                    .setText("element: " + v));
                    // A visible, enabled owner for comparison
                    page().ping(getElement()).then(
                            v -> optionalResult.setText("enabled: " + v));
                }));
    }

    // N: Media.play() of a disabled player: visible, hidden from the start,
    // and hidden after it was shown. The source does not exist, so the
    // browser refuses and the error is reported
    private void disabledMedia() {
        Video visible = player();
        Video hidden = player();
        hidden.setVisible(false);
        Video later = player();
        Span visibleResult = result("n-visible-result");
        Span hiddenResult = result("n-hidden-result");
        Span laterResult = result("n-later-result");
        section("N. Media.play() of a disabled player", visible, hidden, later,
                visibleResult, hiddenResult, laterResult,
                button("n-hide-later", "Hide the third",
                        () -> later.setVisible(false)),
                button("n-play", "Play", () -> {
                    visibleResult.setText("visible: waiting");
                    hiddenResult.setText("hidden: waiting");
                    laterResult.setText("hidden after shown: waiting");
                    visible.play(e -> visibleResult
                            .setText("visible: " + e.code()));
                    hidden.play(
                            e -> hiddenResult.setText("hidden: " + e.code()));
                    later.play(e -> laterResult
                            .setText("hidden after shown: " + e.code()));
                }), button("n-show", "Show the hidden one",
                        () -> hidden.setVisible(true)));
    }

    private static Video player() {
        // A src attribute, not a Source child: when a Source child fails,
        // the browser waits for another one and play() never settles
        Video video = new Video();
        video.getElement().setAttribute("src", "/no-such-video.mp4");
        video.setEnabled(false);
        video.setWidth("80px");
        return video;
    }

    // P: Grid Pro calls Page.executeJs(GridProJs.class), which has methods
    // with two Element parameters (vaadin/flow-components#10960). Last on
    // the page: a failure while the response is written stops the UI
    private void gridPro() {
        Div holder = new Div();
        holder.setId("p-holder");
        holder.setWidth("400px");
        Span created = result("p-created");
        Span edited = result("p-edited");
        section("P. Grid Pro (last: it can stop the UI)", holder, created,
                edited, button("p-create-text", "Text editor only", () -> {
                    GridPro<Product> grid = gridPro(holder, "p-grid-text");
                    grid.addEditColumn(Product::name)
                            .text((item, value) -> edited
                                    .setText("edited: " + value))
                            .setHeader("Name");
                    grid.addCellEditStartedListener(
                            e -> created.setText("edit started"));
                    created.setText("created");
                }), button("p-create-custom", "Custom editor", () -> {
                    GridPro<Product> grid = gridPro(holder, "p-grid-custom");
                    grid.addEditColumn(Product::name)
                            .custom(new TextField(), (item, value) -> edited
                                    .setText("custom: " + value))
                            .setHeader("Custom");
                    created.setText("created custom");
                }));
    }

    private static GridPro<Product> gridPro(Div holder, String id) {
        holder.removeAll();
        GridPro<Product> grid = new GridPro<>();
        grid.setId(id);
        grid.setItems(new Product("p-row-1", 1), new Product("p-row-2", 2));
        grid.setHeight("150px");
        holder.add(grid);
        return grid;
    }

    public record Product(String name, int stock) {
    }

    private MarkJs page() {
        return getUI().get().getPage().executeJs(MarkJs.class);
    }
}
