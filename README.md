# Add-on frontend code under the strict CSP: Function/eval() overrides

Validates the workaround suggested in vaadin/docs#6882 (migration guide, Handle
Add-Ons) for an add-on whose **frontend files** compile JavaScript from
strings (`new Function()`, `eval()`): with
`vaadin.contentSecurityPolicy=strict`, a script loaded with `@JsModule` on
the main layout overrides the `Function` constructor and `eval()` with
functions written in advance.

Vaadin 25.4.0-rc4, production build, Spring Boot.

## The app

- `src/main/frontend/csp-overrides.js`: the script as the documentation
  shows it. The only addition is the outer `if`, marked REPRODUCER ONLY,
  which skips the script when `repro.no-overrides=true`, so one build gives
  the baseline too.
- `MainLayout` loads the script with `@JsModule("./csp-overrides.js")`.
- `addon.js` stands for the frontend file of an add-on. `run()` calls
  `new Function('value', 'return value.toFixed(2)')` and
  `eval('(function (x) { return x * 2; })')`, and checks
  `(() => {}) instanceof Function`.
- The add-on code runs in four places:

| Case | When the strings are compiled | Where the module is |
|---|---|---|
| eager | while the module loads | `EagerAddon`, a component in `MainLayout` (same chunk as the script) |
| route | while the module loads | `RouteAddon`, a component in `MainView`, not in the layout |
| call | when called | `AddonJs`, a declared `JsModuleInvokers` interface, from a button in `MainView` |
| lazy | while the module loads | `LazyAddon`, only in `LazyView` (`/lazy`), which is in its own chunk. The layout navigates to it by path, so the build doesn't reach it from the layout |

- `MainView` also has an `executeJs()` call with a string, sent from the
  server.

## Steps

```
mvn -Pproduction package
java -Dvaadin.contentSecurityPolicy=strict [-Drepro.no-overrides=true] -jar target/spring-skeleton-1.0-SNAPSHOT.jar
```

Open http://localhost:8080. The results of the eager, route and lazy cases are
in the `data-addon-eager`, `data-addon-route` and `data-addon-lazy`
attributes of `<html>`. Click "add-on frontend code" for the call case,
"executeJs string" for the server string, and "Lazy view" for the lazy case.
Also open http://localhost:8080/lazy directly.

## Results

Checked in headless Chrome. In every case the response had Vaadin's enforced
`Content-Security-Policy` header.

| Case | With the script | Without the script (`repro.no-overrides=true`) |
|---|---|---|
| eager | `Function=3.14; eval=42; instanceof=true` | `Function` and `eval` blocked (`EvalError`) |
| route | `Function=3.14; eval=42; instanceof=true` | blocked |
| call | `Function=3.14; eval=42; instanceof=true` | blocked |
| lazy, after navigation (not run before it) | `Function=3.14; eval=42; instanceof=true` | blocked |
| lazy, `/lazy` opened directly | `Function=3.14; eval=42; instanceof=true` | blocked |
| `executeJs()` string from the server | server throws `ContentSecurityPolicyViolationException` | same |

- With the script, the browser console has no errors and no warnings from
  the app.
- Without the line `window.Function.prototype = originalFunction.prototype;`,
  the add-on still compiles, but `(() => {}) instanceof Function` is `false`.
  The line is needed.
- A string sent through a Vaadin API throws on the server in the `strict`
  mode, before the browser gets it, so the script doesn't help there.
- In the generated `generated-flow-imports.js` and the route chunks, the
  layout's `@JsModule` is imported before the modules of the components in
  the layout and in the route. The eager and route cases depend on this
  order.
