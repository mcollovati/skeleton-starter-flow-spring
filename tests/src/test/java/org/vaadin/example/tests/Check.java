package org.vaadin.example.tests;

/** What is checked. {@code /ui} is left out of the paths. */
enum Check {
    // The first requests, also start a servlet that is loaded lazily
    CONCURRENT_START("20 parallel first requests all reach Vaadin, with the security headers"),
    // How a request reaches Vaadin
    DIRECT_CALL("Vaadin is called in the REQUEST dispatch, not in a forward"),
    PATHS("servletPath, pathInfo and requestURI of an encoded path are as with a servlet at /*"),
    RIGHT_SERVLET("the root Vaadin servlet handles the request"),
    ASYNC_SUPPORTED("requests of Vaadin support async"),
    OPTIONS("Spring MVC answers OPTIONS with an Allow header, and Vaadin does not get it"),
    OTHER_METHODS("PUT, DELETE and PATCH reach Vaadin"),
    // Responses of the servlet
    HEADERS("page, static file, init, sendError and redirect have the security headers"),
    HEAD("a HEAD request gives 200 without a body"),
    ERROR_STATUS("sendError in Vaadin keeps the status"),
    REDIRECT("sendRedirect in Vaadin works"),
    EXCEPTION("an exception in Vaadin gives 500"),
    FLUSH("a response that is flushed halfway is complete"),
    NO_CONTENT("a 204 response works"),
    WRAPPER_FILTER("a filter that writes the response after the servlet (ETag) works"),
    // Vaadin features
    PUBLIC_VIEW("the public view renders (init and UIDL requests)"),
    STATIC_FILE("a file in META-INF/resources (root mapping only), a bundle file, and 404 for a missing bundle file"),
    DOWNLOAD("a 5 MB download is complete"),
    UPLOAD("a 3 MB upload (raw body) reaches the view"),
    UPLOAD_MULTIPART("a multipart upload reaches the view"),
    PUSH_LONG_POLLING("a server push arrives with long polling, three times"),
    PUSH_WEBSOCKET("a server push arrives with a WebSocket"),
    // Spring Security
    PRIVATE_REDIRECT("an anonymous user is sent to the login view"),
    LOGIN("login, then back to the private view, which knows the user"),
    ADMIN_DENIED("user does not get the admin view"),
    ADMIN_VIEW("admin gets the admin view"),
    // Spring MVC next to Vaadin
    CONTROLLER("a REST endpoint works"),
    CONTROLLER_ASYNC("a REST endpoint that returns a future works"),
    CONTROLLER_FORWARD("a controller can forward to a Vaadin page"),
    RESOURCE_HANDLER("a Spring MVC resource handler works"),
    EXCLUDED_URL("vaadin.exclude-urls does not reach Vaadin"),
    ERROR_PAGE("a Vaadin page as the error page of the container works"),
    API_UNKNOWN("an unknown path under /api/ gives 404 and does not reach Vaadin"),
    SECOND_SERVLET("the second Vaadin servlet handles /second/*"),
    // Hilla
    HILLA_ENDPOINT("a public endpoint works, and rejects a wrong CSRF token"),
    HILLA_ENDPOINT_LOGIN("an endpoint that needs login gives 401 without login, and knows the user after it"),
    HILLA_PUSH("a Flux endpoint sends three values with Hilla push"),
    HILLA_VIEW("the public React view opens, the private one needs login"),
    // The end
    STOP("the app stops without an error"),
    STOP_UNUSED("the app stops without an error when the Vaadin servlet never started");

    final String description;

    Check(String description) {
        this.description = description;
    }
}
