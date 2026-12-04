package org.vaadin.example;

import com.vaadin.flow.component.charts.model.ChartFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface ChartFormatters extends JsSnippets {

    @JsExpression("return this.x + ': ' + this.y + ' units';")
    ChartFunction unitsTooltip();
}
