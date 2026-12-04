package org.vaadin.example;

import java.util.List;
import java.util.Random;

import com.acme.widgets.Badge;
import com.acme.widgets.Gauge;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.charts.Chart;
import com.vaadin.flow.component.charts.model.ChartType;
import com.vaadin.flow.component.charts.model.Configuration;
import com.vaadin.flow.component.charts.model.ListSeries;
import com.vaadin.flow.component.charts.model.XAxis;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route(value = "", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Dashboard")
public class DashboardView extends VerticalLayout {

    private final Random random = new Random(1);

    public DashboardView() {
        add(new H2("Dashboard"));

        // Vaadin Charts with a tooltip formatter function as a string
        Chart chart = new Chart(ChartType.COLUMN);
        chart.setId("stock-chart");
        Configuration conf = chart.getConfiguration();
        conf.setTitle("Stock per warehouse");
        XAxis xAxis = new XAxis();
        xAxis.setCategories("North", "South", "East", "West");
        conf.addxAxis(xAxis);
        conf.addSeries(new ListSeries("Stock", 120, 80, 45, 160));
        conf.getTooltip().setFormatterFunction(
                JsSnippets.of(ChartFormatters.class).unitsTooltip());
        chart.setHeight("280px");
        add(chart);

        // Own connector through a global variable
        Sparkline sparkline = new Sparkline();
        sparkline.setId("sparkline");
        sparkline.setValues(List.of(3, 7, 4, 9, 6));
        Button refresh = new Button("Refresh trend",
                e -> sparkline.setValues(random.ints(8, 0, 10).boxed().toList()));
        refresh.setId("refresh-trend");
        add(new HorizontalLayout(sparkline, refresh));

        // In-house add-on: gauge and badge
        Gauge gauge = new Gauge();
        gauge.setId("gauge");
        gauge.setWidth("300px");
        gauge.setLabelFormatter(JsSnippets.of(GaugeFormats.class).percent());
        gauge.setValue(42);
        Button raise = new Button("Raise",
                e -> gauge.setValue(Math.min(100, gauge.getValue() + 10)));
        raise.setId("raise-gauge");
        add(new HorizontalLayout(gauge, raise));

        Badge badge = new Badge("Warehouse status");
        badge.setId("badge");
        Button ok = new Button("OK", e -> badge.setColor("green"));
        ok.setId("badge-ok");
        Button alert = new Button("Alert", e -> badge.setColor("red"));
        alert.setId("badge-alert");
        add(new HorizontalLayout(badge, ok, alert));
    }
}
