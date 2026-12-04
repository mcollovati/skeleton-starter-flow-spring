package org.vaadin.example.ecosystem;

import java.util.List;

import org.vaadin.example.MainLayout;

import com.flowingcode.vaadin.addons.orgchart.OrgChart;
import com.flowingcode.vaadin.addons.orgchart.OrgChartItem;
import com.flowingcode.vaadin.addons.xterm.XTerm;
import com.wontlost.ckeditor.CKEditorPreset;
import com.wontlost.ckeditor.VaadinCKEditor;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Published add-ons from the Vaadin Directory that send JavaScript as
 * strings: OrgChart 5.4.0, XTerm console 3.3.0 and CKEditor 6.1.0.
 */
@Route(value = "more-addons", layout = MainLayout.class)
@PageTitle("More add-ons")
@AnonymousAllowed
public class MoreAddonsView extends VerticalLayout {

    public MoreAddonsView() {
        add(new H2("More published add-ons"));

        add(new H3("OrgChart"));
        OrgChartItem root = new OrgChartItem(1, "John Williams", "Director");
        root.setChildren(
                List.of(new OrgChartItem(2, "Anna Thompson", "Manager")));
        OrgChart chart = new OrgChart(root);
        chart.setId("orgchart");
        Button hire = new Button("Hire a developer",
                e -> chart.addChildren(2, List.of(
                        new OrgChartItem(3, "Mark Brown", "Developer"))));
        hire.setId("hire");
        add(chart, hire);

        add(new H3("XTerm console"));
        XTerm term = new XTerm();
        term.setId("term");
        term.setCursorBlink(true);
        term.writeln("Hello from the server");
        term.setWidth("600px");
        term.setHeight("150px");
        add(term);

        add(new H3("CKEditor"));
        VaadinCKEditor editor = VaadinCKEditor
                .withPreset(CKEditorPreset.BASIC);
        editor.setId("ckeditor");
        Button setValue = new Button("Set text",
                e -> editor.setValue("<p>Hello <b>CSP</b></p>"));
        setValue.setId("ckeditor-set");
        Button insert = new Button("Insert",
                e -> editor.insertText(" world"));
        insert.setId("ckeditor-insert");
        add(editor, new HorizontalLayout(setValue, insert));
    }
}
