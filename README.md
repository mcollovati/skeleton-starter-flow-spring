# Strict CSP migration exercise

Branch `repro/strict-csp-migration-guide`. An application that is not ready
for a strict Content Security Policy, migrated step by step with the guide in
[vaadin/docs#6789](https://github.com/vaadin/docs/pull/6789)
(`articles/building-apps/security/strict-content-security-policy.adoc`, read at
`83d29e54e0`). Each commit whose subject starts with `migration:` is one step of
the guide. The goal is to find errors and missing parts in the guide; they are
listed in [MIGRATION-NOTES.md](MIGRATION-NOTES.md).

Vaadin 25.4-SNAPSHOT (`@JsDefinitionImport` and `JsModuleInvokers` are not in a
25.4 release yet). Charts needs a Vaadin license for the production build.

## Modules

- `acme-widgets`: an in-house add-on that the team can change (`Gauge` with a
  connector reached through `window.acmeGauge` and a label format compiled with
  `new Function`, `Badge` with a color built into the string, `CopyBox`,
  `AutoSaveField` with a string filter and event data).
- `app`: the application, with its own string JavaScript and three published
  add-ons: flow-viritin 3.9.1, maplibre 2.1.1, vaadin-fullcalendar 8.0.0.

## What the application does before the migration

| View | Feature | String JavaScript |
|---|---|---|
| `/` Dashboard | Chart tooltip | `Tooltip.setFormatter(String)` |
| `/` Dashboard | Sparkline | `executeJs("window.Acme.sparkline.init(this, $0)")` (own connector, global variable) |
| `/` Dashboard | Gauge (add-on) | add-on `executeJs` with a global variable, `new Function` in its JS |
| `/` Dashboard | Badge (add-on) | add-on `executeJs` with the color in the string |
| `/products` | Search | `setFilter(String)`, `addEventData(String)` |
| `/products` | Grid name column | `LitRenderer.of(String)` with `withFunction` |
| `/products` | Scroll list | `executeJs("this.scrollTop = $0")` |
| `/products` | Outline color | `executeJs` with the color in the string |
| `/products` | Editor Enter shortcut | `Shortcuts.setShortcutListenOnElement(String, …)` |
| `/products` | CopyBox, AutoSaveField (add-on) | add-on `executeJs`, `setFilter`, `addEventData` |
| `/products` | Copy SKU | `Page.executeJs(String)` with a result |
| `/reports` | Width tracking | `addJsInitializer(String)` |
| `/reports` | Ctrl+P handler | `callJsFunction` with `JsFunction.of(...)` |
| `/reports` | Print button | inline `onclick` attribute |
| `/reports` | Extra script | `Page.addDynamicImport(String)` |
| `/reports` | Language | `Page.executeJs("return navigator.language")` |
| `/reports` | Escape input | `@DomEvent` filter (works unchanged) |
| `/reports` | External image and IFrame, Google Fonts stylesheet | not JavaScript, blocked by the policy |
| `/addons` | viritin, maplibre, fullcalendar | add-on string JavaScript |
| all | `SecurityHeadersFilter` | sets its own `Content-Security-Policy` header |

## After the migration

`vaadin.contentSecurityPolicy=strict`. 29 of the 30 features work in a
production build under the policy. vaadin-fullcalendar does not render (its
client compiles callbacks with `Function()`), and the maplibre marker was
dropped (its script has a new UUID each time). See
[MIGRATION-NOTES.md](MIGRATION-NOTES.md) for each step and the gaps found in
the guide.

## Posted

Reviews of the guide:

- [First review](https://github.com/vaadin/docs/pull/6789#issuecomment-7343683334):
  the gaps of [MIGRATION-NOTES.md](MIGRATION-NOTES.md), read at `83d29e54e0`
- [Second review](https://github.com/vaadin/docs/pull/6789#pullrequestreview-6154432021):
  the passages that the fixes below change, read at `e8bdf5d205`
- [Approval](https://github.com/vaadin/docs/pull/6789#pullrequestreview-6154794408):
  the guide at `18e633a429` follows both reviews and the fixes below

Issues found with this branch, and their fixes (all merged, and picked to 25.4):

| Issue | Fix | Gap |
|---|---|---|
| [vaadin/flow#27614](https://github.com/vaadin/flow/issues/27614): the CSP warning for `setShortcutListenOnElement(String)` has no application frame and suggests a method named `uidlWriterEncodeChanges()` | [vaadin/flow#27620](https://github.com/vaadin/flow/pull/27620) (25.4: [#27626](https://github.com/vaadin/flow/pull/27626)): reported at the call; the message says when the stack trace does not reach the application; `reportStringJavaScript(detail, fix)` | G2 |
| [vaadin/flow-components#10899](https://github.com/vaadin/flow-components/issues/10899): the CSP warning for `LitRenderer.of(String)` does not say which renderer it is, and the Charts formatter warning has the same problem | [vaadin/flow-components#10901](https://github.com/vaadin/flow-components/pull/10901) (25.4: [#10914](https://github.com/vaadin/flow-components/pull/10914)): the message quotes the template, or the option and the function, and gives the fix | G1 |
| [vaadin/flow#27617](https://github.com/vaadin/flow/issues/27617): `ContentSecurityPolicy.addSources()` on a directive that is not set drops the `default-src` fallback | [vaadin/flow#27618](https://github.com/vaadin/flow/pull/27618) (25.4: [#27623](https://github.com/vaadin/flow/pull/27623)): a new directive starts with the sources it falls back to | G17 |

The IFrame from the application's own server on the reports view
(`local-frame.html`) shows the #27617 case: `CspConfiguration` adds only the
OpenStreetMap source to `frame-src`, so without #27618 that IFrame is blocked
in a production build under `strict`.

## Run

```
mvn install -DskipTests
cd app
mvn spring-boot:run                          # development mode
java -jar target/app-1.0-SNAPSHOT.jar        # production mode, after mvn package
```

Every feature has an element id that shows the result (for example
`#searched`, `#selected`, `#gauge .acme-gauge-label`), so it can be checked by
hand in the browser.
