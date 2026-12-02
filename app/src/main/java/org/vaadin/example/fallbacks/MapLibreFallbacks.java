package org.vaadin.example.fallbacks;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;

/**
 * String JavaScript that maplibre 2.1.1 sends.
 * Pasted from the warnings of the warn mode.
 */
@JsDefinition
@JsStringFallback
public interface MapLibreFallbacks extends JsInvokers {

    @JsExpression("var style = null;\nif(!style) {\n    style = \"https://demotiles.maplibre.org/style.json\";\n}\nconst component = this;\nconst conf = {\n   container: this,\n   style: style,\n   interactive : true,\n   cooperativeGestures : false\n}\n// center & zoom only if explicitly set, can com from style as well\nif(true) {\n    conf.center = [22.3,60.45];\n}\nif(true) {\n conf.zoom =  5.0;\n}\nconst customAttribution = null;\nif(customAttribution) {\n    conf.attributionControl = { customAttribution: customAttribution };\n}\n\nthis.map = new maplibregl.Map(conf);\n\nthis.map.on('load', () => {\n    component.styleloaded = true;\n});\n\nthis.getViewPort = () => {\n    const b = this.map.getBounds();\n    return {\n        sw : b.getSouthWest(),\n        ne : b.getNorthEast(),\n        c : this.map.getCenter(),\n        bearing : this.map.getBearing(),\n        pitch : this.map.getPitch()\n    };\n}\n\nthis.map.addControl(new maplibregl.NavigationControl());\nsetTimeout(() => this.map.resize(),0);")
    PendingJavaScriptResult initMap();
}
