# Reproducer: browser-reported CSP violations in the server log

Pull request: [vaadin/flow#28101](https://github.com/vaadin/flow/pull/28101),
tested at commit `535b32855e`.

When Vaadin sends a report-only Content Security Policy, the browser reports
what the policy would block. With the pull request, Flow's client sends these
reports to the server, which logs them as warnings.

## The app

- `ReportsView` (`/`) has one button for each violation. "Show server log"
  shows the warnings and errors that the server logged.
- `src/main/frontend/violations.js` makes the violations in the browser.
- `/server-log` is the same log as plain text.
- `/?early=<any id>` adds an image from another origin to the page itself,
  which the browser reports before Flow's client code has loaded.

## Settings

The Content Security Policy mode is a build setting since
[vaadin/flow#28173](https://github.com/vaadin/flow/pull/28173). `pom.xml` sets
`contentSecurityPolicy` of the Maven plugin to `warn`: only a build with
`warn` can run with any mode. Development mode ignores the build setting.

In `application.properties` or as arguments:

- `vaadin.contentSecurityPolicyOverride`: `warn` (default here), `strict` or
  `off`. Sets the mode in development mode, and changes the mode of the build in
  production mode
- `repro.existing-header`: `none` (default), `report-only` or `enforced`, a
  header that the app sets before Vaadin

## Flow version

`flow.version` in `pom.xml` is `25.5-SNAPSHOT`. Until the pull request is
merged, install it first, in a checkout of vaadin/flow:

```
gh pr checkout 28101
mvn install -DskipTests -pl flow-bom,flow,flow-client,flow-html-components,flow-data,flow-dnd,flow-lit-template,flow-react,flow-push,flow-plugins/flow-maven-plugin,vaadin-dev-server,vaadin-spring -am
```

Use `-nsu` in the commands below, so that Maven does not replace it with a
newer snapshot. To see the behavior without the pull request, install main
instead.

## Manual steps

1. `mvn -nsu spring-boot:run`
2. Open http://localhost:8080/ and click the buttons.
3. Click "Show server log", or look at the console of the server.

The server logs the same violation only once. Restart it to see it again.

## Automated test

```
mvn -nsu verify -Pit -DexcludedGroups=finding
mvn -nsu verify -Pit -Dgroups=finding
```

`BrowserReportsIT` uses Playwright for Java, which downloads its own browsers
on the first run. Options: `-Dit.browser=firefox`, `-Dit.base.url=...`, and
`-Dit.reports=false` when the server runs with a setting where nothing must be
logged.

Tests with the tag `finding` say what the log should have. They fail as long as
the finding is open.

## Results on 2026-12-29

All production builds are made with the mode `warn`. The setting in the table is
`vaadin.contentSecurityPolicyOverride`.

Feature tests (without the tag `finding`):

| Flow | Build | Setting | Browser | Result |
|---|---|---|---|---|
| pull request | production | `warn` | Chromium | 15 pass |
| pull request | production | `warn` | Firefox | 14 pass, 1 skipped (1) |
| pull request | production | `strict` (enforced) | Chromium | nothing logged, as expected |
| pull request | production | `off` | Chromium | nothing logged, as expected |
| pull request | development | `strict` | Chromium | 15 pass |
| pull request | production | `warn`, header `report-only` from the app | Chromium | violations of the app's policy (`img-src`) are logged (2) |
| main without the pull request | production | `warn` | Chromium | nothing logged: the 12 tests that expect an entry fail |

1. Firefox does not report the worker from a `blob:` URL.
2. The 5 tests for other directives fail there, since the policy of the app has
   only `img-src`.

WebKit was not tested.

Finding tests, production build with `warn`. All fail in Chromium and Firefox:

| Test | What happens |
|---|---|
| `differentInlineHandlers_bothLogged` | Two different `onclick` attributes, set from Java with `Html`, have the same directive, file, line and column. Only the first is logged, and nothing tells which handler it is |
| `sampleIsLogged` | "It begins with ..." is never logged. The browser sends a sample only when the directive has `'report-sample'`, and Vaadin's policy does not have it |
| `otherViolationAfterManyImagesFromOneOrigin_logged` | 150 images from one origin use the limit of 100 for the page. A later `new Function()` is not logged, and nothing says that the limit was reached |
| `violationWhileUiIsDisabled_logged` | The report is lost when the UI is disabled |
| `forgedNull_noError` | A `null` report gives a `NullPointerException` in the error handler |
| `forgedUnicodeLineBreak_replaced` | U+0085 and U+2028 stay in the log entry. `\n` is replaced |

Also seen:

- Violations from before Flow's client code has loaded, and violations inside a
  `srcdoc` iframe, are not logged. The pull request describes the first one.
- In development mode a page load without violations logs nothing. With
  `spring.devtools.livereload.enabled=true`, Vaadin's own connection to the live
  reload server is logged:
  `the directive "connect-src" does not allow "ws://localhost:35729/"`.
- A script that another script adds to the page is no violation, since the
  policy has `'strict-dynamic'`.
- With the old property, `--vaadin.contentSecurityPolicy=strict`, the app does
  not start, and the message names the build setting and the override.
