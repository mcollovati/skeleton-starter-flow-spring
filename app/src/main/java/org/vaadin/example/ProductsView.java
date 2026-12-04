package org.vaadin.example;

import java.util.List;

import com.acme.widgets.AutoSaveField;
import com.acme.widgets.CopyBox;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route(value = "products", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Products")
public class ProductsView extends VerticalLayout {

    private static final ProductTemplates TEMPLATES = JsSnippets
            .of(ProductTemplates.class);

    private final List<Product> products = Product.all();
    private final Span selected = new Span();
    private final Span searched = new Span();
    private final Span saved = new Span();
    private final Span editorSaved = new Span();

    public ProductsView() {
        add(new H2("Products"));

        // Search box: a DOM listener with a string filter and event data
        Input search = new Input();
        search.setId("search");
        search.setPlaceholder("Search and press Enter");
        search.getElement().addEventListener("keydown",
                event -> searched.setText("searched: " + event.getEventData()
                        .get("event.target.value").asString()))
                .setFilterExpression(
                        JsSnippets.of(SearchEventJs.class).enterKey())
                .addEventDataPath("event.target.value");
        searched.setId("searched");
        add(new HorizontalLayout(search, searched));

        // Grid with a Lit renderer template as a string
        Grid<Product> grid = new Grid<>();
        grid.setId("grid");
        grid.addColumn(Product::sku).setHeader("SKU");
        grid.addColumn(LitRenderer.<Product> of(TEMPLATES.name())
                .withProperty("name", Product::name)
                .withFunction("select", this::select)).setHeader("Name");
        grid.addColumn(Product::stock).setHeader("Stock");
        grid.setItems(products);
        grid.setHeight("250px");
        selected.setId("selected");
        add(grid, selected);

        // A scrolling list with a "back to top" button
        Div list = new Div();
        list.setId("list");
        list.setHeight("120px");
        list.getStyle().set("overflow", "auto").set("border", "1px solid #ccc");
        products.forEach(p -> list.add(new Div(p.name())));
        Button bottom = new Button("To bottom",
                e -> list.getElement().executeJs(ScrollJs.class).scrollTo(100000));
        bottom.setId("to-bottom");
        Button top = new Button("Back to top",
                e -> list.getElement().executeJs(ScrollJs.class).scrollTo(0));
        top.setId("to-top");
        add(list, new HorizontalLayout(bottom, top));

        // Outline color built into the string
        Button lowStock = new Button("Mark low stock",
                e -> markList(list, "orange"));
        lowStock.setId("mark-low");
        Button noStock = new Button("Mark no stock",
                e -> markList(list, "red"));
        noStock.setId("mark-none");
        add(new HorizontalLayout(lowStock, noStock));

        // Editor panel: Enter in its input saves, through a shortcut whose
        // listen-on element is located with a string
        Div editor = new Div();
        editor.setId("editor");
        Input name = new Input();
        name.setId("editor-name");
        editor.add(name);
        Button save = new Button("Save",
                e -> editorSaved.setText("saved: " + name.getValue()));
        save.addClickShortcut(Key.ENTER).listenOn(editor);
        Shortcuts.setShortcutListenOnElementLocator(
                JsSnippets.of(EditorSnippets.class).editorInput(), editor);
        editorSaved.setId("editor-saved");
        add(new HorizontalLayout(editor, save, editorSaved));

        // In-house add-on: copy box and auto-save field
        CopyBox copyBox = new CopyBox("SKU-1001, SKU-1002, SKU-1003");
        copyBox.setId("copy-box");
        Button selectAll = new Button("Select all", e -> copyBox.selectAll());
        selectAll.setId("select-all");
        add(new HorizontalLayout(copyBox, selectAll));

        AutoSaveField notes = new AutoSaveField(
                value -> saved.setText("auto-saved: " + value));
        notes.setId("notes");
        saved.setId("auto-saved");
        add(new HorizontalLayout(notes, saved));

        // Copy the first SKU to the clipboard through the page
        Button copySku = new Button("Copy first SKU",
                e -> getUI().ifPresent(ui -> ui.getPage().executeJs(PageJs.class)
                        .rememberCopied(products.get(0).sku())
                        .then(String.class, v -> selected.setText("copied: " + v))));
        copySku.setId("copy-sku");
        add(copySku);
    }

    private void select(Product product) {
        selected.setText("selected: " + product.name());
    }

    private static void markList(Div list, String color) {
        list.getElement().executeJs(OutlineJs.class).setOutlineColor(color);
    }
}
