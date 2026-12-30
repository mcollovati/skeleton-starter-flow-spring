package org.vaadin.example.tests;

/** What is checked in every case. {@code /ui} stands for the real mapping. */
enum Check {
    LOGIN_VIEW("anonymous GET /ui/login gives 200"),
    PUBLIC_VIEW("anonymous GET /ui/ gives 200"),
    PUBLIC_INIT("the public view renders for an anonymous user (init and UIDL requests)"),
    PRIVATE_REDIRECT("anonymous GET /ui/private redirects to /ui/login"),
    STATIC_FILE("anonymous GET /ui/sw.js is not blocked"),
    PWA_ICON("anonymous GET of a custom icon under /ui/ is not blocked"),
    PWA_MANIFEST("anonymous GET of a custom manifest under /ui/ is not blocked"),
    OUTSIDE("anonymous GET /private, outside /ui, is not served"),
    LOGIN("login as user, then redirect back to /ui/private"),
    LOGIN_DEFAULT_TARGET("login without a saved request redirects to /ui/"),
    PRIVATE_VIEW("user gets the private view"),
    ADMIN_DENIED("user does not get the admin view"),
    ADMIN_VIEW("admin gets the admin view"),
    REST_API("GET /api/hello needs a login"),
    WARNING("the mapping warning is logged only when it is expected");

    final String description;

    Check(String description) {
        this.description = description;
    }
}
