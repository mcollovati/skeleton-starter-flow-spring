/**
 * JavaScript definitions for vaadin/flow#27884 that no route reaches. The
 * application gets to them only through {@link UnbundledCases}, which it loads
 * by its name, so the production build leaves their JavaScript out of the
 * bundle (as for {@code ReflectedJs}, vaadin/flow#27078). The {@code uses-fix}
 * profile names them with {@code @Uses}, and then the bundle carries them.
 * <p>
 * Each expression has a marker such as {@code S1:}, so a test can see in the
 * UIDL response whether the JavaScript itself was sent.
 */
package com.acme.addon.unbundled;
