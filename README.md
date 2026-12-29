# Reproducer: browser-reported CSP violations in the server log

Pull request: [vaadin/flow#28101](https://github.com/vaadin/flow/pull/28101),
tested at commit `4de218acce`.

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

The server logs the same violation only once, and one origin counts as one
violation. Restart it to see it again.

## Automated test

```
mvn -nsu verify -Pit
```

`BrowserReportsIT` uses Playwright for Java, which downloads its own browsers
on the first run. Options: `-Dit.browser=firefox`, `-Dit.base.url=...`, and
`-Dit.reports=false` when the server runs with a setting where nothing must be
logged.

## Results on 2026-12-29

All production builds are made with the mode `warn`. The setting in the table is
`vaadin.contentSecurityPolicyOverride`. All runs are with Chromium.

| Build | Setting | Result at `4de218acce` |
|---|---|---|
| production | `warn` | 23 pass |
| development | `strict` | 23 pass |
| production | `strict` (enforced) | nothing logged, as expected |
| production | `off` | nothing logged, as expected |

These cases failed at the first reviewed commit, `535b32855e`, and pass now:

| Test | Before |
|---|---|
| `differentInlineHandlers_bothLogged` | Only the first of two `onclick` attributes was logged, without its code |
| `sampleIsLogged` | The policy had no `'report-sample'`, so the browser sent no sample |
| `otherViolationAfterManyImagesFromOneOrigin_logged` | 150 images from one origin used up the limit of the page |
| `violationWhileUiIsDisabled_logged` | The report was lost |
| `forgedNull_noError` | `NullPointerException` in the error handler |
| `forgedUnicodeLineBreak_replaced` | U+0085 and U+2028 stayed in the log entry |

Also seen:

- Violations from before Flow's client code has loaded, and violations inside a
  `srcdoc` iframe, are not logged. The pull request describes the first one.
- A script that another script adds to the page is no violation, since the
  policy has `'strict-dynamic'`.
- With the old property, `--vaadin.contentSecurityPolicy=strict`, the app does
  not start, and the message names the build setting and the override.
