package org.vaadin.example.usesfix;

import org.vaadin.example.Helps;
import org.vaadin.example.PageHelp;

import com.acme.addon.ReflectedImportJs;
import com.acme.addon.ReflectedJs;
import com.acme.addon.ReflectedShorthandJs;
import com.acme.addon.unbundled.UnbundledChildJs;
import com.acme.addon.unbundled.UnbundledContextJs;
import com.acme.addon.unbundled.UnbundledImportChildJs;
import com.acme.addon.unbundled.UnbundledImportJs;
import com.acme.addon.unbundled.UnbundledJs;
import com.acme.addon.unbundled.UnbundledKeyEvent;
import com.acme.addon.unbundled.UnbundledPageJs;
import com.acme.addon.unbundled.StaticSnippetHolder;
import com.acme.addon.unbundled.StaticSnippetHolderOutsideRequest;
import com.acme.addon.unbundled.UnbundledSnippets;
import com.acme.addon.unbundled.UnbundledStaticSnippets;
import com.acme.addon.unbundled.UnbundledTwinJs;

import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/**
 * The fix that the error of vaadin/flow#27078 suggests: a class the scanner
 * reaches (a route) names the definition with {@code @Uses}, so the production
 * bundle carries its JavaScript and {@code /missing} works.
 * <p>
 * Also names the definitions of {@code /string-fallback} (vaadin/flow#27884),
 * so that every call there uses the bundle. Not {@code UnbundledBrokenSnippets}
 * (SN12, SN13): its JavaScript does not compile, so it would stop the build.
 */
@Route("uses-fix")
@Uses(ReflectedJs.class)
@Uses(ReflectedShorthandJs.class)
@Uses(ReflectedImportJs.class)
@Uses(UnbundledJs.class)
@Uses(UnbundledPageJs.class)
@Uses(UnbundledChildJs.class)
@Uses(UnbundledTwinJs.class)
@Uses(UnbundledImportJs.class)
@Uses(UnbundledImportChildJs.class)
@Uses(UnbundledContextJs.class)
@Uses(UnbundledSnippets.class)
@Uses(UnbundledKeyEvent.class)
@Uses(UnbundledStaticSnippets.class)
@Uses(StaticSnippetHolder.class)
@Uses(StaticSnippetHolderOutsideRequest.class)
public class UsesFixView extends Div implements PageHelp {

    @Override
    public PageHelp.Help help() {
        return Helps.USES_FIX;
    }
}
