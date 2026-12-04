package org.vaadin.example;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.datetimepicker.DateTimePicker;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.contextmenu.GridContextMenu;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.richtexteditor.RichTextEditor;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.virtuallist.VirtualList;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.server.streams.UploadHandler;

/**
 * Vaadin components used without any JavaScript in the application code.
 * This view needs no change for a strict Content Security Policy.
 */
@Route(value = "components", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Components")
public class ComponentsView extends VerticalLayout {

    private final List<Product> products = Product.all();
    private final Span result = new Span();

    public ComponentsView() {
        add(new H2("Vaadin components"));
        result.setId("result");
        result.getStyle().set("font-weight", "600");
        add(result);

        TabSheet tabs = new TabSheet();
        tabs.setId("tabs");
        tabs.setWidthFull();
        tabs.add("Data", data());
        tabs.add("Fields", fields());
        tabs.add("Overlays", overlays());
        tabs.add("More", more());
        add(tabs);
    }

    private Component data() {
        // Grid: sorting, multi-select, component column, item details and a
        // context menu
        Grid<Product> grid = new Grid<>();
        grid.setId("components-grid");
        grid.addColumn(Product::sku).setHeader("SKU").setSortable(true);
        grid.addColumn(Product::name).setHeader("Name").setSortable(true);
        grid.addColumn(Product::stock).setHeader("Stock").setSortable(true);
        grid.addColumn(new ComponentRenderer<>(p -> {
            Button order = new Button("Order",
                    e -> show("ordered " + p.name()));
            order.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return order;
        })).setHeader("Action");
        grid.setItemDetailsRenderer(new ComponentRenderer<>(
                p -> new Span("Details of " + p.name() + ": " + p.stock()
                        + " in stock")));
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.asMultiSelect().addValueChangeListener(e -> show("selected "
                + e.getValue().stream().map(Product::sku).sorted()
                        .collect(Collectors.joining(", "))));
        GridContextMenu<Product> menu = grid.addContextMenu();
        menu.addItem("Reorder", e -> e.getItem()
                .ifPresent(p -> show("reorder " + p.name())));
        grid.setItems(products);
        grid.setHeight("280px");

        // TreeGrid
        TreeGrid<String> tree = new TreeGrid<>();
        tree.setId("tree-grid");
        tree.addHierarchyColumn(s -> s).setHeader("Warehouse");
        tree.setItems(List.of("North", "South"),
                s -> s.contains("/") ? List.of()
                        : List.of(s + "/Aisle 1", s + "/Aisle 2"));
        tree.asSingleSelect().addValueChangeListener(
                e -> show("tree " + e.getValue()));
        tree.setHeight("200px");

        // VirtualList
        VirtualList<Product> list = new VirtualList<>();
        list.setId("virtual-list");
        list.setItems(products);
        list.setRenderer(new ComponentRenderer<>(
                p -> new Span(p.sku() + " " + p.name())));
        list.setHeight("200px");

        HorizontalLayout lower = new HorizontalLayout(tree, list);
        lower.setWidthFull();
        return new VerticalLayout(grid, lower);
    }

    private Component fields() {
        ComboBox<Product> combo = new ComboBox<>("Product");
        combo.setId("combo-box");
        combo.setItems(products);
        combo.setItemLabelGenerator(Product::name);
        combo.setRenderer(new ComponentRenderer<>(p -> new Span(
                p.name() + " (" + p.stock() + ")")));
        combo.addValueChangeListener(e -> show("combo " + e.getValue().name()));

        // Lazy loading from a callback
        ComboBox<String> lazy = new ComboBox<>("SKU (lazy)");
        lazy.setId("lazy-combo-box");
        lazy.setItems(query -> products.stream().map(Product::sku)
                .filter(s -> s.contains(query.getFilter().orElse("")))
                .skip(query.getOffset()).limit(query.getLimit()));
        lazy.addValueChangeListener(e -> show("lazy " + e.getValue()));

        MultiSelectComboBox<Product> multi = new MultiSelectComboBox<>(
                "Products");
        multi.setId("multi-combo-box");
        multi.setItems(products);
        multi.setItemLabelGenerator(Product::name);
        multi.addValueChangeListener(e -> show("multi " + e.getValue().size()));

        DatePicker date = new DatePicker("Delivery date", LocalDate.now());
        date.setId("date-picker");
        date.addValueChangeListener(e -> show("date " + e.getValue()));
        TimePicker time = new TimePicker("Time");
        time.setId("time-picker");
        time.addValueChangeListener(e -> show("time " + e.getValue()));
        DateTimePicker dateTime = new DateTimePicker("Pick-up");
        dateTime.setId("date-time-picker");

        Select<String> select = new Select<>();
        select.setLabel("Warehouse");
        select.setId("select");
        select.setItems("North", "South", "East", "West");
        select.addValueChangeListener(e -> show("select " + e.getValue()));

        TextField name = new TextField("Name");
        name.setId("text-field");
        name.setRequired(true);
        name.setValueChangeMode(com.vaadin.flow.data.value.ValueChangeMode.EAGER);
        name.addValueChangeListener(e -> show("text " + e.getValue()));

        VerticalLayout layout = new VerticalLayout(
                new HorizontalLayout(combo, lazy, multi),
                new HorizontalLayout(date, time, dateTime),
                new HorizontalLayout(select, name));
        return layout;
    }

    private Component overlays() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Edit product");
        TextField field = new TextField("Name", "Product 1", "");
        dialog.add(field);
        Button save = new Button("Save", e -> {
            show("dialog saved " + field.getValue());
            dialog.close();
        });
        save.setId("dialog-save");
        dialog.getFooter().add(new Button("Cancel", e -> dialog.close()), save);
        dialog.setDraggable(true);
        dialog.setResizable(true);
        dialog.setWidth("400px");
        Button openDialog = new Button("Open dialog", e -> dialog.open());
        openDialog.setId("open-dialog");

        ConfirmDialog confirm = new ConfirmDialog("Delete product?",
                "This can't be undone.", "Delete",
                e -> show("confirmed delete"));
        confirm.setCancelable(true);
        Button openConfirm = new Button("Delete...", e -> confirm.open());
        openConfirm.setId("open-confirm");

        Button notify = new Button("Notify",
                e -> Notification.show("Stock updated", 3000,
                        Notification.Position.BOTTOM_START));
        notify.setId("notify");

        MenuBar menuBar = new MenuBar();
        menuBar.setId("menu-bar");
        MenuItem file = menuBar.addItem("File");
        SubMenu fileMenu = file.getSubMenu();
        fileMenu.addItem("Export CSV", e -> show("menu export CSV"));
        fileMenu.addItem("Export PDF", e -> show("menu export PDF"));
        menuBar.addItem("Help", e -> show("menu help"));

        Button popoverTarget = new Button("Popover");
        popoverTarget.setId("popover-target");
        Popover popover = new Popover(new Span("Stock is checked every hour"));
        popover.setTarget(popoverTarget);

        Button withTooltip = new Button("Tooltip");
        withTooltip.setId("tooltip-target");
        withTooltip.setTooltipText("A tooltip from the server");

        HorizontalLayout row = new HorizontalLayout(openDialog, openConfirm,
                notify, menuBar, popoverTarget, withTooltip);
        row.setAlignItems(FlexComponent.Alignment.BASELINE);
        return row;
    }

    private Component more() {
        Upload upload = new Upload(UploadHandler.inMemory((meta, bytes) -> getUI()
                .ifPresent(ui -> ui.access(() -> show("uploaded "
                        + meta.fileName() + " ("
                        + new String(bytes, StandardCharsets.UTF_8).length()
                        + " chars)")))));
        upload.setId("upload");

        RichTextEditor editor = new RichTextEditor();
        editor.setId("rich-text-editor");
        editor.setValue("<p>Write <b>release notes</b> here</p>");
        editor.setHeight("200px");
        editor.addValueChangeListener(e -> show("rte changed"));

        Details details = new Details("Shipping rules",
                new Span("Orders before 14:00 ship the same day."));
        details.setId("details");
        details.addOpenedChangeListener(
                e -> show("details " + (e.isOpened() ? "opened" : "closed")));

        return new VerticalLayout(upload, editor, details);
    }

    private void show(String text) {
        result.setText(text);
    }
}
