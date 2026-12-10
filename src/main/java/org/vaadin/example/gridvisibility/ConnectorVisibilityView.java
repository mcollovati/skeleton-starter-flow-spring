package org.vaadin.example.gridvisibility;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * The other components that set up their connector with a page call that has
 * the component element as argument, like Grid (see
 * {@link GridVisibilityView}): ComboBox and MultiSelectComboBox
 * ({@code ComboBoxJs}), DatePicker, TimePicker, Tabs and VirtualList. These
 * are all the {@code Page.executeJs(Class)} calls with an element argument
 * in flow-components 25.4.0-rc4; vaadin/flow-components#10960 marks their
 * element with {@code @OptionalElement}. Map also makes page calls, but
 * without an element argument, so vaadin/flow#27810 does not hold them.
 * <p>
 * Each case hides the component, or changes it while hidden, then shows it.
 * {@link GridProbeJs} records in {@code data-order} whether
 * {@code $connector} existed when an element call ran.
 */
@AnonymousAllowed @Route("connector-visibility")
public class ConnectorVisibilityView extends VerticalLayout {

    public ConnectorVisibilityView() {
        add(new H2("Components with a connector, visible and hidden"));
        add(new Paragraph("Runs with vaadin.contentSecurityPolicy=strict. "
                + "No case may log a browser error or a CSP violation."));
        comboBoxHiddenFromStart();
        comboBoxChangedWhileHidden();
        comboBoxLazyHiddenFromStart();
        multiSelectComboBox();
        datePickerHiddenFromStart();
        datePickerChangedWhileHidden();
        timePickerHiddenFromStart();
        timePickerChangedWhileHidden();
        tabsHiddenFromStart();
        tabsChangedWhileHidden();
        virtualListHiddenFromStart();
        virtualListChangedWhileHidden();
        add(new Paragraph("End of cases"));
    }

    // C1: ComboBox hidden from the start, element call made at once
    private void comboBoxHiddenFromStart() {
        ComboBox<String> combo = new ComboBox<>("C1", items("c1-item", 3));
        combo.setId("c1-combo");
        combo.setVisible(false);
        probe(combo, "e1");
        section("C1. ComboBox hidden from the start", combo,
                button("c1-show", "Show", () -> combo.setVisible(true)));
    }

    // C2: hide, set new items and a value, show (resetConnector is a page
    // call with an @OptionalElement element, sent at once)
    private void comboBoxChangedWhileHidden() {
        ComboBox<String> combo = new ComboBox<>("C2", items("c2-item", 3));
        combo.setId("c2-combo");
        section("C2. ComboBox: hide, new items and value, show", combo,
                button("c2-hide-change", "Hide and change", () -> {
                    combo.setVisible(false);
                    combo.setItems(items("c2-new", 3));
                    combo.setValue("c2-new-2");
                    probe(combo, "e2");
                }), button("c2-show", "Show", () -> combo.setVisible(true)));
    }

    // C3: lazy data provider (filtering on the server), hidden from the start
    private void comboBoxLazyHiddenFromStart() {
        List<String> all = items("c3-item", 200);
        ComboBox<String> combo = new ComboBox<>("C3");
        combo.setId("c3-combo");
        combo.setItems(query -> all.stream()
                .filter(s -> s.contains(query.getFilter().orElse("")))
                .skip(query.getOffset()).limit(query.getLimit()));
        combo.setVisible(false);
        section("C3. Lazy ComboBox hidden from the start", combo,
                button("c3-show", "Show", () -> combo.setVisible(true)));
    }

    // M1: MultiSelectComboBox, values selected while hidden
    private void multiSelectComboBox() {
        MultiSelectComboBox<String> combo = new MultiSelectComboBox<>("M1",
                items("m1-item", 4));
        combo.setId("m1-combo");
        combo.setVisible(false);
        probe(combo, "e1");
        section("M1. MultiSelectComboBox hidden from the start", combo,
                button("m1-select", "Select 1 and 3 (hidden)",
                        () -> combo.select("m1-item-1", "m1-item-3")),
                button("m1-show", "Show", () -> combo.setVisible(true)));
    }

    // D1: DatePicker hidden from the start, German locale: the connector
    // formats the value
    private void datePickerHiddenFromStart() {
        DatePicker date = new DatePicker("D1");
        date.setId("d1-date");
        date.setLocale(Locale.GERMANY);
        date.setValue(LocalDate.of(2026, 12, 24));
        date.setVisible(false);
        probe(date, "e1");
        section("D1. DatePicker hidden from the start (de-DE)", date,
                button("d1-show", "Show", () -> date.setVisible(true)));
    }

    // D2: hide, change locale and value, show
    private void datePickerChangedWhileHidden() {
        DatePicker date = new DatePicker("D2");
        date.setId("d2-date");
        date.setLocale(Locale.GERMANY);
        date.setValue(LocalDate.of(2026, 1, 2));
        section("D2. DatePicker: hide, locale en-US and value, show", date,
                button("d2-hide-change", "Hide and change", () -> {
                    date.setVisible(false);
                    date.setLocale(Locale.US);
                    date.setValue(LocalDate.of(2026, 12, 24));
                }), button("d2-show", "Show", () -> date.setVisible(true)));
    }

    // T1: TimePicker hidden from the start, US locale
    private void timePickerHiddenFromStart() {
        TimePicker time = new TimePicker("T1");
        time.setId("t1-time");
        time.setLocale(Locale.US);
        time.setValue(LocalTime.of(14, 30));
        time.setVisible(false);
        probe(time, "e1");
        section("T1. TimePicker hidden from the start (en-US)", time,
                button("t1-show", "Show", () -> time.setVisible(true)));
    }

    // T2: hide, change locale and value, show
    private void timePickerChangedWhileHidden() {
        TimePicker time = new TimePicker("T2");
        time.setId("t2-time");
        time.setLocale(Locale.US);
        time.setValue(LocalTime.of(9, 15));
        section("T2. TimePicker: hide, locale de-DE and value, show", time,
                button("t2-hide-change", "Hide and change", () -> {
                    time.setVisible(false);
                    time.setLocale(Locale.GERMANY);
                    time.setValue(LocalTime.of(14, 30));
                }), button("t2-show", "Show", () -> time.setVisible(true)));
    }

    // B1: Tabs hidden from the start; the items-changed listener (page call)
    // must work after it is shown
    private void tabsHiddenFromStart() {
        Tabs tabs = new Tabs(tab("b1-tab-1"), tab("b1-tab-2"));
        tabs.setId("b1-tabs");
        Span selected = result("b1-selected");
        tabs.addSelectedChangeListener(e -> selected.setText("selected="
                + (e.getSelectedTab() == null ? "none"
                        : e.getSelectedTab().getId().orElse("?"))));
        tabs.setVisible(false);
        section("B1. Tabs hidden from the start", tabs, selected,
                button("b1-show", "Show", () -> tabs.setVisible(true)),
                button("b1-add", "Add a tab",
                        () -> tabs.add(tab("b1-tab-3"))));
    }

    // B2: hide, add a tab, select it, remove the first, show
    private void tabsChangedWhileHidden() {
        Tab first = tab("b2-tab-1");
        Tabs tabs = new Tabs(first, tab("b2-tab-2"));
        tabs.setId("b2-tabs");
        Span selected = result("b2-selected");
        tabs.addSelectedChangeListener(e -> selected.setText("selected="
                + (e.getSelectedTab() == null ? "none"
                        : e.getSelectedTab().getId().orElse("?"))));
        section("B2. Tabs: hide, add, select, remove, show", tabs, selected,
                button("b2-hide-change", "Hide and change", () -> {
                    tabs.setVisible(false);
                    Tab third = tab("b2-tab-3");
                    tabs.add(third);
                    tabs.setSelectedTab(third);
                    tabs.remove(first);
                }), button("b2-show", "Show", () -> tabs.setVisible(true)));
    }

    // L1: VirtualList hidden from the start
    private void virtualListHiddenFromStart() {
        VirtualList<String> list = list("l1-list", items("l1-item", 50));
        list.setVisible(false);
        probe(list, "e1");
        section("L1. VirtualList hidden from the start", list,
                button("l1-show", "Show", () -> list.setVisible(true)));
    }

    // L2: hide, new items, scroll to the end, show
    private void virtualListChangedWhileHidden() {
        VirtualList<String> list = list("l2-list", items("l2-item", 50));
        section("L2. VirtualList: hide, new items, scroll, show", list,
                button("l2-hide-change", "Hide and change", () -> {
                    list.setVisible(false);
                    list.setItems(items("l2-new", 300));
                    list.scrollToIndex(250);
                    probe(list, "e2");
                }), button("l2-show", "Show", () -> list.setVisible(true)));
    }

    private static VirtualList<String> list(String id, List<String> items) {
        VirtualList<String> list = new VirtualList<>();
        list.setId(id);
        list.setRenderer(new ComponentRenderer<Span, String>(s -> new Span(s)));
        list.setItems(items);
        list.setHeight("120px");
        list.setWidth("300px");
        return list;
    }

    private static Tab tab(String id) {
        Tab tab = new Tab(id);
        tab.setId(id);
        return tab;
    }

    private static void probe(Component component, String step) {
        component.getElement().executeJs(GridProbeJs.class).record(step);
    }

    private static List<String> items(String prefix, int count) {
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
