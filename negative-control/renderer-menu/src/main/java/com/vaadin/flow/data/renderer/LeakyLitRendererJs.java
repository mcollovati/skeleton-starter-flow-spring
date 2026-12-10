package com.vaadin.flow.data.renderer;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.internal.nodefeature.ReturnChannelRegistration;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

import tools.jackson.databind.node.ArrayNode;

/**
 * NEGATIVE CONTROL ONLY: the renderer set with a page call whose container is
 * an optional element, so the call (and the template captures in it) is sent
 * even while the container is hidden. This is the change that
 * vaadin/flow-components#10891 warns against.
 */
@JsDefinition
interface LeakyLitRendererJs extends JsInvokers {

    @JsExpression("if ($0) window.Vaadin.setCompiledLitRenderer($0, $1, $2, $3, $4, $5, $6);")
    void setCompiledLitRenderer(@OptionalElement Element container,
            String rendererName, CompiledLitTemplate template,
            ReturnChannelRegistration returnChannel, ArrayNode clientCallables,
            String propertyNamespace, String appId);
}
