package org.vaadin.example.views;

import jakarta.servlet.GenericServlet;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinServlet;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public view. Spring Security must let an anonymous user open it
 * ({@code RequestUtil.isAnonymousRoute}), and the button checks that UIDL
 * requests of an anonymous user work
 * ({@code RequestUtil.isFrameworkInternalRequest}).
 * <p>
 * It also shows which servlet the security checks use: with
 * vaadin/flow#27805 the first initialized Vaadin servlet is stored in the
 * servlet context under the name of the {@link VaadinServlet} class. Without
 * the PR the attribute does not exist.
 */
@Route("")
@AnonymousAllowed
public class PublicView extends VerticalLayout {

    public PublicView() {
        setId("public-view");
        Paragraph servlet = new Paragraph("Servlet used by the security checks: "
                + securityServlet() + " / this request: "
                + VaadinServlet.getCurrent().getServletName() + " ("
                + VaadinServlet.getCurrent().getClass().getSimpleName() + ")");
        servlet.setId("security-servlet");
        Paragraph result = new Paragraph();
        result.setId("public-result");
        Button button = new Button("Server round trip",
                e -> result.setText("Round trip OK"));
        button.setId("public-button");
        add(new H1("Public view"), servlet, button, result,
                new Anchor("private", "Private view"),
                new Anchor("admin", "Admin view"));
    }

    private static String securityServlet() {
        Object attribute = VaadinServlet.getCurrent().getServletContext()
                .getAttribute(VaadinServlet.class.getName());
        return attribute instanceof GenericServlet servlet
                ? servlet.getServletName()
                : "<no attribute>";
    }
}
