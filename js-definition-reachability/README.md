# Optimized bundle with add-on CSP fallbacks (vaadin/flow#27077, #27078, #27441, #27423, #27424, #27425, #27568, #27821, #27814, #27853, #27884)

This branch is `repro/addon-csp-fallback-layer1` plus two add-on classes
(`com.acme.addon.UnusedDefinition`, `com.acme.addon.ReflectedJs`), a view and
an IT for a definition that is really missing, and a view and an IT for a
direct call to a string fallback interface. It checks that the production
build with `optimizeBundle` (the default of `build-frontend`) still carries
the `@JsStringFallback` interfaces of the application. Nothing in the
application refers to them: Flow finds them by the string an add-on sends.
So the bytecode scanner never reaches them, and vaadin/flow#27077 must keep
them for another reason.

`UnusedDefinition` has a `@JsDefinition` and a `@DomEvent` with a filter and
event data. No route reaches it, so with #27077 none of its JavaScript may be
in the bundle.

Every view has a menu on the left (`MainLayout`, applied with `@Layout`)
that links to all use cases, grouped by issue or PR.

## Steps

Install Flow with the change (flow-bom, flow-server, flow-build-tools,
vaadin-dev-server, flow-client, flow-maven-plugin), then:

```
rm -rf app/src/main/bundles
mvn install -DskipTests -pl addon
mvn -Pit verify -pl app
grep -c 'acme-unused\|AcmeUnusedKey' app/src/main/frontend/generated/vaadin-js-definitions.js
```

## Results (2026-11-25, strict, production mode)

| Flow | AddonCspIT | `UnusedDefinition` JavaScript in the bundle | Fallback functions in the bundle |
| --- | --- | --- | --- |
| main b75785d3d1 | 17 of 17 | yes (3: definition, filter, event data) | yes |
| #27078 d634b64873 merged with #27077 6602fca52d | 17 of 17 | no (0) | yes (calls, functions, filter and event data) |

With #27077, `js-string-fallbacks.json` lists both fallback interfaces, and
`jsDefinitionFunctionIds` in `stats.json` has all their ids. In the
`uses-fix` run below, the server log has no `ERROR` or `WARN` line, so #27078
does not report the fallbacks or the reached `EnterField` event as missing.

## A definition that is really missing (vaadin/flow#27078)

`com.acme.addon.ReflectedJs` is a `@JsDefinition` that
`MissingDefinitionView` (`/missing`) loads by its name with `Class.forName`
and calls through reflection. The scanner can not follow that, so with
#27077 the bundle does not carry it. The `uses-fix` profile adds
`UsesFixView` (`/uses-fix`) with `@Uses(ReflectedJs.class)`, the fix that the
error suggests.

`MissingDefinitionIT` presses the button twice and reads the server log,
which the `it` profile writes to `app/target/server.log`:

```
rm -rf app/src/main/bundles
mvn clean -Pit verify -pl app              # without the fix
rm -rf app/src/main/bundles
mvn clean -Pit,uses-fix verify -pl app     # with the fix
```

Delete `app/src/main/bundles` when you switch: a bundle saved by one run is
reused by the next. `clean` empties the server log, which is appended to.

| Flow | Profile | Result |
| --- | --- | --- |
| #27078 + #27077 | (none) | the call does nothing in the browser, and the browser console shows no error; the server logs one `ERROR` for two calls: `com.acme.addon.ReflectedJs declares JavaScript that was not included when creating the production bundle, so using it fails in the browser. ... If needed add a @Uses(ReflectedJs.class) to a class that the application uses.` |
| #27078 + #27077 | `uses-fix` | the call works; no `ERROR` or `WARN` in the server log |
| main b75785d3d1 | (none) | the call works (every definition is collected), so the IT fails on purpose: `Expected: Not marked`, `Received: Marked by ReflectedJs` |

`AddonCspIT` passes 17 of 17 in all three runs.

## A direct call to a string fallback interface (vaadin/flow#27078)

`DirectFallbackView` (`/direct-fallback`) calls `AcmeCspFallbacks` directly,
as application code may do once the interface exists:
`panel.getElement().executeJs(AcmeCspFallbacks.class)`, then
`scrollToBottom()` and `scrollTop()`. The build registers these functions
under the ids of string fallbacks. So the bundle check must look for those
ids, not for the ids of the plain JavaScript. #27078 fixed this in
3f8c95b4fd. `DirectFallbackIT` checks that the call works and that the
server log has no line about `AcmeCspFallbacks`. It runs in the same
`mvn clean -Pit verify -pl app`.

| Flow | Result |
| --- | --- |
| #27078 2dbc299775 (before the fix) | the call works, but the server logs a wrong error: `org.vaadin.example.AcmeCspFallbacks declares JavaScript that was not included when creating the production bundle ...`, so the IT fails |
| #27078 e68a80763a (with the fix) | the call works and nothing is logged; 19 of 19 tests pass, with and without `uses-fix` |

## Retest on the #27078 head (2026-11-26)

#27078 e68a80763a contains #27077 6602fca52d. The results above are the
same there: 19 of 19 tests pass in both variants, `UnusedDefinition` is not
in the bundle, both fallback interfaces are listed and bundled, and the only
server log error is the expected one for `ReflectedJs` (without `uses-fix`).

## Methods without `@JsExpression` (vaadin/flow#27441)

With #27441, a method of an interface that extends `JsInvokers` can leave
out `@JsExpression`: `void focus();` runs `return this.focus();` on the
element. These cases check the shorthand in an add-on, in the production
bundle that `optimizeBundle` makes, under strict CSP.

Add-on classes:

- `ShorthandBox.BoxJs`: shorthand methods (no arguments, two arguments,
  variadic, `PendingJavaScriptResult`, `JavaScriptResult<Boolean>`, two
  overloads) and one annotated method. `ShorthandView` reaches it.
- `UnusedDefinition.UnusedShorthandJs`: a shorthand method that no route
  reaches, so it may not be in the bundle.
- `ReflectedShorthandJs`: like `ReflectedJs`, called only through
  reflection from `MissingShorthandView` (`/missing-shorthand`). The
  `uses-fix` profile adds `@Uses(ReflectedShorthandJs.class)`.

`ShorthandView` (`/shorthand`), package `org.vaadin.example.shorthand`:

| Row | Case | Expected |
| --- | --- | --- |
| S1 | `focus()` | the box has focus |
| S2 | `setAttribute(name, value)` | the attribute is set |
| S3 | `append(String...)` | the texts are appended (last argument spread) |
| S4 | `getAttribute(name)` returning `PendingJavaScriptResult` | the value comes back |
| S5 | `hasAttribute(name)` returning `JavaScriptResult<Boolean>` | `true` comes back |
| S6 | `toggleAttribute(name)` and `toggleAttribute(name, force)` | both attributes set |
| S7 | annotated `mark(value)` in the same interface | `data-acme` set |
| S8 | `SubBoxJs` (application) extends `BoxJs`, declares nothing | inherited methods work |
| S9 | `TypoJs.focuss()`, a typo | fails in the browser, the error handler gets it |
| R1 | `Page.executeJs(BoxJs.class)` | refused in Java: a page call runs on no element |
| R2 | `MixedInJs`: `blur()` mixed in from an interface that does not extend `JsInvokers` | refused in Java |
| R3 | `JsSnippets` interface with a method without `@JsExpression` | refused in Java |

`ShorthandIT` checks each row, that the bundle has `BoxJs` and not
`UnusedShorthandJs`, and the `/missing-shorthand` case (one `ERROR` that
names `ReflectedShorthandJs` without `uses-fix`, the call works with it). It
runs in the same commands as `MissingDefinitionIT`:

```
rm -rf app/src/main/bundles
mvn install -DskipTests -pl addon
mvn clean -Pit verify -pl app
rm -rf app/src/main/bundles
mvn clean -Pit,uses-fix verify -pl app
```

### Results (2026-11-26, #27441 d7b6049adb, strict, production mode)

33 of 33 tests pass, with and without `uses-fix` (`AddonCspIT` 17,
`ShorthandIT` 14, `MissingDefinitionIT` 1, `DirectFallbackIT` 1).

- S1-S8 work, with no browser console error. The bundle has the `BoxJs`
  functions (`this.append(...$0)`, `this.toggleAttribute($0, $1)`) and not
  `acmeUnusedShorthand`.
- S9: the error handler gets `TypeError: this.focuss is not a function`. The
  server does not notice the typo.
- R1: `IllegalArgumentException: com.acme.addon.ShorthandBox$BoxJs has append,
  focus, getAttribute, hasAttribute, setAttribute, toggleAttribute,
  toggleAttribute without @JsExpression, ...`. The overloaded name is listed
  twice.
- R2: `... MixedInJs declares no JavaScript to run for blur. Annotate every
  method with @JsExpression, or declare it in an interface that extends
  JsInvokers to call the method of the same name on the element`.
- R3: `... ShorthandSnippetsJs declares no JavaScript to run for focus.
  Annotate every method with @JsExpression`.
- The build logs `Leaving the JavaScript of ... out of the bundle` for
  `MixedInJs` and `ShorthandSnippetsJs` (both on purpose) and goes on.
- Without `uses-fix`: `/missing-shorthand` does nothing, no browser console
  error, and the server logs one `ERROR` for two calls:
  `com.acme.addon.ReflectedShorthandJs declares JavaScript that was not
  included when creating the production bundle ... add a
  @Uses(ReflectedShorthandJs.class) ...`. With `uses-fix` the call works and
  the server log has no `ERROR` or `WARN` line.

### Control: main without #27441 (2026-11-26, 2f4cede19d, the PR base)

`ShorthandIT` fails 12 of 14, with and without `uses-fix`. The other 19
tests pass. Only R2 and R3 pass, because they are refused on both builds.

- S1-S8: `executeJs(BoxJs.class)` is refused in Java:
  `com.acme.addon.ShorthandBox$BoxJs declares no JavaScript to run for
  append, setAttribute, getAttribute, hasAttribute, focus, toggleAttribute,
  toggleAttribute. Annotate every method with @JsExpression`. S7 fails too,
  although `mark` is annotated, since the whole interface is refused.
- S9: the typo is refused in Java the same way, so the browser is never
  reached.
- R1: refused, but with the old message, so the expected text does not match.
- The build logs `Leaving the JavaScript of ... out of the bundle` for
  `BoxJs`, `SubBoxJs`, `TypoJs` and `ReflectedShorthandJs`, so the bundle
  check fails (`this.append(...$0)` is missing).
- `/missing-shorthand`: the call fails in Java
  (`DefaultErrorHandler: Unexpected error: com.acme.addon.ReflectedShorthandJs
  declares no JavaScript to run for replaceChildren ...`), not with the
  #27078 bundle error, and the result text stays empty.

Not covered here: hotswap and the dev loop (see `repro/js-definition-hierarchy-hotswap`),
and a `@JsStringFallback` interface with a method without `@JsExpression`.

## Imports from modules (`@JsDefinitionImport`, vaadin/flow#27423)

`@JsDefinitionImport(from, defaultExport, namespace, exports)` on a
`JsInvokers` definition gives its JavaScript names from a module, like an
`import` statement. The generated function loads the module with `import()`
on the first call. These cases check the annotation in an add-on and in the
application, in the production bundle that `optimizeBundle` makes, under
strict CSP.

Add-on classes and modules:

- `ImportBox.ImportBoxJs`: imports `format` (default export) and `upper`
  from `acme-format.js` (in `META-INF/frontend`), and `acme-label.js` (in
  `META-INF/resources/frontend`) as the namespace `labels`. It also has a
  `@JsModule("./acme-eager.js")` and a method without `@JsExpression`.
  `ImportView` reaches it.
- `ImportBox.AltFormatJs`: the same JavaScript as `ImportBoxJs.showFormatted`
  (`this.textContent = format($0);`), with `format` from `acme-format-alt.js`.
- `UnusedDefinition.UnusedImportJs`: imports `acme-unused-import.js`. No
  route reaches it, so the function and the module may not be in the bundle.
- `ReflectedImportJs`: imports `acme-reflected-import.js` and is called only
  through reflection from `MissingImportView` (`/missing-import`). The
  `uses-fix` profile adds `@Uses(ReflectedImportJs.class)`.

The modules set `window.acmeFormatLoads`, `window.acmeLabelLoads` and
`window.appFormatLoads` when they load, so the test can see when, and how
often, each module is loaded.

`ImportView` (`/imports`), package `org.vaadin.example.imports`; the
application definitions are in `AppImports`, and the application module is
`app/src/main/frontend/app-format.js`:

| Row | Case | Expected |
| --- | --- | --- |
| I1 | default export and a named export: `upper(format($0))` | `[ONE]` |
| I2 | namespace, with the default export through it: `labels.default` | `label: two label-1 label-default` |
| I3 | `PendingJavaScriptResult` | `[three]` comes back |
| I4 | `JavaScriptResult<String>` | `label-1` comes back |
| I5 | variadic: `$0.map(format)` | `[a] [b] [c]` |
| I6 | a method without `@JsExpression` (`focus()`) in an interface with imports | the box has focus |
| I7 | `AltFormatJs`: same JavaScript, other imports | `<seven>`, while `ImportBoxJs` still gives `[seven]` |
| I8 | `AppFormatJs` (application) extends `ImportBoxJs` and imports another `format` from `app-format.js` | inherited method `[eight]` (the add-on's `format`), own method `{eight}` |
| I9 | `Page.executeJs(PageImportJs.class)`, module of the project | `NINE!` comes back |
| I10 | npm package: `from = "lit", exports = { "html", "render" }` | `<b class="lit">ten</b>` is rendered |
| I11 | `arguments` holds the imported values, as the Javadoc says | `3` (`format`, `upper`, `labels`) |
| I12 | `exports = "notExported"`, which the module does not have | fails in the browser, the error handler gets it |
| I13 | order of calls: `reset()`, `ConnectorJs.init()` (imports `init` from `app-connector.js`) and `record("after-init")` in one response; see [Review findings](#review-findings-on-vaadinflow27457-2026-11-27) | `data-order` is `init after-init:ready`. Fails on purpose |
| X1 | `JsSnippets` interface with an import | refused in Java; accepted since vaadin/flow#27853, see [Imports in snippets](#imports-in-snippets-jssnippets-with-jsdefinitionimport-vaadinflow27853) |
| X2 | import that names nothing | refused in Java |
| X3 | `defaultExport = "default"` (reserved word) | refused in Java |
| X4 | `namespace = "$0"` (argument name) | refused in Java |
| X5 | `format` from two modules | refused in Java |
| X6 | bad import (`namespace = "class"`) on a parent interface that is not a definition | refused in Java, the message names the parent |

`AppImports.ImportOnClass` was a class with the annotation. It is not used
anywhere; the build only logged an error for it. With vaadin/flow#27568 such
a class stops the build (in production only when a route reaches it), so it
moved to the `import-on-class` profile, see
[A module missing from an add-on jar, and `@JsDefinitionImport` on a class](#a-module-missing-from-an-add-on-jar-and-jsdefinitionimport-on-a-class-2026-12-01-pr-vaadinflow27568).

`ImportIT` checks each row, that the modules are loaded on the first call
and once (I1, I3 and I8 make three calls through two definitions that
import `acme-format.js`), that `acme-eager.js` is loaded with the view, what
the bundle carries, and the `/missing-import` case. It runs in the same
commands as `MissingDefinitionIT`:

```
rm -rf app/src/main/bundles
mvn install -DskipTests -pl addon
mvn clean -Pit verify -pl app
rm -rf app/src/main/bundles
mvn clean -Pit,uses-fix verify -pl app
```

### Results (2026-11-27, feat/js-definition-import b097481362, strict, production mode)

54 of 54 tests pass, with and without `uses-fix` (`AddonCspIT` 17,
`ShorthandIT` 14, `ImportIT` 21, `MissingDefinitionIT` 1,
`DirectFallbackIT` 1).

- I1-I11 work, with no browser console error. Each module is in a chunk of
  its own (`acme-format-*.js`, `acme-label-*.js`, `app-format-*.js`,
  `acme-format-alt-*.js`). None of them is loaded when the view opens, and
  each is loaded once after three calls. `acme-eager.js` (`@JsModule` on
  the same definition) is loaded with the view.
- The generated file imports the jar modules as
  `import("Frontend/generated/jar-resources/acme-format.js")`, the project
  module as `import("Frontend/app-format.js")` and the npm package as
  `import("lit")`.
- I12: the error handler gets `TypeError: t is not a function`. The
  production build minifies the names of the generated function, so the
  message does not name `notExported`. In development mode it does:
  `TypeError: notExported is not a function`. Nothing checks the export
  names at build time.
- X1-X6 are refused in Java with these messages:
  - X1: `... ImportSnippetsJs is annotated with @JsDefinitionImport, which
    only applies to an interface that extends JsInvokers. The function of a
    snippet is not asynchronous, so it can not wait for a module to load`
  - X2: `... NoNamesJs has @JsDefinitionImport(from = "./app-format.js")
    with no names to import. Declare a defaultExport, a namespace or
    exports, or use @JsModule to load the module for its side effects`
  - X3, X4: `... declares 'default' in @JsDefinitionImport(from =
    "./app-format.js"), which can not be imported as a name. Use a
    JavaScript identifier that is not a reserved word, not $0, $1, ...,
    which name the arguments, and not $executionContext. ...` (`'$0'` for X4)
  - X5: `... DuplicateNameJs declares 'format' more than once in
    @JsDefinitionImport. Import one of them as a namespace`
  - X6: `... InheritedBadImportJs extends ...BadImportParent, which declares
    'class' in @JsDefinitionImport(...) ...`
- The build logs `Leaving the JavaScript of ... out of the bundle` with the
  same message for X1-X6, and `Ignoring @JsDefinitionImport on
  org.vaadin.example.imports.AppImports$ImportOnClass, which only applies to
  an interface whose methods a definition extending JsInvokers declares`,
  and goes on.
- The bundle does not have `UnusedImportJs` or `acme-unused-import.js`.
- Without `uses-fix`: `/missing-import` does nothing, no browser console
  error, and the server logs one `ERROR` for two calls:
  `com.acme.addon.ReflectedImportJs declares JavaScript that was not
  included when creating the production bundle ... add a
  @Uses(ReflectedImportJs.class) ...`. With `uses-fix` the call works (the
  text from `acme-reflected-import.js` is shown), the module is in the build,
  and the server log has no `ERROR` or `WARN` line.

Development mode (`mvn spring-boot:run -pl app`, then the browser tests with
`mvn -Pit failsafe:integration-test -pl app '-Dit.test=ImportIT#i*+modules*+x*'`):
19 of 19 pass. At startup, Flow builds a new dev bundle ("Detected changed
content for frontend files that JavaScript definitions import").

### The bundle is rebuilt when an imported file changes

`mvn clean package -DskipTests -pl app`, run again after each change (the
bundle saved in `app/src/main/bundles` is kept between the runs):

| Change | Build log |
| --- | --- |
| none | `A production mode bundle build is not needed` |
| `app/src/main/frontend/app-format.js` (project file) | `Detected changed content for frontend files that JavaScript definitions import: - app-format.js`, then a new build |
| the same file changed back | the same, a new build |
| `acme-format.js` in the add-on jar (`META-INF/frontend`), `mvn install -pl addon` | `... - acme-format.js`, then a new build |
| `acme-label.js` in the add-on jar (`META-INF/resources/frontend`) | `... - acme-label.js`, then a new build; the new text is in the chunk |

### Two cases in profiles of their own

Each of these stops the build, so they are not in the default build.

- `-Pfallback-import` adds `FallbackImportJs`, a `@JsStringFallback`
  interface with `@JsDefinitionImport`. `build-frontend` fails:
  `Could not execute build-frontend goal: ...FallbackImportJs is annotated
  with @JsDefinitionImport, which does not apply to an interface annotated
  with @JsStringFallback: the string it stands in for can not name what a
  module exports`. This is how the build treats every `@JsStringFallback`
  interface that can not stand in for a string (#27128): the application
  owns it, so the build fails. The build first logs `Leaving the JavaScript
  of ... out of the bundle` with the same message.
- `-Pmissing-module` adds `MissingModuleView` (`/missing-module`), which a
  route reaches, with a definition that imports `./acme-does-not-exist.js`.
  The bundle check logs `No file found for 'acme-does-not-exist.js'`, then
  Vite fails: `[UNLOADABLE_DEPENDENCY] Could not load
  src/main/frontend/acme-does-not-exist.js`, and shows the generated line
  (`import("Frontend/acme-does-not-exist.js")`). The message does not name
  the Java interface. Unresolved modules are vaadin/flow#27424; the profile
  now has more cases, see
  [Modules the build can not resolve](#modules-the-build-can-not-resolve-vaadinflow27424).

```
rm -rf app/src/main/bundles
mvn clean -Pfallback-import package -DskipTests -pl app
rm -rf app/src/main/bundles
mvn clean -Pmissing-module package -DskipTests -pl app
```

Not covered here: hotswap and the dev loop with imports.

### Review findings on vaadin/flow#27457 (2026-11-27)

These cases show the three findings of the review
(https://github.com/vaadin/flow/pull/27457#pullrequestreview-6087071461).
Flow `feat/js-definition-import` 48a0555cc6, strict, production mode.

**1. An import name and a `const` with the same name.** The `name-clash`
profile adds `NameClashView` (`/name-clash`). Its definition imports
`format` from `app-format.js`, and the method `local()` declares
`const format = ...`. `local()` does not use the import, and was valid
before the import was added. The server accepts the interface. Vite fails:

```
[PARSE_ERROR] Identifier `format` has already been declared
 627 │   return (async function (format) {
 628 │ const format = '<' + $0 + '>'; return format;
```

The message shows the generated line, but not the Java interface.

```
rm -rf app/src/main/bundles
mvn clean -Pname-clash package -DskipTests -pl app
```

Not checked: development mode, where the whole generated file should fail to
load, so that no definition works.

**2. Paths that rebuild the bundle on every build.** Each profile adds one
view with a definition that imports the path. The first build works (Vite
builds the import). The second build, with nothing changed, should log
`A production mode bundle build is not needed`, but it runs Vite again:

| Profile | `from` | Second build logs |
| --- | --- | --- |
| `rebuild-query` | `./app-style.css?inline` | `No file found for 'app-style.css?inline'`, then `Running Vite` |
| `rebuild-no-extension` | `./app-probe` (for `app-probe.js`) | `No file found for 'app-probe'`, then `Running Vite` |

```
rm -rf app/src/main/bundles
mvn clean -Prebuild-query package -DskipTests -pl app
mvn clean -Prebuild-query package -DskipTests -pl app
```

The same for `rebuild-no-extension` (delete `app/src/main/bundles` before
the first build).

**3. Order of calls (row I13).** In one response the server sends
`reset()`, then `ConnectorJs.init()`, which imports `init`, and
`record("after-init")`, which has no import. `init` sets `$connector` on the
element, as in the example of the `@JsDefinitionImport` Javadoc
(`connector.initLazy(this)`). Each step is added to `data-order`.
`ImportIT.i13_callsRunInTheOrderTheyWereSent` expects
`init after-init:ready` and fails on purpose:

```
I13: first click 'after-init:missing init', second click 'after-init:missing init'
```

`record` runs before `init`, also on the second click, when the module is
already loaded. `mvn clean -Pit verify -pl app`: 55 tests, 54 pass, and
`i13_callsRunInTheOrderTheyWereSent` fails. The `uses-fix` run was not
repeated.

#### Retest on the fixes (2026-11-27, 9b003631c1)

The PR fixed findings 1 and 2 (b1d8647621, 9b003631c1) and documented
finding 3 in the Javadoc. Two browser tests were added for the profiles:
`NameClashIT` runs with `-Pit,name-clash`, `RebuildPathIT` with
`-Pit,rebuild-*`. Each one is skipped without its profile.

- **1. Name clash:** `mvn clean -Pit,name-clash verify -pl app` builds.
  `NameClashIT` passes: `local()` returns `<x>` (its `const format` hides the
  import) and `formatted()` still returns `{y}`, with no browser console
  error.
- **2. Rebuild:** fixed. For each profile, the IT build, then a build with no
  change, then a build after a line is added to the imported file:

  | Profile | Call in the browser | No change | File changed |
  | --- | --- | --- | --- |
  | `rebuild-query` | `.app-style{color:green}` | `A production mode bundle build is not needed` | `Detected changed content for frontend files that JavaScript definitions import: - app-style.css`, new build |
  | `rebuild-no-extension` | `probe x` | not needed | `Detected changed frontend files: - app-probe.js`, new build |

  The Vite config of Flow gives a CSS file imported with `?inline` as a Lit
  `CSSResult`, so `RebuildQueryView` reads `cssText`.
- **3. Order of calls:** not changed in the client, so
  `i13_callsRunInTheOrderTheyWereSent` still fails on purpose
  (`after-init:missing init` on both clicks). The Javadoc now says that the
  JavaScript of an importing call runs after the calls that follow it in the
  same round trip.

`mvn clean -Pit verify -pl app`: 57 tests, 54 pass, 2 skipped (the profile
tests), I13 fails. The same with each profile, where its own test runs and
passes.

#### Jar file imported with a query (2026-11-27, 9197eb4636)

c7f802e9e4 fixes a jar file imported with a query, and 9197eb4636 strips the
query in one place. The `rebuild-jar-query` profile adds `RebuildJarQueryView`
(`/rebuild-jar-query`), which imports `./acme-style.css?inline` from the
`META-INF/frontend` of the add-on. `RebuildPathIT` runs with
`-Pit,rebuild-jar-query`.

- **Before the fix (9b003631c1):** the generated file imports
  `Frontend/acme-style.css?inline`, a path in the project, and Vite fails:
  `[UNLOADABLE_DEPENDENCY] Could not load src/main/frontend/acme-style.css?inline`.
- **On 9197eb4636:** the generated file imports
  `Frontend/generated/jar-resources/acme-style.css?inline`, and the call
  returns `.acme-style{color:#00f}` in the browser. A second build with no
  change logs `A production mode bundle build is not needed`. After the CSS
  file in the add-on changes (and the add-on is installed again), the next
  build logs `Detected changed content for frontend files that JavaScript
  definitions import: - acme-style.css` and runs Vite.

```
rm -rf app/src/main/bundles
mvn clean install -DskipTests -pl addon
mvn clean -Pit,rebuild-jar-query verify -pl app
```

`mvn clean -Pit verify -pl app` on 9197eb4636: 57 tests, 54 pass, 2 skipped,
I13 fails on purpose. The same with `name-clash`, `rebuild-query` and
`rebuild-no-extension`, where the profile's own test passes.

## Modules the build can not resolve (vaadin/flow#27424)

vaadin/flow#27424 first asked that a module of `@JsDefinitionImport` that
the build can not resolve does not stop the build: vaadin/flow#27491 left
the functions out of the bundle, and a call of such a method threw on the
server. vaadin/flow#27568 (fixes vaadin/flow#27554) changes that before any
release: a `./` file (of the project or of a jar) that can not be found now
stops the build, in production and in development mode, as a missing
`@JsModule` file does. The check runs before Vite, so the error names the
Java interface, its methods and the module. An npm package is still kept
when in doubt (U6). The results before #27568 are kept below.

The cases are now in two profiles. The rows of the table keep their names.

| Row | Case | Profile | Expected since #27568 |
| --- | --- | --- | --- |
| U0 | `ResolvedJs` imports `./app-format.js` | `unreached-missing` | `{zero}` |
| U1-U4 | `MissingModuleJs` (`show`, `call` with `PendingJavaScriptResult`, `focus` without `@JsExpression`) imports `./acme-does-not-exist.js` | `missing-module` | the build stops; the error names `MissingModuleJs (methods call, focus, show)` |
| U5 | `ChildMissingJs` extends `ResolvedParent` (imports `./app-format.js`) and imports `./acme-child-missing.js` | `missing-module` | the build stops; only `(method childCall)` is named, not the inherited `parentFormatted` |
| U6 | `UndeclaredPackageJs` imports `@lit/reactive-element`, which the project does not declare but which is installed as a dependency of `lit` | `unreached-missing` | kept: `value function` |
| U7 | `Page.executeJs(PageMissingJs.class)`, imports `./acme-page-missing.js` | `missing-module` | the build stops; `PageMissingJs (method shout)` |
| U8 | `UnreachedMissing.UnreachedMissingJs` imports `./acme-unreached-missing.js`; no route uses it | `unreached-missing` | production: the build passes, the definition is not in the bundle. Development: every definition is rendered, so the dev bundle build stops |
| U9 | a module definition (`JsModuleInvokers`) whose module does not exist | `module-missing` | the build stops; `ModuleMissingView$MissingModuleJs (method initLazy)`, see [Module definitions](#module-definitions-jsmoduleinvokers-vaadinflow27425) |

`UnreachedMissingIT` (profile `unreached-missing`, production mode only)
checks U0, U6, that U8 is not in the bundle, and that neither
`vaadin-js-definition-ids.json` nor `stats.json` has the list of left-out
functions (`unresolvedImports`, `jsDefinitionUnresolvedImports`) that
#27568 removed.

```
rm -rf app/src/main/bundles
mvn install -DskipTests -pl addon
mvn clean -Pit,unreached-missing verify -pl app
```

`missing-module` has no IT, since the build stops. Check by hand:

```
rm -rf app/src/main/bundles
mvn clean -Pmissing-module package -DskipTests -pl app
```

- The build fails before Vite with `Can not find the modules that these
  JavaScript definitions import:` and one item for each interface, with
  its methods and the module.
- Build `unreached-missing` first (it saves `app/src/main/bundles/prod.bundle`),
  then `missing-module` twice without removing the bundle: the bundle check
  must ask for a build both times, so the build fails again rather than
  logging `A production mode bundle build is not needed`.
- Add `acme-does-not-exist.js` (default export), `acme-child-missing.js`
  (export `child`) and `acme-page-missing.js` (export `shout`) to
  `app/src/main/frontend`: the build passes. Remove them afterwards.

Development mode (dev bundle):

```
rm -rf app/src/main/bundles
mvn clean spring-boot:run -Pmissing-module -pl app
```

The application starts, but every page shows `The Vite dev server failed
to start: ...ExecutionFailedException: Can not find the modules ...`, with
the same items. The same happens with `-Punreached-missing`, for U8.

An npm package that the project does not declare and that is not installed
is in a profile of its own, as it stops the build. The `missing-package`
profile adds `MissingPackageView` (`/missing-package`), with a definition
that imports `acme-not-installed-package`. The build keeps the function, as
the package could be installed as a dependency of another one, and logs the
reason only at DEBUG level. So Vite stops the build, and with `-X` the log
has a line that names the Java interface. #27568 does not change this:

```
rm -rf app/src/main/bundles
mvn clean -Pmissing-package package -DskipTests -pl app
```

### Results (2026-12-01, PR vaadin/flow#27568 8b2fee3130)

All as expected. Flow from the PR branch, installed in a private local
repository; Vaadin 25.4.0-beta3 with Flow 25.5-SNAPSHOT.

- `-Pit,unreached-missing verify`: 61 tests, 1 failure (I13, on purpose),
  2 skipped. `UnreachedMissingIT` 4 of 4. No `Can not find` in the build
  log.
- `-Pmissing-module package`: the build fails before Vite.

  ```
  [ERROR] ... Could not execute build-frontend goal: Can not find the modules that these JavaScript definitions import:
   - org.vaadin.example.missingmodule.MissingModuleView$ChildMissingJs (method childCall): the module './acme-child-missing.js' that it imports with @JsDefinitionImport can not be found, as no file 'acme-child-missing.js' is in META-INF/frontend or META-INF/resources/frontend of the class path, and neither it nor a file with one of the extensions .mjs, .js, .mts, .ts, .jsx, .tsx, .json or an index file of a folder of that name is in the frontend folder '.../app/src/main/frontend'
   - org.vaadin.example.missingmodule.MissingModuleView$MissingModuleJs (methods call, focus, show): the module './acme-does-not-exist.js' ...
   - org.vaadin.example.missingmodule.MissingModuleView$PageMissingJs (method shout): the module './acme-page-missing.js' ...
  ```

  The list is logged once by the task (Maven prints the exception message
  again in its summary). The other `ERROR` entries of the branch (the
  definitions that are wrong on purpose, `ImportOnClass`) come before it,
  as before.
- With the saved bundle of `unreached-missing`, two `-Pmissing-module`
  builds in a row both log `Detected JavaScript that the bundle does not
  carry, declared by: ...ChildMissingJs, ...MissingModuleJs,
  ...PageMissingJs` and `A production mode bundle build is needed`, then
  fail with the same list. The bundle check does not log the list itself.
- With the three files added, the build logs the same detection, runs Vite
  and passes. `vaadin-js-definitions.js` imports all three files.
- `-Pmodule-missing package` (U9): fails before Vite with `Can not find the
  module that this JavaScript definition imports:` and
  `...ModuleMissingView$MissingModuleJs (method initLazy): the module
  './acme-module-does-not-exist.js' ...`.
- `-Pmissing-package package`: unchanged, Vite stops with `Rolldown failed
  to resolve import "acme-not-installed-package"`.
- Development mode, `-Punreached-missing` and `-Pmissing-module`: the
  application starts, `DevModeStartupListener` logs `Could not initialize
  dev mode handler. One of the node tasks failed` with the list, and every
  page shows it after `The Vite dev server failed to start:`. With
  `unreached-missing` the only item is `UnreachedMissing$UnreachedMissingJs
  (method call)`. So, as for a missing `@JsModule` file, a broken definition
  that no view uses stops development mode for every view.

The hotswap of a definition with a missing module (the
`JsDefinitionHotswapper` change) is case M7 on the branch
`repro/js-definition-hierarchy-hotswap`.

### A module missing from an add-on jar, and `@JsDefinitionImport` on a class (2026-12-01, PR vaadin/flow#27568)

Add-on profiles, each used with app profiles:

- Add-on `missing-jar-module` adds `com.acme.addon.BrokenBox`. Its
  definition `BrokenBoxJs` imports `./acme-format.js` (in the jar) and
  `./acme-broken-missing.js` (not in the jar). App `missing-jar-module` adds
  `MissingJarModuleView` (`/missing-jar-module`), which uses it.
- `@JsDefinitionImport` on a class. Since 59874a7dce of the PR this stops
  the build, rather than an `ERROR` line in the log, so
  `AppImports.ImportOnClass` moved out of the default build to the app
  profile `import-on-class` (`org.vaadin.example.importonclass.ImportOnClass`,
  not used). App `import-on-class-reached` adds a route that uses
  `ReachedImportOnClass`. The add-on profile `import-on-class` adds
  `com.acme.addon.MisplacedImport`, which the app profile
  `addon-import-on-class-reached` uses.

Install the add-on with `clean` each time: without it, files and classes
of an earlier profile stay in `addon/target/classes` and end up in the jar.
`scripts/27568-cases.sh` runs all of these (see
[Running the cases with a script](#running-the-cases-with-a-script)).

```
rm -rf app/src/main/bundles
mvn clean install -DskipTests -Pmissing-jar-module -pl addon
mvn clean -Pit verify -pl app                                          # J1
mvn clean -Pmissing-jar-module package -DskipTests -pl app             # J2
mvn clean spring-boot:run -pl app                                      # J3
mvn clean install -DskipTests -pl addon
mvn clean -Pimport-on-class package -DskipTests -pl app                # C1
mvn clean -Pimport-on-class-reached package -DskipTests -pl app        # C3
mvn clean spring-boot:run -Pimport-on-class -pl app                    # C5
mvn clean install -DskipTests -Pimport-on-class -pl addon
mvn clean package -DskipTests -pl app                                  # C2
mvn clean -Paddon-import-on-class-reached package -DskipTests -pl app  # C4
mvn clean install -DskipTests -pl addon                                # back to normal
```

Results on 7bfe375fed (with f3a32ff7f8, which checks only the reached
classes in an optimized production build):

| Case | Result |
| --- | --- |
| J1: add-on with `BrokenBox`, no route uses it, production | Builds. `BrokenBox` is not in the bundle (with the ITs on 6dab81793e: 57 tests, only I13 fails, on purpose) |
| J2: `/missing-jar-module` uses `BrokenBox` | The build stops before Vite: `Can not find the module that this JavaScript definition imports: - com.acme.addon.BrokenBox$BrokenBoxJs (method show): the module './acme-broken-missing.js' that it imports with @JsDefinitionImport can not be found, as no file 'acme-broken-missing.js' is in META-INF/frontend or META-INF/resources/frontend of the class path, ...` |
| J2 with `acme-broken-missing.js` added to `addon/src/main/resources/META-INF/frontend` | Builds; the generated file imports `jar-resources/acme-broken-missing.js` |
| J3: add-on with `BrokenBox`, no route uses it, development mode | The dev bundle build stops, every page shows the error for `BrokenBox$BrokenBoxJs`, as for U8 |
| C1: `ImportOnClass` in the app, not used, production | Builds, nothing logged about it |
| C2: `MisplacedImport` in the add-on, not used, production | Builds, nothing logged about it |
| C3: a route uses `ReachedImportOnClass` | The build stops: `Can not use @JsDefinitionImport on this class, as the annotation works only on interfaces. ... - org.vaadin.example.importonclassreached.ReachedImportOnClass` |
| C4: a route uses `MisplacedImport` of the add-on | The build stops with the same message for `com.acme.addon.MisplacedImport` |
| C5: `ImportOnClass` not used, development mode | The dev bundle build stops, every page shows the message for `ImportOnClass`, as for J3 |

On 6dab81793e, C1 and C2 stopped the build too: `findMisplacedImports`
looked at every annotated class, without the reachability filter that
production uses for the definitions. So an unused add-on class stopped the
build of every application that had the jar. Reported in
https://github.com/vaadin/flow/pull/27568#issuecomment-7307083193, fixed in
f3a32ff7f8.

### Running the cases with a script

`scripts/27568-cases.sh` runs every case of this section and checks its
result: whether the build passes or fails, and the lines that the log or the
error page must (or must not) have. It uses only Maven, `grep` and `curl`.
Install Flow with the PR first, then from the project root:

```
scripts/27568-cases.sh                       # all cases
scripts/27568-cases.sh --list                # the case names and what each checks
scripts/27568-cases.sh addon-missing-module-used class-in-app # some cases
scripts/27568-cases.sh -v addon-missing-module-used           # also show the Maven output while it runs
```

Set `MVN` for another Maven, and `MAVEN_ARGS` (Maven 3.9 or later) for more
flags, for example a private local repository
(`MAVEN_ARGS="-Dmaven.repo.local=/tmp/m2 -Dmaven.repo.local.tail=$HOME/.m2"`).
The output of each case is in `target/cases/<case>.log`; the script prints
the path after each case. The development
mode cases start the application on port 8080, which must be free. The
script installs the add-on with `clean` for each case, and installs it again
without profiles at the end.

2026-12-01, PR vaadin/flow#27568 7bfe375fed: 17 of 17 pass. The same on
PR vaadin/flow#27493 3a42700f96, which has #27568 from `main`.

The results below are from before #27568. Then U0, U6 and U8 were in the
`missing-module` profile too, and `MissingModuleIT` checked every row in the
browser (removed with #27568, as the build stops).

### Results (2026-11-28, main nightly 25.5-20261128.033951, before #27424)

This is the Flow nightly snapshot from vaadin-prereleases, which has
#27457 (`@JsDefinitionImport`) and not #27424. (The first version of this
section said 9197eb4636. That was wrong: a shell variable with two Maven
flags was passed as one argument, so Maven used a new local repository and
took the nightly.) All cases fail, as expected:

- Production build: Vite stops the build.
  ```
  [UNLOADABLE_DEPENDENCY] Could not load src/main/frontend/acme-does-not-exist.js
   680 │   const $modules = await Promise.all([import("Frontend/acme-does-not-exist.js")]);
  ```
  The same for `acme-page-missing.js` and `acme-child-missing.js`. The
  messages do not name the Java interface. U6 is not in this list: Rolldown
  reports the files it can not load first. Built alone, U6 stops the build
  too: `Rolldown failed to resolve import "acme-not-installed-package" from
  ".../generated/vaadin-js-definitions.js"`.
- Development mode: the application starts, but the dev bundle build fails
  with the same Vite errors, and every page shows `The Vite dev server
  failed to start: ...`. `MissingModuleIT#u*`: 8 of 8 fail (time-outs), U0
  too. So one definition with a wrong path stops every view of the
  application, also the ones that use no definition.

### Results (2026-11-28, PR vaadin/flow#27491 d4a309eb16)

- `mvn clean -Pit,missing-module verify -pl app`: `MissingModuleIT` 11 of
  11. The whole run: 68 tests, 1 failure (I13, on purpose), 2 skipped. The
  build logs one `ERROR` for each method that is left out, for example
  `Leaving the JavaScript of ...MissingModuleView$MissingModuleJs.show out
  of the bundle, so calling it fails: the module './acme-does-not-exist.js'
  that ...MissingModuleJs imports with @JsDefinitionImport can not be found,
  as no file ...`. Each line is logged twice, because the bundle check and
  the generation both render the file. A call throws
  `java.lang.IllegalStateException: Cannot call ...MissingModuleJs.show: the
  frontend build could not find the module './acme-does-not-exist.js' ...`.
- A second build with nothing changed logs `A production mode bundle build
  is not needed`. After `acme-does-not-exist.js` is added, the next build
  logs `Detected JavaScript that the bundle does not carry, declared by:
  ...MissingModuleJs` and runs Vite. The module is then in its own chunk,
  and the stats list only the other three modules.
- Development mode: `MissingModuleIT#u*` 8 of 8; the dev bundle builds.
- An npm package that is installed but not declared is left out too. A
  definition with `@JsDefinitionImport(from = "@lit/reactive-element")`
  (installed as a dependency of `lit`, not declared) logs `... the npm
  package '@lit/reactive-element' is not a dependency of the project`.
  Before the PR it worked through hoisting. (Checked with a temporary
  view, not in this branch.)

`MissingModuleIT` first used `Pattern.quote`. Playwright runs the pattern as
a JavaScript regular expression, which has no `\Q...\E`, so the test failed
on correct messages. Now it escapes the module by hand.

### Results (2026-11-30, PR vaadin/flow#27491 0ef5e484cc)

0ef5e484cc fixes the four comments of the review
(https://github.com/vaadin/flow/pull/27491#pullrequestreview-6108165232).
With it, U6 changed to the installed package and the package that is not
installed moved to the `missing-package` profile.

- `mvn clean -Pit,missing-module verify -pl app`: `MissingModuleIT` 11 of
  11 (U6 gives `value function`). The whole run: 68 tests, 1 failure (I13,
  on purpose), 2 skipped.
- The build logs one `ERROR` for each interface and module, once, naming
  the methods: `Leaving the JavaScript of the methods call, focus, show of
  ...MissingModuleView$MissingModuleJs out of the bundle, so calling them
  fails: the module './acme-does-not-exist.js' ...`. Three lines in all.
  Nothing is logged at INFO or above for U6.
- Development mode: `MissingModuleIT#u*` 8 of 8; the dev bundle builds.
  Only calls of interfaces with `@JsDefinitionImport` look at the ids file
  now.
- `-Pmissing-package`: Vite stops the build with `Rolldown failed to
  resolve import "acme-not-installed-package" from
  ".../generated/vaadin-js-definitions.js"`, then the plugin logs `To
  diagnose the issue, please re-run Maven with the -X option`. With `-X`,
  one line names the interface: `[DEBUG] The module
  'acme-not-installed-package' that ...MissingPackageJs imports with
  @JsDefinitionImport for the method call of ...MissingPackageJs names the
  npm package 'acme-not-installed-package', which is not a dependency of
  the project. Keeping the JavaScript, ...`. Showing such lines when the
  build fails is vaadin/flow#27505.

### Results (2026-11-30, PR vaadin/flow#27491 f800d5ad47)

The ERROR output of the build, after two comments on the PR: lines logged
twice (https://github.com/vaadin/flow/pull/27491#issuecomment-7275114761)
and one entry for each kind of message, with clearer text for a misplaced
import (https://github.com/vaadin/flow/pull/27491#issuecomment-7275746915,
https://github.com/vaadin/flow/pull/27491#issuecomment-7275822449).
`-Pmissing-module` builds all the cases of the branch, so it also has the
definitions that are wrong on purpose (#27423/#27457 in `AppImports`,
#27441 in `shorthand`).

- 0ef5e484cc: 21 `ERROR` lines, 12 different ones. The 9 lines of the
  wrong definitions and of `ImportOnClass` came twice, once from the bundle
  check (`BundleValidationUtil.jsDefinitionsChanged`) and once from the
  task. Main does the same.
- 86eaa576f6: 12 `ERROR` lines, each once.
- f800d5ad47: 2 `ERROR` entries:

  ```
  [ERROR] Leaving the JavaScript of these definitions out of the bundle, so calling them fails:
   - org.vaadin.example.imports.AppImports$ArgumentNameJs: declares '$0' in @JsDefinitionImport(from = "./app-format.js"), ...
   - ... (the other AppImports cases)
   - org.vaadin.example.missingmodule.MissingModuleView$ChildMissingJs (method childCall): the module './acme-child-missing.js' that it imports with @JsDefinitionImport can not be found, as ...
   - org.vaadin.example.missingmodule.MissingModuleView$MissingModuleJs (methods call, focus, show): the module './acme-does-not-exist.js' ...
   - org.vaadin.example.missingmodule.MissingModuleView$PageMissingJs (method shout): the module './acme-page-missing.js' ...
   - org.vaadin.example.shorthand.MixedInJs: declares no JavaScript to run for blur. ...
   - org.vaadin.example.shorthand.ShorthandSnippetsJs: declares no JavaScript to run for focus. ...
  [ERROR] Ignoring @JsDefinitionImport on this class, as the annotation works only on interfaces. Put it on the interface whose methods use the imported names: a definition that extends JsInvokers, or an interface it extends.
   - org.vaadin.example.imports.AppImports$ImportOnClass
  ```

  11 items, sorted by class name. The ITs were not run again: the change is
  only in what is logged.

## Module definitions (`JsModuleInvokers`, vaadin/flow#27425)

vaadin/flow#27425 adds `JsModuleInvokers` and `Page.executeModuleJs`: a
definition calls the exports of one module, with the module as `this`. The
module must load with the route, like a `@JsModule`, so a call does not wait
for `import()` and runs before the calls that follow it in the same round
trip. Grid needs that: it sends `initLazy` and then calls that use
`this.$connector`. The work is in two stacked PRs: vaadin/flow#27492 (API
and rules) and vaadin/flow#27493 (route loading). The build imports the
module in the chunk of each route that reaches the definition and registers
it in `window.Vaadin.Flow.jsDefinitionModules`. The generated function takes
it from there. When it is not there, the function loads it with `import()`
and warns once in the browser.

Only Flow with these PRs has the API, so the cases are in the profile
`module-invokers`, in their own source folder (`app/src/module-invokers`,
`addon/src/module-invokers`). The profile can be combined with one that sets
`extra.cases`. The views are `/module-calls` (`ModuleCallsView`, all rows),
`/module-other` (`ModuleOtherView`) and `/module-start` (`ModuleStartView`).
The menu on the left shows them only when the profile is on.

How the order is seen: `initLazy` (in each test module) adds `init` to
`data-order` of the box and sets `$connector`. The call after it adds
`after:ready`, or `after:missing` when it runs first. Each test also checks
that the call did not load the module itself (no fallback warning), so a
test fails if the registry was not used, even when the call works.

| Row | Case | Expected |
| --- | --- | --- |
| M1 | on attach: `AppModuleJs.initLazy(box)` (`./app-module.js`), then a call on the box | `init after:ready`; the registry has `Frontend/app-module.js`, not the module of `/module-other` |
| M2 | M1, M5, M11 when `/module-start` navigates to the view with the router | the same |
| M3 | two round trips: `initLazy`, then the call after it | `init after:ready` |
| M4 | a click attaches a new box and makes both calls (I13 with a module definition) | `init after:ready` |
| M5 | add-on `ModuleBox`: `acme-module.js` in the jar, both calls in `onAttach` | `init after:ready`; key `Frontend/generated/jar-resources/acme-module.js` |
| M6 | npm package `lit` as `this`: `this.render(this.html...)`, then a check on the box | `rendered` |
| M7 | `@JsExpression("return this.format($0)")`, `PendingJavaScriptResult` | `value <seven>` |
| M8 | the import without names plus `defaultExport` of `./app-format.js` | `value {<eight>}`, no fallback |
| M9 | `@JsModule` and `@JsDefinitionImport` of `./app-module-side.js` on one definition | `init after:ready`, module evaluated once |
| M10 | `./app-module-shared.js` reached from two views: increment, router to `/module-other`, increment | `1`, then `2`; evaluated once |
| M11 | sub-interface that only inherits `AppModuleJs` | `init after:ready` |
| M12 | `./app-module-query.js?v=2` | `init after:ready` (registry key with the query) |
| M13 | `./app-module-noext` (no extension), in a click | `init after:ready`. **Fails, see below** |
| M14 | in a click: a call on the box, then `initLazy`, then a call on the box | records the order the server sends, see below |
| M15 | as M14, with `AppModuleOptionalJs.initLazy(@OptionalElement Element)` (25.4.0-rc4) | `init before:ready after:ready`: not held for the element, sent before the element calls |
| F1 | `ModuleOtherView.OtherOnlyJs`, called from `/module-calls` through reflection | first call late (`after:missing init`), one warning that names `app-module-other.js` and no Java class; later calls in order. After `/module-other` was shown: in order, no warning |
| F2 | `UnreachedModuleJs`, no route reaches it, called through reflection | production: not in the bundle, `after:missing`, the server logs the #27078 error naming `UnreachedModuleJs`. Development: works |
| R1 | only a named import | refused |
| R2 | two imports without names | refused |
| R3 | extends `JsModuleInvokers` and `JsInvokers` | refused |
| R4 | sub-interface of `AppModuleJs` that declares its own method, without an import | refused (no import without names) |
| R5 | extends `JsModuleInvokers` and `JsSnippets` | refused |
| R6 | method for an export the module does not have | the call is sent; `TypeError: this.notExported is not a function` in the browser |
| R7 | no `@JsDefinition` | refused |

`Element.executeJs(...)` with a module definition does not compile, so it
is not a row. `ModuleCallsIT` also checks, in production mode only, that the
bundle registers modules (`jsDefinitionModules`) and does not have
`app-module-unreached`.

The profile `module-missing` adds `/module-missing` (`ModuleMissingView`,
row U9): a reached module definition whose module does not exist. Since
vaadin/flow#27568 the build stops before Vite and names
`ModuleMissingView$MissingModuleJs (method initLazy)` and the module, so
there is no IT. Before, `ModuleMissingIT` checked that the chunk did not
import the module statically and that the call threw on the server; it was
removed with #27568.

```
rm -rf app/src/main/bundles
mvn install -DskipTests -Pmodule-invokers -pl addon
mvn clean -Pit,module-invokers verify -pl app -Dit.test=ModuleCallsIT
mvn clean -Pmodule-missing package -DskipTests -pl app
```

Development mode (with this app it uses a dev bundle, not the Vite server):

```
rm -rf app/src/main/bundles
mvn clean spring-boot:run -Pmodule-invokers -pl app
mvn -Pit,module-invokers failsafe:integration-test -pl app -Dit.test=ModuleCallsIT -Dit.devMode=true
```

### Results (2026-11-28, vaadin/flow#27493 73da7a8d1f)

- Production: `ModuleCallsIT` 27 of 28. Only M13 fails. The registry on
  `/module-calls` has `Frontend/generated/jar-resources/acme-module.js`,
  `Frontend/app-module.js`, `lit`, `Frontend/app-format.js`,
  `Frontend/app-module-query.js?v=2`, `Frontend/app-module-shared.js`,
  `Frontend/app-module-side.js`. The build logs one `ERROR` for each refused
  definition (R1-R5), and they are left out of the bundle. A call of them is
  refused on the server.
- Development mode: 23 pass, 4 skipped (production only), M13 fails the same
  way. The dev bundle check detects the new definitions and rebuilds the
  bundle. The registry has every module, also those of `/module-other` and
  of `UnreachedModuleJs`, so F2 works.
- Control run on the base of the PR (vaadin/flow#27492 8a7fe1f5a0, no route
  loading): 15 of 28 fail. These are the order rows on attach and in one
  click (M1, M2, M4, M5, M6, M9, M11, M12, M14), F1 and the bundle check.
  M3 passes there, since the module is loaded by the second click. So the
  ITs find a missing registration.
- U9 (`module-missing`): the chunk has no static import of the module, but
  the production build still stops in Vite, on the `import()` of the
  fallback in `vaadin-js-definitions.js`:
  `[UNLOADABLE_DEPENDENCY] Could not load src/main/frontend/acme-module-does-not-exist.js`.
  That is vaadin/flow#27424 (PR vaadin/flow#27491). Not yet run with both
  PRs.

**Finding 1: a module path without the extension is never registered
(M13).** The chunk writer checks that the file exists with
`importedFileExists(stripQuery(from))`. For `./app-module-noext` no such
file exists, only `app-module-noext.js`, so it writes no registration and
logs only at debug level. Vite resolves the `import()` in the generated
function, so the call works, but it runs late and warns
`Loading Frontend/app-module-noext for a call, since no view shown so far
loaded it.` on every page load. This is the "both sides must resolve the
path the same way" risk named on the issue. `@JsDefinitionImport` accepts a
path without the extension (`rebuild-no-extension` profile).

**Finding 2: an element call made before a module call runs after it
(M14).** *Fixed in 25.4.0-rc4 by vaadin/flow#27810, see the rc4 results
 below.* `Element.executeJs` queues its call when the response is written
(`beforeClientResponse`), `Page.executeModuleJs` queues at once. So in one
round trip, `record("before")`, `initLazy`, `record("after")` gives
`init before:ready after:ready`. `Page.executeJs` does the same today, so
this is not new, but `JsModuleInvokers` says that calls run "in the order of
the calls". Code that resets an element and then calls `initLazy` loses the
`initLazy` work. F1 first had such a reset in the view. Now the IT resets
the box between clicks.

### Results (2026-12-01, vaadin/flow#27493 3a42700f96)

The PR now has `main` with vaadin/flow#27568 merged in, so a missing `./`
module stops the build.

- Production: `ModuleCallsIT` 28 of 28. M13 passes now: the chunk registers
  `Frontend/app-module-noext` (fix 3a42700f96). The chunks register
  `Frontend/app-format.js`, `Frontend/app-module.js`,
  `Frontend/app-module-noext`, `Frontend/app-module-other.js`,
  `Frontend/app-module-query.js?v=2`, `Frontend/app-module-shared.js`,
  `Frontend/app-module-side.js`,
  `Frontend/generated/jar-resources/acme-module.js` and `lit`. The build
  logs one `ERROR` that lists the refused definitions (R1-R5 and the refused
  import cases), and F2 logs the #27078 error for `UnreachedModuleJs`, as
  before.
- Development mode: 24 pass, 4 skipped (production only), no failures.
- U9 (`module-missing`): the build stops before Vite with
  `Can not find the module that this JavaScript definition imports:` and
  `ModuleMissingView$MissingModuleJs (method initLazy): the module
  './acme-module-does-not-exist.js' that it imports with @JsDefinitionImport
  can not be found`. Before #27568 it stopped in Vite, without the Java
  name.
- `scripts/27568-cases.sh` (see above): 17 of 17 pass.

Production without `optimizeBundle` (`-Dvaadin.devmode.optimizeBundle=false`
on every `app` build), where the build looks at the whole class path:

- `ModuleCallsIT`: 23 of 28 pass, all the order rows among them. There are
  no route chunks: `generated-flow-imports.js` registers every module when
  the application starts, also `Frontend/app-module-other.js` and
  `Frontend/app-module-unreached.js`. So the 5 tests that expect
  reachability fail, as expected:
  - `m1_moduleOfAnotherViewIsNotLoaded`: the module of `/module-other` is
    registered.
  - `f1_...`, `f2_definitionNoRouteReaches`: the call runs in order
    (`init after:ready`) instead of late (`after:missing`).
  - `f2_serverLogNamesTheDefinition`: `UnreachedModuleJs` is in the bundle,
    so the #27078 error is not logged.
  - `build_registersReachedModulesOnly`: `app-module-unreached` is in the
    bundle.
- C1 (`-Pimport-on-class`), C2 (add-on installed with `-Pimport-on-class`)
  and J1 (add-on installed with `-Pmissing-jar-module`): the build stops,
  as in development mode, with the same messages as C3, C4 and J2.

Not covered yet: hotswap of a module file (Vite HMR) and of a definition
(dev loop), and a dev bundle rebuild after a definition is added to a
running project.

### Results (2026-12-09, vaadin/flow#27821 17fb1d7d67 and vaadin/flow#27814 9c7ab7ec26)

Two alternatives to the route loading of #27493. Both fix the order of calls
for every import, also the named imports of `JsInvokers` definitions:

- **#27821** puts every module of `@JsDefinitionImport` into the chunks of
  the views that reach the definition, as for a `@JsModule`. A call whose
  module is not loaded fails, and the browser names the module.
- **#27814** writes a loader for each module. Before the client handles a
  message, it loads the modules that the calls of the message need, and holds
  the message until they have loaded.

Both PRs are on `main` de136ef4cd. Flow from each PR was installed in its own
private local repository (`MAVEN_ARGS` with `maven.repo.local.tail`), and the
size of `flow-server` in the app jar was checked against it. The add-on was
installed with `-Pmodule-invokers`.

| Run | #27821 | #27814 |
| --- | --- | --- |
| `-Pit,module-invokers` (85 tests) | 80 pass, 2 skipped, 3 fail | 82 pass, 2 skipped, 1 fails |
| `-Pit,uses-fix,module-invokers` (85 tests) | 4 fail | 1 fails |
| `-Pit,unreached-missing,module-invokers` (89 tests) | 3 fail | 1 fails |
| I13, order of calls with a named import | passes: `init after-init:ready` | passes |
| `ModuleCallsIT` + `ImportIT` without `optimizeBundle` | 8 fail | 6 fail |
| Development mode, `ModuleCallsIT` | 24 pass, 4 skipped | 24 pass, 4 skipped |
| `scripts/27568-cases.sh` | 17 of 17 | 17 of 17 |
| `-Pmodule-missing`, `-Pmissing-module` | the build stops before Vite, naming the interface | the same |
| `-Pmissing-package` | Vite stops: `Rolldown failed to resolve import "acme-not-installed-package"` | the same |

Every failure is a test that expects the behaviour of #27493, which each PR
changes on purpose:

- **F1** (`f1_moduleOfAnotherView_loadedByTheCallOnceWithAWarning`): the
  module of `OtherOnlyJs` is not in the chunk of `/module-calls`. The test
  expects a late call and one warning (`after:missing init`).
  - #27821: the call fails. The page throws `Frontend/app-module-other.js is
    not loaded, since no view shown so far loaded it. A module is loaded with
    the views that reach the @JsDefinition that imports it, as a @JsModule
    is.`, and the box shows `after:missing`.
  - #27814: the call runs in order, `init after:ready`, with no warning.
- **`ImportIT.modulesLoadOnFirstCallAndOnce`** and
  **`bundleCarriesOnlyReachedImports`** (#27821 only): named imports now load
  with the view (`acme-format.js` is loaded before the first call), and
  `vaadin-js-definitions.js` has no `import()` of the modules.
- **`ImportIT.missingImportingDefinition` with `uses-fix`** (#27821 only):
  `@Uses(ReflectedImportJs.class)` is on `UsesFixView`, a route of its own.
  So `acme-reflected-import.js` is only in the chunk of `/uses-fix`, and a
  call on `/missing-import` opened directly fails (`... is not loaded, since
  no view shown so far loaded it ...`) until the router has shown
  `/uses-fix`. After that, the call works. A `@JsModule` behaves the same:
  in an optimized bundle a component class has no chunk of its own
  (`UIInternals.triggerChunkLoading` loads the chunks of routes), so its
  module is loaded with the routes that reach it. So this is the rule of the
  PR, not a bug. The Javadoc of `JsDefinitionImport` says "name it in `@Uses`
  on a class that a view reaches"; "on the view that makes the call, or on a
  class it reaches" would be more exact. The server logs nothing: the
  function is in the bundle, so #27078 sees no problem.
- **Without `optimizeBundle`** every definition and module is in the bundle,
  so the tests that check what is left out fail
  (`m1_moduleOfAnotherViewIsNotLoaded`, `f2_*`,
  `build_registersReachedModulesOnly`, `bundleCarriesOnlyReachedImports`,
  `missingImportingDefinition`), as on #27493. Every call runs in order on
  both PRs.

The hotswap cases of both PRs (J1, J3, J4, M3) are in the README of
`repro/js-definition-hierarchy-hotswap`.

#### Comparison

| | #27821 (modules in the view chunks) | #27814 (client loads modules before the message) |
| --- | --- | --- |
| Order of calls | fixed | fixed |
| Call when no view shown so far reaches the definition | fails; the browser names the module; the server is not told | works, in order |
| Definition reached only by reflection | needs `@Uses` on the calling view or a class it reaches, as for `@JsModule` | needs `@Uses` only to be in the bundle (#27078); any class |
| Hotswap that adds a module, without a restart (hot deploy) | fails with a clear `WARN` and a browser error until a restart | works |
| Hotswap with the dev bundle | a restart is needed | the same |
| When the top-level code of a module runs | with the view (at startup in development mode) | for the first response that calls it; that response waits for the load |
| Client (`flow-client`) changes | none | `MessageHandler` holds the message; a module that failed to load stays failed until the page is reloaded |

Both PRs work, with no regressions. #27814 runs every call in order, also
the late ones, and puts no new rule on the developer. Its cost is a client
change and a wait for the first response that needs a module. #27821 needs no
client change and gives imports the rules of `@JsModule`.

Not covered: #27814 with a module that fails to load (held message, error
through the result of the call, no new load until a reload), and a component
with a `@JsModule` and `@Uses` on another route (checked in the code only).

## Imports in snippets (`JsSnippets` with `@JsDefinitionImport`, vaadin/flow#27853)

Until #27853, `@JsDefinitionImport` was refused on a `JsSnippets` interface
(row X1 above). The reason (vaadin/flow#27457): the generated function loaded
a module with an `async` `import()`. A snippet function must give its value
at once, so it could not wait for the module. Since #27821, every module of
`@JsDefinitionImport` is in the chunks of the views that reach the
definition, and a function takes it from a registry without waiting. #27853
uses this registry for snippets too. The snippet takes its modules when the
browser gets the snippet, not when its function is called.

Add-on: `SnippetImportJs` imports from the same jar modules as `ImportBoxJs`
(`acme-format.js` as `format` and `upper`, `acme-label.js` as the namespace
`labels`). `UnusedDefinition.UnusedSnippetImportJs` imports
`acme-unused-snippet-import.js`. No route reaches it.

`SnippetImportView` (`/snippet-imports`), package
`org.vaadin.example.snippetimports`. A `StatusJs` call (no imports) gets the
snippet as a `JsFunction` and calls it:

| Row | Case | Expected |
| --- | --- | --- |
| N1 | `JsFunction`: default and named export, a capture `$0` and a parameter | `[ONE TWO]` |
| N2 | `JsFunction`: namespace, default export through it | `label: two label-1 label-default` |
| N3 | `DomEventData` that uses an import (click the box) | the server gets `[click:x]` |
| N4 | `DomEventFilter` that uses an import | a click with `data-mode="off"` is not sent, with `on` it is |
| N5 | the function keeps `this` and `arguments` of its caller (`$0.call(this, 'five', 'extra')`) | `n5-box 2 [five]` |
| N6 | a local `const upper` in the snippet, which has an import `upper` | `local:[six]` (valid: the snippet is the body of an inner function) |
| N7 | `AppSnippetJs` (application) extends `SnippetImportJs` and imports another `format` from `app-format.js` | inherited method `[SEVEN X]`, own method `{seven}` |
| N8 | npm package (`lit`, `html` and `render`) | `<i class="lit">eight</i>` is rendered |
| N9 | an invoker and a snippet import `app-counter.js` | the snippet sees `count 2` after two `increment()` calls: one module instance, loaded once |
| N10 | `exports = "notExported"`, which the module does not have | the call fails in the browser: `TypeError: t is not a function` (a minified name, as for I12) |
| N11 | snippet used when the view is attached, opened directly and through the router | `ATTACH NOW!` |
| Y1 | `@JsFunctionParameterNames("shout")` and an import `shout` | refused in Java |
| Y2 | `DomEventData` (parameters `event`, `element`) with an import `element` | refused in Java |
| Y3 | import that names nothing | refused in Java |
| Y4 | import on a sub-interface that declares no method | refused in Java |

`SnippetMissingModuleView` (`/snippet-missing-module`) uses the snippets of
`OtherRouteSnippetJs` by reflection (`Class.forName`). Only
`SnippetOtherView` (`/snippet-other`) reaches that interface, so its module
`app-snippet-other.js` is only in the chunk of `/snippet-other`. This is the
`MissingImportView` case of #27821, for snippets:

| Row | Case | Expected when opened directly | After `/snippet-other` through the router |
| --- | --- | --- | --- |
| M1 | `JsFunction` given to a call | the call fails: `Frontend/app-snippet-other.js is not loaded, since no view shown so far loaded it. ...` | `mark:one` |
| M2 | `DomEventData` | the event is sent with `null` | `mark:click` |
| M3 | `DomEventFilter` | the event is not sent | the event is sent |

`SnippetImportIT` checks each row, that the modules load with the view and
once, that no CSP violation is logged, and what the bundle has. Production,
strict CSP:

```
rm -rf app/src/main/bundles
mvn install -DskipTests -pl addon
mvn clean -Pit verify -pl app
```

Development mode (dev bundle):

```
rm -rf app/src/main/bundles
mvn clean spring-boot:run -pl app
mvn -Pit failsafe:integration-test -pl app -Dit.test=SnippetImportIT -Dit.devMode=true
```

The `snippet-missing-file` profile adds `SnippetMissingFileView`. It reaches
a snippet that imports `./app-snippet-does-not-exist.js`:

```
rm -rf app/src/main/bundles
mvn clean -Psnippet-missing-file package -DskipTests -pl app
```

### Results (2026-12-10, vaadin/flow#27853 aae6b2a35e on main 2d4f946fb5)

- Production, `-Pit`: 79 tests, 2 fail, 3 skipped. `SnippetImportIT` 21 of
  21 (1 skipped: development mode only). The 2 failures are
  `ImportIT.bundleCarriesOnlyReachedImports` and
  `modulesLoadOnFirstCallAndOnce`. They expect the `import()` of #27457 and
  fail on purpose since #27821. The other ITs pass. X1 is now accepted, and
  `ImportIT.x1` expects that.
- The bundle has `app-snippet-other.js`. It does not have
  `UnusedSnippetImportJs` or `acme-unused-snippet-import.js`.
- Y1-Y4 messages:
  - Y1: `... ParameterHidesImportJs has echo called with shout, which
    @JsDefinitionImport also declares. The parameter would hide the import,
    so give one of them another name, or import the module as a namespace`
  - Y2: the same message for `shouted called with element`
  - Y3: `... NoNamesSnippetJs has @JsDefinitionImport(from =
    "./app-format.js") with no names to import. ...`
  - Y4: `... ImportOnEmptySnippetJs is annotated with @JsDefinitionImport
    but declares no method of its own. ...`
- `-Psnippet-missing-file`: the build stops before Vite: `Can not find the
  module that this JavaScript definition imports: -
  org.vaadin.example.snippetmissingfile.SnippetMissingFileView$MissingFileSnippetJs
  (method call): the module './app-snippet-does-not-exist.js' that it
  imports with @JsDefinitionImport can not be found, ...`
- Development mode (dev bundle): `SnippetImportIT` 19 of 19, 3 skipped
  (production only). Every module is registered at startup, so M1-M3 work
  at once, before `/snippet-other` is shown.

#### Findings

1. **In production mode, a module that is not loaded leaves no trace for
   event data and filters.** The client logs the error with its `Console`,
   which writes nothing in production mode unless
   `localStorage['vaadin.browserLog']` is `'true'`. M1 still reports the
   error through the error handler of the call. M2 sends `null`, and M3
   drops the event, with nothing in the browser console and nothing on the
   server. A missing module is not reported to the server, so the #27078
   check does not see it: the function is in the bundle. With
   `vaadin.browserLog` the console has the message once per decode or event
   (`m_moduleOfAnotherRouteWithBrowserLog`). For a filter, this means an
   event is lost without any message. (Not checked: whether a `JsInvokers`
   call without an error handler is just as silent on #27821.)
2. **The error names the module, not the snippet.** The message is the one
   for calls (`Frontend/app-snippet-other.js is not loaded, since no view
   shown so far loaded it. ...`). It does not say which interface or method
   needed the module.
3. **The rule is the rule of #27821.** A snippet that the build sees only on
   another route works only after the router has shown that route (M1-M3).
   In development mode every module is registered at startup, so the same
   code works there and fails in production. This is the same as for calls
   and `@JsModule`, which was accepted for #27821.

Not covered: hotswap and the dev loop (for calls, #27821 needs a restart
when a definition gets a new module; see the README of
`repro/js-definition-hierarchy-hotswap`), native image, and embedded web
components.

## Definitions the bundle lacks (vaadin/flow#27884)

vaadin/flow#27884: a `@JsDefinition` without `@JsDefinitionImport` should
work even when the bundle does not have its JavaScript. With CSP mode `off`
the call is then sent as a string, the way `executeJs(String)` sends one.
With `warn` and `strict` the bundle stays required (Legioth on the issue:
`warn` behaves like `strict`). Snippets, `@DomEvent` filters and
`@EventData` values have string counterparts, so they should fall back in
the same way. The first PR, vaadin/flow#27885, covers only calls
(`JsInvokers`). Snippets come in a later PR. These cases exist only on
`repro/csp-all`, not on `repro/js-definition-reachability-fallbacks`.

The definitions are in the add-on package `com.acme.addon.unbundled`. The
view `/string-fallback` (`StringFallbackView`) gets to them only through
`UnbundledCases`, which it loads by its name. So no route reaches them, and
the production build leaves them out of the bundle, as for `ReflectedJs`
above. The `uses-fix` profile names them with `@Uses`, and then the bundle
has them. Each row of the view has a target, a Run button and a result.

To check a Flow version by hand, open `/string-fallback` and press Run on
each row. The line below the title says which of the eight setups of the
page runs now. Each row says what Run does, links the issue, and says what
to expect in that setup; some rows also say what to check outside the page
(server log, browser console). After Run, the row shows a verdict: green
(PASS) when the box and the result show the expected text, red (FAIL) when
they still do not two seconds after Run or a key press. Rows that need a
key say which one. The expectations are those of the design of #27884
(vaadin/flow#28104 and later), so older Flow versions show red rows. They
are in `CaseSpec`, next to the cases; `StringFallbackIT` checks the same
things on its own, so keep both in step. With `uses-fix`, open `/uses-fix`
first and go to the page through the menu: the modules of N1 load only with
that view (#27821).

The "? Help for this page" button at the top of the menu opens a help
dialog: how the application runs, the groups of cases in a few sentences,
and the eight setups that together cover every expectation, with the
commands to build and start each one (`Scenarios`).

Every view of the menu, the module views and `/uses-fix` have such a help:
they implement `PageHelp`, and the texts are in `Helps`, `ModuleHelp` (in
`app/src/module-invokers`) and `Scenarios`. The dialog marks the setup that
runs now; `uses-fix` counts only for the views that have a setup with it.
The help also says which IT checks the view, and which of its tests expect
another Flow version. Views without a help show only how the application
runs.

`StringFallbackIT` checks each case. It also reads the UIDL responses, to
see whether the JavaScript itself was sent, and the server log, for the
error "declares JavaScript that was not included when creating the
production bundle".

### Cases

Calls that can run without the bundle (`UnbundledJs`, unless noted):

| Case | What | Expected with `off` |
|---|---|---|
| S1 | `@JsExpression` with a string argument with quotes, `</script>`, `${x}` | works, the argument arrives as data |
| S2 | no arguments | works |
| S3 | varargs, with values and with no values | works |
| S4, S4b | `JavaScriptResult<Integer>`, `JavaScriptResult<record>` | the result reaches the server |
| S5 | `await` in the expression | the result reaches the server |
| S6 | the expression throws | the error handler gets the message |
| S7 | method without `@JsExpression` (`prepend`) | works |
| S8 | `Element` argument, and `null` | works |
| S9 | `Page.executeJs(Class)` (`UnbundledPageJs`): what is `this` | `null`, the same as for the bundled function |
| S10 | trailing `//` comment in the expression | works |
| S11 | two calls in one round trip, then again | works, counts 2 then 4 |
| S12 | `UnbundledChildJs` extends the bundled `BundledParentJs` | works; the inherited method uses the bundled function, only the new one is sent as a string |
| S13 | `UnbundledTwinJs`: the same JavaScript as the bundled `BundledTwinJs` | uses the bundled function, in every CSP mode, and nothing is logged |
| S15 | `import()` of an absolute URL (`UnbundledUrlImportJs`), and S15b the same with `/* @vite-ignore */` | works |
| S16 | `import()` of a `./` path | fails in the browser, as #27885 documents (only the build resolves such a path) |

Definitions that always need the bundle (the call fails and the error is
logged, also with `off`):

| Case | What |
|---|---|
| N1 | `@JsDefinitionImport` (`UnbundledImportJs`) |
| N2 | no import itself, but extends N1 (`UnbundledImportChildJs`); a plain method of it fails too |
| N3 | one method with the internal `@JsWithExecutionContext` (`UnbundledContextJs`); a plain method of it fails too |
| R1 | `@JsExpression(requiresBundle = true)` (`UnbundledRequiresBundleJs`, vaadin/flow#27889). Only in the add-on and app profile `requires-bundle`, as only Flow with that change has the attribute. Not with `uses-fix` |

Snippets (`UnbundledSnippets`, not in #27885; expected with `off`: works,
and nothing is logged):

| Case | What |
|---|---|
| SN1 | `DomEventFilter` snippet with `setFilterExpression` |
| SN2 | `DomEventData` snippet with `addEventData` |
| SN3 | `JsFunction` snippet passed to the bundled `BundledCallerJs` |
| SN4 | `JsFunction` snippet passed to an unbundled call |
| SN5 | `JsFunction` snippet with `Element.addJsInitializer` |
| SN6 | `@DomEvent` filter and `@EventData` (SN7) of an event class that no route reaches (`UnbundledKeyEvent`) |
| SN8 | `JsSnippets.of` in a static field (`StaticSnippetHolder`), the pattern of the `DomEventData` Javadoc. The class is first initialized during a request. Run twice |
| SN9 | The same (`StaticSnippetHolderOutsideRequest`), but the class is first initialized in a thread with no current `VaadinService` |
| SN10 | variadic `JsFunction` snippet (`joined(String, String...)`), with values and with none, passed to `BundledCallerJs` (vaadin/flow#28104) |
| SN10c | the same with the form `[$0, ...$1].join(separator)`: the rest parameter spread into a new array, as in the root app's `SnippetView`. With values and with none (rows `sn10c`, `sn10d`) (vaadin/flow#28104) |
| SN11 | `this` of a `JsFunction` snippet called as a plain function: `undefined`, as in the bundled module (vaadin/flow#28104) |

Snippets whose JavaScript does not compile (`UnbundledBrokenSnippets`,
vaadin/flow#28104). `uses-fix` does not name them, because a syntax error in
the bundle stops the build, so they are never in the bundle. Like S15 they
work exactly when the CSP mode is `off`, and with `warn` and `strict` they
throw on the server.

| Case | What | Expected with `off` |
|---|---|---|
| SN12 | listener with a `DomEventData` that does not compile, then a valid one | the event is still sent: `SN12:null/SN2:k:ok`; the browser console has "Could not compile the JavaScript of a snippet"; the server logs nothing |
| SN13a | `JsFunction` that does not compile, given to a call that does not call it | the call works: decoding does not throw |
| SN13b | the same, called | calling it throws the compile error, which the call catches |

**The profile `prod-only`.** S15, SN12 and SN13 are only in the profile
`prod-only` (add-on and app), which the five default runs of
`scripts/27884-cases.sh` use. Development mode puts every definition into
the generated file, also the ones that no route reaches. There Vite can not
resolve the URL of S15 (`[UNRESOLVED_IMPORT] Could not resolve
'/acme/unbundled-probe.js'`) and fails on the syntax errors of SN12 and SN13
(`Failed to parse code ... "Unexpected token"`). So without the profile the
application starts in development mode (`mvn spring-boot:run -pl app`), and
`StringFallbackIT` skips these cases. S15b has `/* @vite-ignore */`, which
Vite accepts, so it stays in the default build.

With `warn` and `strict` every call and snippet that the bundle lacks
fails, and no JavaScript is sent. Since vaadin/flow#27885 eae0306412 it
fails on the server with an `IllegalStateException` that names the
definition, and the view shows it as the result. For invokers, getting the
implementation throws (`Element.executeJs(Class)`, `Page.executeJs(Class)`).
Since 5092e69f5c, snippets throw where they are used (a JavaScript call,
`setFilterExpression`, `addEventData`, `addJsInitializer`,
`addDynamicImport`, the shortcut locator), not in `JsSnippets.of`. SN6 is not
part of #27885: `@DomEvent` and `@EventData` are still only logged. Since
vaadin/flow#28104, `addListener` throws for SN6 too, before it adds the DOM
listener, so the filter is never sent. With
`uses-fix` everything works through
the bundle, in every CSP mode, and no JavaScript is sent. S15 is the
exception: `uses-fix` does not name it, see below.

Left out:

- A `@JsStringFallback` interface that the bundle lacks: the build always
  keeps these interfaces (#27077), so this can not happen.
- A snippet with `@JsDefinitionImport`: main refuses imports for snippets in
  every case, so such a snippet does not test the fallback.
- Development mode: #27885 applies only to production mode. The check of
  the dev bundle (vaadin/flow#27889) is tested in
  [`js-definition-no-bundle`](../js-definition-no-bundle/README.md).
- A small application whose build reuses the prebuilt Vaadin production
  bundle (the case that the issue starts from): see
  [`js-definition-no-bundle`](../js-definition-no-bundle/README.md).
- S16 and an `import()` of an npm package name with vaadin/flow#27889: the
  build keeps such a method on the bundle only when a route reaches it. The
  server does not parse expressions, so when the bundle lacks it, it is
  still sent as a string with `off` and fails in the browser, as S16 shows.
  The build side is tested in `js-definition-no-bundle` (`needs-*`
  profiles).

### Steps

Install Flow with the change (see Steps at the top), then:

```
VAADIN_VERSION=25.5-SNAPSHOT scripts/27884-cases.sh
```

The script runs `StringFallbackIT` in five combinations: `off`, `warn`,
`strict`, `uses-fix-off` and `uses-fix-strict`. With vaadin/flow#27889 also
run `requires-bundle-off` and `requires-bundle-strict` (R1), which are not
in the default runs. The logs are in
`cases-27884/`. One combination by hand:

```
mvn clean install -DskipTests -Dvaadin.version=25.5-SNAPSHOT -Pprod-only[,uses-fix]
mvn -Pit,prod-only[,uses-fix] verify -pl app -Dvaadin.version=25.5-SNAPSHOT \
    -Dit.test=StringFallbackIT -Dit.csp=off
```

Delete `app/src/main/bundles` before switching profiles. The build reuses a
saved bundle that has more functions than it needs, so a bundle from
another profile can hide a missing function.

The two S15 profiles need the add-on built with `prod-only`:

```
mvn install -DskipTests -pl addon -Pprod-only -Dvaadin.version=25.5-SNAPSHOT
# Fails: Vite can not resolve the absolute URL
mvn clean package -DskipTests -pl app -Pbundled-url-import -Dvaadin.version=25.5-SNAPSHOT
# Builds, and S15b works from the bundle under strict
mvn clean package -DskipTests -pl app -Pbundled-url-import-ignored -Dvaadin.version=25.5-SNAPSHOT
```

### Results (2026-12-15, vaadin/flow#27885 ef08f69415, production mode)

| Run | Tests | Failures |
|---|---|---|
| `off` | 27 | 7: S9, SN1–SN5, snippets not reported |
| `warn` | 27 | 1: SN6 |
| `strict` | 27 | 0 |
| `uses-fix`, `off` | 27 | 0 |
| `uses-fix`, `strict` | 27 | 0 |

All calls of S1–S16 and N1–N3 behave as expected, except S9.

Findings for #27885:

1. **S9, `this` of a page call.** The bundled function is strict code
   (a module), so a page call gets `this === null`. Sent as a string, the
   wrapper is not strict code, so `apply(null)` makes `this` the `window`.
   A `"use strict";` at the start of the wrapper function would make both
   the same.
2. **S15, absolute URLs in `import()`.** The Javadoc of `@JsDefinition`
   says that a dynamic `import()` in a string must use a URL the browser
   can load, such as an absolute path. Once a route reaches such a
   definition, the production build fails:
   `[UNRESOLVED_IMPORT] Could not resolve '/acme/unbundled-probe.js' in
   src/main/frontend/generated/vaadin-js-definitions.js` (profile
   `bundled-url-import`). With `/* @vite-ignore */` before the URL the
   build passes, and the call works both from the bundle (under `strict`)
   and as a string (profile `bundled-url-import-ignored`). So the Javadoc
   could recommend `import(/* @vite-ignore */ '/path')`.

For the snippet PR:

3. **SN1–SN5** fail with `off`, as expected: the browser reports "No
   JavaScript in the bundle for …", and the server logs the error for
   `UnbundledSnippets`.
4. **SN6/SN7, `@DomEvent` filter and `@EventData`, already work with `off`
   and `warn`.** The server always sends these expressions as the keys of
   the listener settings. When the bundle lacks the function, the client
   compiles the key (#27000, #27023). A CSP without `unsafe-eval` blocks
   that, so `strict` fails, but the `warn` header is only report-only, so
   `warn` works. That differs from the decision that `warn` behaves like
   `strict`. With `off` and `warn` the server still logs the error for
   `UnbundledKeyEvent` ("so using it fails in the browser"), although the
   case works.

### Results (2026-12-15, vaadin/flow#27885 a648536def, production mode)

This head has fixes for findings 1 and 2 (fe121fc47e). The commits after it
(up to 2ce69512f4) change only Javadoc.

| Run | Tests | Failures |
|---|---|---|
| `off` | 27 | 6: SN1–SN5, snippets not reported |
| `warn` | 27 | 1: SN6 |
| `strict` | 27 | 0 |
| `uses-fix`, `off` | 27 | 0 |
| `uses-fix`, `strict` | 27 | 0 |

- **S9 passes.** The string now starts with `"use strict";` before the
  wrapper function, so a page call gets `this === null`, the same as the
  bundled function.
- **The `@JsDefinition` Javadoc** now recommends
  `import(/* @vite-ignore */ '/path')` for an absolute URL, as S15b does.
- All calls of S1–S16 and N1–N3 behave as expected.
- The failures left are the snippet cases (findings 3 and 4), which the
  later snippet PR covers.

### Results (2026-12-17, vaadin/flow#27885 6ed17a362a, production mode)

As agreed on the issue (comment 7799378063), this head throws in `warn` and
`strict` when the bundle lacks a definition (eae0306412). The next commit,
bafad7e11c, only renames the checks (`lacksJsFunctions`), so these results
apply to it too. `StringFallbackIT` now expects the exception in these modes.

| Run | Tests | Failures |
|---|---|---|
| `off` | 27 | 6: SN1–SN5, snippets not reported |
| `warn` | 27 | 1: SN6 |
| `strict` | 27 | 0 |
| `uses-fix`, `off` | 27 | 0 |
| `uses-fix`, `strict` | 27 | 0 |

- **`warn` and `strict` throw on the server.** For S1–S12, S15, S15b, S16,
  N1–N3 and SN1–SN5, getting the implementation throws
  `IllegalStateException: com.acme.addon.unbundled.<Definition> declares
  JavaScript that was not included when creating the production bundle, so
  using it fails. … add a @Uses(<Definition>.class) …`. Nothing is sent to
  the browser, and the server log has no error for these definitions,
  because the view catches the exception.
- **It throws every time**, not only for the first implementation of a
  definition (S11 and the "not reported" tests get the same definition more
  than once).
- **SN3 names `UnbundledSnippets`**: `BundledCallerJs` is in the bundle and
  does not throw.
- **S13 works in every mode**: the bundle has a function with the same
  JavaScript.
- **SN6 is unchanged**: `UnbundledKeyEvent` is only logged. It works with
  `warn` and fails in the browser with `strict` (out of scope, finding 4).
- `off` and `uses-fix` are unchanged.

### Snippets in static fields (2026-12-17, vaadin/flow#27885 6ed17a362a)

SN8 and SN9 check what happens today with `warn` and `strict`, so they pass
there. With `off` they expect the final design, like the other snippet
cases, so they fail until the snippet PR. With `uses-fix` both work.

| Run | Tests | Failures |
|---|---|---|
| `off` | 29 | 8: SN1–SN5, SN8, SN9, snippets not reported |
| `warn` | 29 | 1: SN6 |
| `strict` | 29 | 0 |
| `uses-fix`, `off` | 29 | 0 |
| `uses-fix`, `strict` | 29 | 0 |

5. **SN8: the exception happens in a static initializer.** `JsSnippets.of`
   throws inside the class initialization, so the first use gets an
   `ExceptionInInitializerError` (an `Error`), with the
   `IllegalStateException` only as its cause. Every later use of the class
   gets `NoClassDefFoundError: … ExceptionInInitializerError: Exception
   java.lang.IllegalStateException: com.acme.addon.unbundled.UnbundledStaticSnippets
   declares JavaScript that was not included …`, until the server restarts.
   The message is kept, but two causes deep, and the whole holder class can
   no longer be used.
6. **SN9: no check outside a request.** When the class is first initialized
   in a thread with no current `VaadinService`, `JsSnippets.of` checks
   nothing: no exception, no log, and the call fails in the browser. When
   a class is initialized is not under the control of the developer.

Both point to checking snippets when they are used (when a snippet method
returns, or when the snippet is passed to an `Element` API), which always
happens during a request, rather than in `JsSnippets.of`. Invokers do not
have this problem: `Element.executeJs(Class)` and `Page.executeJs(Class)`
need an element or a page, so they are used during a request or in
`UI.access`.

### Results (2026-12-17, vaadin/flow#27885 8e9ecef097, production mode)

This head checks snippets where they are used (5092e69f5c, bc9da29328,
8e9ecef097), as proposed after findings 5 and 6. SN8 and SN9 now expect
that behavior.

| Run | Tests | Failures |
|---|---|---|
| `off` | 29 | 8: SN1–SN5, SN8, SN9, snippets not reported |
| `warn` | 29 | 1: SN6 |
| `strict` | 29 | 0 |
| `uses-fix`, `off` | 29 | 0 |
| `uses-fix`, `strict` | 29 | 0 |

- **SN8:** `JsSnippets.of` no longer throws, so the static initializer
  works. Using the snippet (`addJsInitializer`) throws a plain
  `IllegalStateException` that names `UnbundledStaticSnippets`, every time,
  and the class stays usable.
- **SN9:** the class is initialized without a current `VaadinService`, and
  the snippet is still checked where it is used, during the request.
- **SN1–SN5** throw where the snippet is used, naming `UnbundledSnippets`.
  SN4 still names `UnbundledJs`, which is got first.
- In SN1 the listener is added before `setFilterExpression` throws, so it
  stays without a filter when the exception is caught. That is the same as
  vaadin/flow#27039, closed as not planned: an exception from a setter
  behaves as though the setter was not called, and catching it is an
  application bug. The IT does not check it.
- `off` and `uses-fix` are unchanged. The `warn` and `strict` numbers are
  from a second run after removing a key-press check from SN1.

### Results (2026-12-17, vaadin/flow#27889 792d236463, production mode)

The prototype of the remaining plan steps, merged with main after #27885:

```
off                     Tests run: 30, Failures: 0, Skipped: 1
warn                    Tests run: 30, Failures: 1, Skipped: 1
strict                  Tests run: 30, Failures: 0, Skipped: 1
uses-fix-off            Tests run: 30, Failures: 0, Skipped: 1
uses-fix-strict         Tests run: 30, Failures: 0, Skipped: 1
requires-bundle-off     Tests run: 30, Failures: 0, Skipped: 0
requires-bundle-strict  Tests run: 30, Failures: 0, Skipped: 0
```

(The skipped test is R1, which runs only with `requires-bundle`.)

- `off`: the snippet cases SN1-SN5, SN8 and SN9 now work as strings and are
  not reported, like the invokers. On #27885 alone they failed.
- R1 (`requiresBundle`) behaves like N1: with `off` it is not sent and the
  error is logged, with `strict` it throws.
- `warn`: SN6 only, as on #27885. The `@DomEvent` filter and `@EventData` of
  an unreached event class are sent as plain expressions. The CSP header of
  `warn` is report-only, so they run, while invokers and snippets throw in
  `warn`. Open question for the annotations: they cannot throw where they
  are used, like snippets do.

### Results (2026-12-21, vaadin/flow#28104 4872f68d22, production mode)

vaadin/flow#28104 is part A of the #27889 split: snippets, `@DomEvent`
filters and `@EventData` values that the bundle lacks are sent as strings
with `off`, and with `warn` and `strict` `addListener` throws for an event
type the bundle lacks (SN6). This round adds SN10-SN13 (SN10c is the
`[$0, ...$1].join(separator)` form) and changes SN6:

- SN6 with `warn` and `strict` expects the `IllegalStateException` that
  names `UnbundledKeyEvent`, and that the filter is never sent (no DOM
  listener left behind). With `off` it expects no server error and no
  browser warning "No JavaScript in the bundle for the @EventData value or
  @DomEvent filter".
- The IT sets the localStorage flag `vaadin.browserLog`, because in
  production mode the Flow client logs nothing to the browser console
  without it.
- S15, SN12 and SN13 are in the profile `prod-only`, which the five runs
  use, so that the default build starts in development mode. S15b moved to
  its own test, `s15b_absoluteImportViteIgnore`, which runs without the
  profile.

Both Flow builds were installed from source, with every Flow module the
application uses (the nightly snapshot is newer than both).

PR head 4872f68d22:

| Run | Tests | Failures |
|---|---|---|
| `off` | 37 | 0 |
| `warn` | 37 | 0 |
| `strict` | 37 | 0 |
| `uses-fix`, `off` | 37 | 0 |
| `uses-fix`, `strict` | 37 | 0 |

PR base, main b86ee48aac:

| Run | Tests | Failures |
|---|---|---|
| `off` | 37 | 15: SN1-SN6, SN8-SN13 (with SN10c), snippets not reported |
| `warn` | 37 | 2: SN6, snippets not reported (no exception for `UnbundledKeyEvent`) |
| `strict` | 37 | 2: the same |
| `uses-fix`, `off` | 37 | 3: SN12, SN13a, SN13b |
| `uses-fix`, `strict` | 37 | 0 |

(The skipped test is R1, which runs only with `requires-bundle`.)

On main:

- SN10, SN10c, SN11: the snippet is not sent, so the bundled call throws "No
  JavaScript in the bundle" and the target stays "Not run".
- SN12: both values are null when the bundle lacks `keyWith` too; with
  `uses-fix` the console names the missing function instead of a compile
  error.
- SN13a: the call works on main too (a missing function also throws only
  when called), but nothing is sent as a string. SN13b gets "No JavaScript
  in the bundle" instead of the compile error.
- SN6 with `off`: works, but the browser warns and the server logs the
  error for `UnbundledKeyEvent`. With `warn` and `strict` the listener is
  added and its filter sent.

## Notes

- Calls that run a fallback in place of a string do not go through
  `JsDefinitionProxy`, so the runtime check of #27078 does not cover them.
  That is fine while #27077 always keeps the fallbacks. #27078 says so in
  its documentation (2dbc299775).
- Merging #27077 into #27078 broke a test of #27077 (`BundleValidationTest`
  used `BundleValidationUtil.JS_DEFINITION_FUNCTION_IDS_STATS_KEY`, which
  #27078 moved to `BundleUtils`). Fixed in #27078 (a516008ac1).

---

# Add-on CSP fallback reproducer (vaadin/flow#26153)

An application runs with `vaadin.contentSecurityPolicy=strict` and uses a third-party add-on that
sends JavaScript as strings. The application developer cannot change the
add-on. This project shows what breaks, as a base for designing a way for the
application to provide a fallback.

Vaadin 25.4.0-beta1, Spring Boot.

## Modules

- `addon` (`com.acme.addon`): stands for an add-on from the Directory. Each
  class uses one feature that strict CSP refuses.
- `app` (`org.vaadin.example`): uses the add-on. `vaadin.contentSecurityPolicy=strict` is set in
  `app/src/main/resources/application.properties`.

## Cases

| # | Add-on class | Feature | Under strict |
|---|---|---|---|
| 1 | `AutoFocus` | `Element.executeJs(String)` in `onAttach` | refused in Java, the whole view fails |
| 2 | `ScrollPanel.scrollToBottom` | `Element.executeJs(String)`, constant | refused in Java |
| 3 | `ScrollPanel.getScrollTop` | `Element.executeJs(String)` with a result | refused in Java |
| 4 | `PageTitle` | `Page.executeJs(String, Object...)` (no `this`) | refused in Java |
| 5 | `Highlighter` | string built by concatenation | refused in Java |
| 6 | `ConsoleLogger` | text depends on the parameter count | refused in Java |
| 7 | `EscapeListener` | `setFilter(String)`, not a property path | refused in Java |
| 8 | `CharCounter` | deprecated `addEventData(String)`, not a path | refused in Java |
| 9 | `ResizeWatcher` | `addJsInitializer(String, Object...)` | refused in Java |
| 10 | `Tooltip` | `JsFunction.of(String, Object...)` | refused in Java |
| 11 | `LazyLoader` | `Page.addDynamicImport(String)` | refused in Java |
| 12 | `InlineHandler` | inline `onclick` attribute | refused by the browser only |
| 13 | `EvalWidget` | `new Function` in the add-on's own web component | refused by the browser only |
| 14 | `EnterField` | `@DomEvent` filter + `@EventData` expression | works (control) |
| 15 | `ClickReporter` | `JsFunction.of(String, Object...).withArguments("type")`, given to `executeJs(String, Object...)` | refused in Java |

Case 14 works because Flow finds `@DomEvent`/`@EventData` expressions in the
add-on at build time and puts them in the bundle. The string APIs have no
such step.

## How to run

Flow sends the CSP header only in production mode (the dev server needs
eval). In development mode the Java refusals (cases 1-11) happen, but the
browser does not block cases 12 and 13.

Production mode (shows all cases):

```
./mvnw install -DskipTests
java -jar app/target/app-1.0-SNAPSHOT.jar
```

Development mode (cases 1-11 only):

```
./mvnw install -DskipTests -pl addon
./mvnw -pl app spring-boot:run
```

Open http://localhost:8080/ and press "Run" on each case. The view catches
`ContentSecurityPolicyViolationException` only to show the result in place.
http://localhost:8080/plain uses `AutoFocus` the normal way and shows the
error page.

To see what `warn` reports, add `-Dvaadin.contentSecurityPolicy=warn`: every case works, and the
log has one warning per string call with the add-on class in the stack trace.
The warning does not include the JavaScript text.

## Results (checked 2026-11-19, production jar, Chromium)

- strict: cases 1-11 `REFUSED in Java: ContentSecurityPolicyViolationException`; case 12 the
  browser logs "Executing inline event handler violates ... script-src";
  case 13 `EvalError`; case 14 works; `/plain` shows the navigation error.
- warn: all 14 cases work, 11 warnings in the log.

## Browser tests

`app/src/test/java/org/vaadin/example/AddonCspIT.java` checks each case in
Chrome (Playwright for Java, using the installed Chrome; nothing is
downloaded). Every test asserts that its case **works**: no
`ContentSecurityPolicyViolationException` in Java, the effect is visible in the browser, and no
CSP violation is reported. So the report is the list of what works (passed)
and what does not (failed, with the reason). The build fails as long as one
case does not work.

```
./mvnw install -DskipTests -pl addon
./mvnw -Pit verify -pl app
```

The `it` profile starts the application in production mode, because Flow
sends the CSP header only there. Properties:

- `-Dit.port=8094`: port (default 8080)
- `-Dit.csp=warn`: CSP mode (default `strict`)

Results on 2026-11-19 (16 tests):

| Run | Passed | Failed |
|---|---|---|
| strict | header, 14 | 1, 1b, 2-11 (refused in Java), 12, 13 (blocked by the browser) |
| warn | all cases | header (warn sends no policy) |

The warn run shows that every case check can pass, so a failure under strict
is a real one.

## Fallback prototype (branch `repro/addon-csp-fallback-layer1`)

This branch runs against the Flow branch `csp-addon-fallback`. There, an
application marks a `@JsDefinition` interface with `@JsStringFallback`, and a
string that matches what it declares runs a function from the bundle instead
of being refused.

- `AcmeCspFallbacks` (extends `JsInvokers`): calls for the `executeJs`
  strings (cases 1-4, 6), each `@JsExpression` value the add-on's exact
  string with as many parameters as the add-on passes, and the filter
  (case 7) and event data (case 8) listed in the annotation. Case 15 has its
  call here too.
- `AcmeCspFunctionFallbacks` (extends `JsSnippets`): methods returning
  `JsFunction` for the functions made from strings: `addJsInitializer`
  (case 9), `JsFunction.of` (case 10) and `addDynamicImport` (case 11). They
  need their own interface, since one interface can not extend both
  `JsInvokers` and `JsSnippets`. The function of case 15 declares
  `@JsFunctionParameterNames("type")`, the names the add-on gives to
  `withArguments`.

Nothing registers them: the build lists them in
`META-INF/VAADIN/config/js-string-fallbacks.json`, which the server reads.

The root `pom.xml` imports `flow-bom` 25.4-SNAPSHOT above `vaadin-bom`, so
all Flow modules are snapshots and everything else is 25.4.0-beta1. Install
the changed modules and the BOM from the Flow branch first (the other Flow
modules come from the snapshot repository):

```
mvn install -DskipTests -pl flow-bom,flow-server,flow-build-tools,vaadin-dev-server
```

Results on 2026-11-19:

- Browser tests, strict, production mode: 17 of 17 pass (2026-11-20, with
  case 15). Again 17 of 17 on 2026-11-25, on the PR head 60ebba0e1c (Flow
  25.5-SNAPSHOT, after vaadin/flow#27076 and the `vaadin.contentSecurityPolicy`
  rename). Case 5 now sends 5 colors, because Flow adds the "not supported"
  note only after 5 different strings from one call site. A prod bundle built
  without a fallback is rebuilt when the fallback is added ("Detected
  JavaScript that the bundle does not carry, declared by: ...AcmeCspFallbacks"). Cases 5, 12 and 13 are not supported, so their tests assert the
  failure instead: case 5 is refused in Java (the string changes with the
  color) and the message says that `@JsStringFallback` does not support it;
  cases 12 and 13 are blocked by the browser.
- Development mode (`spring-boot:run`, strict): the dev server writes the
  list at startup, cases 1-4 and 6 run, `/plain` opens.
- Hotswap with the dev loop (`vaadin-dev apply --no-restart`, dev mode,
  strict): removing `@JsStringFallback` and applying deletes the list and
  cases 1-4 and 6 are refused again; adding it back and applying writes the
  list and they work again, without a restart. (The functions stay in the
  bundle, since the interface is a `@JsDefinition` either way.)
- Hotswap of a new filter (2026-11-20, dev loop, dev mode, strict): change
  `EscapeListener` to `setFilter("event.key === 'Delete'")`, as a new add-on
  release would, add that string to `filters` of `AcmeCspFallbacks`, and run
  `vaadin-dev apply --no-restart`. (Use a key nothing else declares:
  `EnterField` already has a function for `Enter`.)
  - With `-Dvaadin.frontend.hotdeploy=true` in `VAADIN_DEV_DAEMON_OPTS`
    (Vite running): the function is added to
    `src/main/frontend/generated/vaadin-js-definitions.js`, and case 7 fires
    on Delete with nothing compiled in the browser.
  - With the default dev bundle: Flow logs that the bundle does not carry the
    JavaScript of `AcmeCspFallbacks` until a restart. Case 7 still fires,
    because without a CSP header the browser compiles the filter and logs a
    console warning.
  - `apply --no-restart` reports that the change needs a restart ("frontend
    imports changed (AcmeCspFallbacks) ... escalating to restart"), as for a
    changed method of a `@JsDefinition`, so a plain `apply` restarts.

For the same tests without fallbacks, use the branch
`repro/addon-csp-fallback`.

### Results on 25.4.0-rc4 (2026-12-10): order of element and module calls

vaadin/flow#27810 changed the order of the calls. A module call with a plain
element argument now waits with the calls of that element, so the calls of
one round trip run in the order they were made, as the Javadoc of
`JsModuleInvokers` says. This fixes Finding 2. With `@OptionalElement` on
the element argument, the call is not held for the element and is sent
before the element calls, which is how the connector setup calls of
flow-components work (flow-components#10960).

| Row | Calls in one click | Order on rc4 |
|---|---|---|
| M14 | `record("before")`, `AppModuleJs.initLazy(element)`, `record("after")` | `before:missing init after:ready` (the order of the calls) |
| M15 | the same with `AppModuleOptionalJs.initLazy(@OptionalElement Element)` | `init before:ready after:ready` (the setup first) |

The same in production (`-Pit,module-invokers`) and development mode.
`ModuleCallsIT` in production: 28 of 29 pass. The only failure is F1, which
expects the behaviour of #27493 (see the 2026-12-09 section). In development
mode: 25 pass, 4 skipped (production only).
