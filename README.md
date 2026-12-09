# Spring Security nonce for the strict CSP mode (vaadin/flow#27471)

Reproducer for [vaadin/flow#27471](https://github.com/vaadin/flow/pull/27471),
"use Spring Security nonce for strict Content Security Policy" (branch
`feat/csp-spring-security-nonce`). The cases of the follow-up
[vaadin/flow#27612](https://github.com/vaadin/flow/pull/27612) (report-only
policy in the `warn` mode) are in
[their own section](#report-only-policy-in-the-warn-mode-vaadinflow27612).

With the PR, when a Spring Security filter chain has a Content Security Policy,
Spring Security creates a nonce for each request. Vaadin in the strict mode puts
that nonce on the scripts of its page and sends **no policy of its own**. The PR
also adds `VaadinSecurityConfigurer.contentSecurityPolicy(...)`, which puts the
default strict policy of Vaadin into Spring Security with the `{nonce}`
placeholder.

The application has one security configuration class per use case, in
`org.vaadin.example.security`. Each class is turned on by a Spring profile. You
pick the case with `-Dcsp.case=<name>`.

## Cases

| `csp.case` | Configuration class | What it configures |
|---|---|---|
| `vaadin-only` (default) | `VaadinOnlySecurity` | Spring Security without a policy. Vaadin sends its own policy (production mode only). |
| `configurer` | `ConfigurerSecurity` | `vaadin.contentSecurityPolicy()` |
| `configurer-warn` | `ConfigurerSecurity` | Same, with `vaadin.contentSecurityPolicy=warn` |
| `configurer-off` | `ConfigurerSecurity` | Same, with `vaadin.contentSecurityPolicy=off` |
| `configurer-custom` | `ConfigurerCustomSecurity` | `contentSecurityPolicy(policy -> ...)`: extra `img-src` and `form-action` |
| `configurer-matcher` | `ConfigurerMatcherSecurity` | `contentSecurityPolicy(policy, config -> config.requestMatcher(...))`, no policy for `/no-policy` |
| `configurer-report-only` | `ConfigurerReportOnlySecurity` | `contentSecurityPolicy(policy, config -> config.reportOnly())` |
| `configurer-and-headers` | `ConfigurerAndHeadersSecurity` | `http.headers()` with a policy, before and after the configurer |
| `configurer-headers-disabled` | `ConfigurerHeadersDisabledSecurity` | `http.headers(AbstractHttpConfigurer::disable)`, then the configurer |
| `headers-nonce` | `HeadersNonceSecurity` | A policy written by hand with `'nonce-{nonce}'`, no configurer |
| `headers-legacy` | `HeadersLegacySecurity` | A policy written by hand without the nonce: `default-src 'self'; form-action 'self'` |
| `headers-frame-ancestors` | `HeadersFrameAncestorsSecurity` | A policy written by hand that does not restrict scripts: `frame-ancestors 'self'` |
| `two-chains` | `TwoChainsSecurity` | `/api/**` chain with its own policy, Vaadin chain without one |

What each page has:

- `/` (`MainView`, also at `/no-policy`): a button that makes a round trip to
  the server, and an image from `http://127.0.0.1:<port>`. That is another
  origin than `localhost`, so the image only loads when `img-src` allows it.
  An `executeJs(String)` button runs JavaScript from a string: the strict
  mode refuses it on the server, and in the other modes a policy without
  `'unsafe-eval'` blocks it in the browser.
- `/private` (`PrivateView`): needs a login, `user` / `user`.
- `/login` (`LoginView`): a Vaadin login view.
- `/api/hello` (`ApiController`): a REST endpoint.
- `PageInfoListener` adds an inline script to every bootstrap page
  (`window.listenerScriptRan = true`) and logs the nonce and the result of
  `IndexHtmlResponse.getContentSecurityPolicy()`.

## Results

Tested 2026-12-01 on the PR head `b6e3f83ae8` (with the fixes `2d7db03818`
and `af17290f86`), production mode, Spring Boot 4.2.0, Spring Security 7.2.0,
Tomcat 11.0.27, headless Chromium. **13 of 13 cases pass.**

| Case | `/` enforced policy | App runs | Inline script of a listener | Image from 127.0.0.1 | `executeJs(String)` | Notes |
|---|---|---|---|---|---|---|
| `vaadin-only` | Vaadin's, Vaadin nonce | yes | yes | blocked | refused by the server | |
| `configurer` | Spring's (same text), Spring nonce | yes | yes | blocked | refused by the server | `getContentSecurityPolicy()` is `null` in the listener |
| `configurer-warn` | Spring's, Spring nonce | yes | yes | blocked | sent, blocked by the browser | `EvalError` in the browser; the server logs its warning for JavaScript sent as a string |
| `configurer-off` | Spring's, Spring nonce | yes | yes | blocked | sent, blocked by the browser | Same, but nothing is logged |
| `configurer-custom` | Spring's + `img-src ... http://127.0.0.1:*`, `form-action` | yes | yes | loads | refused by the server | |
| `configurer-matcher` | `/`: Spring's. `/no-policy`: **none** | yes | yes | blocked / loads | refused by the server | Strict page with no policy, nothing logged |
| `configurer-report-only` | **none** (only `-Report-Only`) | yes | yes | loads (reported) | refused by the server | Strict page with no enforced policy, nothing logged |
| `configurer-and-headers` | Spring's from the configurer | yes | yes | blocked | refused by the server | `http.headers()` policy (`sandbox`) is replaced, also when set after `with(vaadin())` |
| `configurer-headers-disabled` | Spring's | yes | yes | blocked | refused by the server | Default headers of Spring Security stay off. `X-Frame-Options: SAMEORIGIN` is the default of Vaadin itself (vaadin/flow#24525), not Spring's `DENY` |
| `headers-nonce` | hand-written, Spring nonce | yes | yes | loads | refused by the server | |
| `headers-legacy` | `default-src 'self'; form-action 'self'` | yes | **no** | blocked | refused by the server | 16 violations: every inline script and inline style |
| `headers-frame-ancestors` | `frame-ancestors 'self'` | yes | yes | loads | refused by the server | Strict page with no script restriction, nothing logged |
| `two-chains` | Vaadin's on `/`, `default-src 'none'...` on `/api/hello` | yes | yes | blocked | refused by the server | Works as the PR describes |

First test, 2026-12-01 on `497e95fab7` (before the fixes): 12 of 13 cases
passed. `configurer-headers-disabled` failed (`X-Frame-Options: DENY`,
`X-Content-Type-Options` etc. came back), and in `configurer-warn` and
`configurer-off` the scripts had no nonce, so the application did not run.

Other checks:

- **Spring Security 7.1.3** (not supported: the minimum is Spring Boot 4.2 with Spring Security 7.2) (`-Dspring-security.version=7.1.3`, and delete
  `ConfigurerMatcherSecurity`, because `ContentSecurityPolicyConfig.requestMatcher`
  does not exist in 7.1): in the `vaadin-only` case, **every bootstrap page
  fails** with `ClassNotFoundException:
  org.springframework.security.web.header.ContentSecurityPolicyNonce` from
  `SpringSecurityContentSecurityPolicyNonceProvider.findNonce`. This happens
  even though Spring Security has no policy.
- **Development mode** (first test only, `497e95fab7`; `configurer`, precompiled
  dev bundle, no Vite): the
  application, the login and the inline listener script work. The only
  violation is the `new Function` of `vaadin-development-mode-detector`
  (usage statistics), as the PR describes.

## Findings

Status after the retest on `b6e3f83ae8`:

1. (Not an issue.) Spring Security older than 7.2 breaks every strict page,
   see above. Vaadin 25.4 needs Spring Boot 4.2 (Spring Security 7.2) as the
   minimum, and this change is not backported, so this case is not supported.
2. **Fixed in `2d7db03818`.** `contentSecurityPolicy()` called
   `http.headers(...)` in `init()`. This turned the headers configurer back on
   after `http.headers(AbstractHttpConfigurer::disable)`, so all default
   headers of Spring Security were sent again. Now, when the headers are
   disabled, the configurer adds only the policy (`defaultsDisabled()`).
3. **Not changed, documented.** Strict mode is silently weakened when the chain
   has any policy config that does not enforce a nonce policy for the request
   (`reportOnly()`, a `requestMatcher` that does not match, a policy without
   `{nonce}` such as `frame-ancestors 'self'`). Vaadin drops its own policy and
   logs nothing. The Javadoc of the overload with the `Customizer` now says
   this for `reportOnly()` and the request matcher.
4. **Not changed.** An app that already has a policy in Spring Security (from before 25.4)
   and turns on the strict mode: Vaadin sends no policy and only puts the
   nonce of Spring Security on its scripts. If that policy has no nonce
   (`headers-legacy`), inline scripts and inline styles are blocked, but the
   app *seems* to work, because the bundle loads from `'self'`. If it
   allows `'unsafe-inline'`, as Vaadin apps needed before 25.4, turning on
   the strict mode changes nothing. Both are silent, like finding 3.
5. **Fixed in `2d7db03818`.** `configurer` with `warn`/`off` blocked the whole
   application, with no message at startup. Now the provided nonce is put on
   the scripts in every mode, and the application runs. JavaScript that Vaadin
   runs from a string is still blocked by the policy in these modes (the
   `executeJs(String)` button), as the Javadoc says.

## Report-only policy in the warn mode (vaadin/flow#27612)

[vaadin/flow#27612](https://github.com/vaadin/flow/pull/27612) (branch
`feat/csp-warn-report-only`, on top of #27471): in production and development
mode (development mode since `07aa51f125`), the `warn`
mode sends the strict policy of Vaadin as `Content-Security-Policy-Report-Only`,
with a nonce on the scripts. The browser reports what the strict mode would
block, but blocks nothing. A report-only header that the response already has
is kept, and a warning is logged once. An enforced header of the application is
left alone. With Spring Security, the application asks for the report-only
policy itself (`config -> config.reportOnly()`).

### Cases

| `csp.case` | Configuration | Mode | What it checks |
|---|---|---|---|
| `warn-vaadin-only` | `VaadinOnlySecurity` | `warn` | Vaadin sends its policy as report-only |
| `warn-report-uri` | `VaadinOnlySecurity` + `PageInfoListener` | `warn` | The listener adds `report-uri /csp-report`, the browser posts its reports there |
| `warn-existing-report-only` | `VaadinOnlySecurity` + `ExistingHeaderFilter` | `warn` | A servlet filter sets `Content-Security-Policy-Report-Only: default-src 'self'` before Vaadin |
| `warn-existing-enforced` | `VaadinOnlySecurity` + `ExistingHeaderFilter` | `warn` | A servlet filter sets `Content-Security-Policy: frame-ancestors 'self'` before Vaadin |
| `off-vaadin-only` | `VaadinOnlySecurity` | `off` | Nothing changes: no policy, no nonce |
| `configurer-warn-report-only` | `ConfigurerReportOnlySecurity` | `warn` | `contentSecurityPolicy(policy -> {}, config -> config.reportOnly())`, as the Javadoc of the configurer says for `warn` |

Test support (only used by these cases): `CspReportController` collects the
reports at `POST /csp-report` (read with `GET /csp-report`) and lists the
warnings of `IndexHtmlRequestHandler` at `GET /csp-warnings`.
`TestSupportSecurity` is a filter chain for only these two paths (no login, no
CSRF), so it does not change the other cases.

`CspCaseIT` has three more tests for these cases:
`reportOnly_listenerSeesPolicy`, `reportOnly_browserReportsWithoutBlocking`
and `reportOnly_existingHeaderWarnedOnce`.

### Results

Tested 2026-12-02 on the PR head `15c13e1e44`, production mode, Spring Boot
4.2.0, Spring Security 7.2.0, headless Chromium. **6 of 6 new cases pass**,
and the 13 cases above still pass. Retested on `07aa51f125` (development mode
change and merge of `main`): all 19 cases pass, with the same results.

| Case | `Content-Security-Policy` | `-Report-Only` | Nonce on scripts | Listener sees | App runs | Image from 127.0.0.1 | `executeJs(String)` | Warning about the existing header |
|---|---|---|---|---|---|---|---|---|
| `warn-vaadin-only` | none | Vaadin's | Vaadin's | nonce + policy (= header) | yes | loads, reported | sent (server warning), runs, `eval` reported | no |
| `warn-report-uri` | none | Vaadin's + `report-uri /csp-report` | Vaadin's | nonce + policy (= header) | yes | loads, reported, report posted to `/csp-report` | sent, runs, reported | no |
| `warn-existing-report-only` | none | the app's `default-src 'self'` | **none** | nonce + policy (**not sent**) | yes | loads | sent, runs, reported by the app policy | **once** (for 5+ pages) |
| `warn-existing-enforced` | the app's `frame-ancestors 'self'` | Vaadin's | Vaadin's | nonce + policy (= header) | yes | loads, reported | sent, runs, reported | no |
| `off-vaadin-only` | none | none | none | `null` / `null` | yes | loads | sent, runs, nothing reported | no |
| `configurer-warn-report-only` | none | Spring's (same text) | Spring's | Spring nonce, policy `null` | yes | loads, reported | sent, runs, reported | no |

In `warn-existing-report-only`, the browser reports 16 violations of the
application's own policy (every inline script and inline style), and blocks
none. The warning is: *The response already has a
Content-Security-Policy-Report-Only header, so Vaadin does not send the policy
of the 'contentSecurityPolicy=warn' setting. Remove the code that sets the
header to test the policy Vaadin enforces in the strict mode, and adjust it
through IndexHtmlResponse.getContentSecurityPolicy() in an
IndexHtmlRequestListener instead.*

The newer Chromium of Playwright writes report-only violations as "... The
policy is report-only, so the violation has been logged but no further action
has been taken." instead of the older `[Report Only]` prefix. The test accepts
both.

### Development mode

The point of the report-only policy in the `warn` mode is to catch client-side
violations while developing. The first version of the PR (`15c13e1e44`) sent
it only in production mode. After the review comment, `07aa51f125` sends it in
development mode too, with the nonce of Vaadin on the scripts. The `strict`
mode still sends its enforced policy only in production mode.

Tested 2026-12-02 on `07aa51f125` with `spring-boot:run` (precompiled dev
bundle, no Vite) and `CspDevModeIT`, which checks an application that is
already running (see Running). **7 of 7 cases pass** (the 6 new cases and
`configurer-warn` for comparison). The application, the inline listener script
and the dev tools work in every case.

| Case | `Content-Security-Policy` | `-Report-Only` | Nonce on scripts | Listener sees | Reports in the browser |
|---|---|---|---|---|---|
| `warn-vaadin-only` | none | Vaadin's | Vaadin's | nonce + policy (= header) | the `eval` of `vaadin-development-mode-detector`, the image |
| `warn-report-uri` | none | Vaadin's + `report-uri` | Vaadin's | nonce + policy (= header) | the same, and the collector gets them |
| `warn-existing-report-only` | none | the app's `default-src 'self'` | none | nonce + policy (not sent) | 35 of the app's policy, none blocked; the warning is logged once |
| `warn-existing-enforced` | the app's `frame-ancestors 'self'` | Vaadin's | Vaadin's | nonce + policy (= header) | the `eval` of the detector, the image |
| `off-vaadin-only` | none | none | none | `null` / `null` | none |
| `configurer-warn-report-only` | none | Spring's | Spring's | Spring nonce, policy `null` | the `eval` of the detector, the image |
| `configurer-warn` (enforced, for comparison) | Spring's | none | Spring's | Spring nonce, policy `null` | blocked: the same `eval` (`EvalError` caught by the detector) and the image |

On `15c13e1e44`, the `warn` cases sent no policy in development mode and put no
nonce on the scripts, and there were no reports and no warning.

### Development mode with Vite

Tested 2026-12-02 with `vaadin.frontend.hotdeploy=true` (the page loads
`@vite/client`). `CspDevModeIT` passes, and the application, the dev tools and
Vite work.

| Case | Reports in the browser |
|---|---|
| `warn-vaadin-only`, `warn-report-uri`, `warn-existing-enforced` (`07aa51f125`) | reported, not blocked: an inline event handler, the `eval` of `vaadin-development-mode-detector`, and the image from 127.0.0.1. The `report-uri` collector gets them. |
| `warn-existing-report-only` (`07aa51f125`) | the reports of the app's policy, none blocked |
| `warn-vaadin-only` (`15c13e1e44`) | none (no policy) |
| `configurer-warn-report-only` (`15c13e1e44`) | the same three as `warn-vaadin-only` on `07aa51f125`. This case was the model for sending the policy in development mode. |
| `configurer-warn` (enforced, `15c13e1e44`) | the same three, blocked |

The violation events show where each one comes from:

```
report | script-src-attr | inline | :0:0 |
report | script-src | eval | .../node_modules/@vaadin/vaadin-development-mode-detector/vaadin-development-mode-detector.js:66:18 |
report | img-src | http://127.0.0.1:8080/icons/icon.png | :0:0 |
```

The inline event handler comes only with Vite: Flow's Vite plugin puts
`onerror="document.location.reload()"` on the `vite-devmode.ts` script
(`flow-server/src/main/resources/vite.generated.ts`). With an enforced policy,
this fallback is blocked, so the page does not reload when that script fails to
load. With the dev bundle, this attribute is not there.

So in development mode, the report-only policy adds two known reports that do
not come from the application. Both are filed as
[vaadin/flow#27627](https://github.com/vaadin/flow/issues/27627).

### Findings

6. **Javadoc fixed in `07aa51f125`.** In `warn-existing-report-only`, an
   `IndexHtmlRequestListener` gets a nonce and a policy from
   `IndexHtmlResponse`, but Vaadin then sends neither: the header check runs
   after the listeners, the policy is dropped and the nonce is not put on the
   scripts. A listener that changes the policy (for example adds `report-uri`)
   has no effect, and a listener that copies the nonce into its own markup gets
   a value no sent policy has. Nothing breaks, since no sent policy uses the
   nonce. The Javadoc of `getContentSecurityPolicyNonce()` now says that the
   nonce is not used in this case.
7. **Fixed in `07aa51f125`.** The `warn` mode sent its report-only policy only
   in production mode, which misses the main use case: seeing the client-side
   violations in the browser console while developing. Now it is sent in
   development mode too.
8. **Filed as vaadin/flow#27627, fixed by vaadin/flow#27629** (see below). In
   development mode, two pieces of Vaadin's own code are reported: the `eval`
   of the usage statistics detector (dev bundle and Vite), and the `onerror`
   attribute on the `vite-devmode.ts` script (Vite only).

## Vaadin's own code in development mode (vaadin/flow#27629)

[vaadin/flow#27629](https://github.com/vaadin/flow/pull/27629) fixes #27627
in the Vite config of Flow (`vite.generated.ts`):

- The `vaadin:uncomment-usage-stats` plugin takes the code of
  `@vaadin/vaadin-usage-statistics` out of its `vaadin-dev-mode` comment when
  it builds for development mode. The detector then calls the function as it
  is, and no longer runs the code of the comment with `new Function`.
- `vite-devmode.ts` is loaded by an inline script with the nonce,
  `import('/generated/vite-devmode.ts').catch(() => document.location.reload())`,
  instead of a script with an `onerror` attribute.

Tested 2026-12-02 on the PR head `7d94438cbb`, merged locally with #27612
(`40a11e27`), so that `warn` sends its report-only policy in development mode.
`CspDevModeIT` prints `usageStats`, which is `true` when the code of the usage
statistics ran (`window.Vaadin.usageStatsChecker`). With Vite,
`viteEntryPointFailureReloads` makes the first request for `vite-devmode.ts`
fail and checks that the page reloads.

| Development mode | Case | Without #27629 (`07aa51f125`) | With #27629 |
|---|---|---|---|
| Dev bundle built by the app | `warn-vaadin-only` | `eval` reported, statistics run | only the image reported, statistics run |
| Dev bundle built by the app | `configurer-warn-report-only` | not tested | only the image reported, statistics run |
| Dev bundle built by the app | `configurer-warn` (enforced) | `eval` blocked, statistics **do not run** | only the image blocked, statistics run |
| Vite | `warn-vaadin-only` | inline handler and `eval` reported, statistics run, reload works | only the image reported, statistics run, reload works |
| Vite | `warn-report-uri`, `configurer-warn-report-only` | not tested | only the image reported, statistics run, reload works |
| Vite | `configurer-warn` (enforced) | inline handler and `eval` blocked, statistics **do not run**, **no reload** | only the image blocked, statistics run, reload works |

The application, the inline listener script and the dev tools work in every
case. The served page has
`<script nonce="...">import('/VAADIN/generated/vite-devmode.ts').catch(...)</script>`:
Vite adds the `/VAADIN/` base to the URL of the `import()`, as it does to a
`src`.

Notes:

- **The prebuilt dev bundle** (`com.vaadin:vaadin-dev-bundle`, used when the
  application needs no bundle of its own) is built by the platform with the
  Vite config of its Flow. It keeps the `eval` until it is built with a Flow
  that has #27629. To test the fix with a dev bundle, the application must
  build its own (see Running).
- **An existing dev bundle of the application is not built again** when only
  the Flow version changes. When the test switched from the PR to `07aa51f125`,
  Flow reused the bundle in `target/dev-bundle` ("A development mode bundle
  build is not needed"). An application that has its own dev bundle keeps the
  `eval` after an upgrade until something else makes Flow build the bundle
  again, or until `target/dev-bundle` and `src/main/bundles/dev.bundle` are
  deleted.
- The detector has one more `vaadin-dev-mode` comment, in its own
  `isMinified()`, which #27629 does not change. It does not run: in development
  mode, `IndexHtmlRequestHandler` sets `window.Vaadin.developmentMode = true`,
  and the detector only calls `isMinified()` when that value is not set.

## Report-only policy in the strict mode in development mode (vaadin/flow#27612)

After the proposal in
[vaadin/flow#27612 (comment)](https://github.com/vaadin/flow/pull/27612#issuecomment-7370241922),
`48a5f90fe3` and `1a614f06dd` make the strict mode send its policy as
`Content-Security-Policy-Report-Only` in development mode, with the nonce on
the scripts. Production mode does not change: the enforced header, and an
`IllegalStateException` if the response already has one.

### Cases

The strict mode is the default of `application.properties`, so `vaadin-only`
is the strict mode without anything else. The new cases are the strict
versions of the `warn` cases:

| Case | Same as | What it adds |
|---|---|---|
| `strict-report-uri` | `warn-report-uri` | the listener adds `report-uri /csp-report` |
| `strict-existing-report-only` | `warn-existing-report-only` | a servlet filter sets `Content-Security-Policy-Report-Only: default-src 'self'` |
| `strict-existing-enforced` | `warn-existing-enforced` | a servlet filter sets `Content-Security-Policy: frame-ancestors 'self'` |

`configurer` (enforced) and `configurer-report-only` are the strict mode with a
nonce from Spring Security.

### Results

Tested 2026-12-03 on `1a614f06dd`, with `CspDevModeIT`. #27629 is not in this
build, so the `eval` of the usage statistics detector is still reported
(vaadin/flow#27627).

| Case | `Content-Security-Policy` | `-Report-Only` | Nonce on scripts | Reports in the browser |
|---|---|---|---|---|
| `vaadin-only` | none | Vaadin's | Vaadin's | the `eval` of the detector, the image |
| `strict-report-uri` | none | Vaadin's + `report-uri` | Vaadin's | the same, and the collector gets them |
| `strict-existing-report-only` | none | the app's `default-src 'self'` | none | 35 of the app's policy, none blocked; the warning is logged once and names `contentSecurityPolicy=strict` |
| `strict-existing-enforced` | the app's `frame-ancestors 'self'` | Vaadin's | Vaadin's | the `eval` of the detector, the image; no `IllegalStateException` |
| `configurer-report-only` | none | Spring's | Spring's | the `eval` of the detector, the image |
| `configurer` (enforced) | Spring's | none | Spring's | blocked: the `eval` of the detector (usage statistics do not run) and the image |
| `warn-vaadin-only` (check) | none | Vaadin's | Vaadin's | the `eval` of the detector, the image |

- **Dev bundle (the prebuilt one):** 7 of 7 cases pass. The application, the
  inline listener script and the dev tools work in every case.
- **Vite:** the same results, plus the inline `onerror` handler on
  `vite-devmode.ts` (#27627). 6 of 7 cases pass. The 7th, `configurer`
  (enforced), fails `viteEntryPointFailureReloads` as expected: the policy
  blocks the `onerror` handler, so the page does not reload when
  `vite-devmode.ts` fails to load. This is the same as on `07aa51f125`, and
  #27629 fixes it. With the report-only policies, the reload works.
- With the enforced policy of Spring Security (`configurer`), the dev tools
  and the round trip still work in development mode. Only the code of the
  usage statistics is blocked, which #27629 fixes.
- On `07aa51f125` (before the change), the strict mode sent no header in
  development mode and put no nonce on the scripts.

## Configurer policy follows the mode (vaadin/flow#27765)

[vaadin/flow#27765](https://github.com/vaadin/flow/pull/27765) (fixes
[#27740](https://github.com/vaadin/flow/issues/27740)):
`VaadinSecurityConfigurer.contentSecurityPolicy()` sends its policy as
`Content-Security-Policy-Report-Only` unless the mode is `strict` and Vaadin
runs in production mode. With `off` (also when the mode is not set), a warning
is logged when the filter chain is built. `config.reportOnly()` is no longer
needed for `warn`.

The tests now expect this. `configurer-warn` and `configurer-off` are
report-only cases (`Cases.CONFIGURER_REPORT_ONLY_BY_MODE`), and in development
mode every configurer case is report-only, `configurer` too. The rows for
`configurer-warn` and `configurer-off` in the first Results table, and for
`configurer` and `configurer-warn` in the development mode tables, show the
behaviour before this PR.

### Results

Tested 2026-12-08 on the PR head `5f97a5fec3`.

- **Production mode: 19 of 19 cases pass** (`CspCaseIT`).
  - `configurer`: enforced, as before. `executeJs(String)` is refused by the
    server.
  - `configurer-warn`, `configurer-off`: report-only. `executeJs(String)` runs,
    and the `eval` and the image are reported. The `off` warning is logged
    once, and only in `configurer-off`.
  - `configurer-warn-report-only`, `configurer-report-only`: `reportOnly()` in
    the customizer still works.
- **Development mode: 6 of 6 cases pass** (`CspDevModeIT`: `configurer`,
  `configurer-warn`, `configurer-off`, `configurer-report-only`,
  `configurer-warn-report-only`, `vaadin-only`). All are report-only. The app,
  the dev tools and the usage statistics work, and only the image is reported.
- **By hand**, `configurer` with the production jar and extra arguments:

  | Arguments | Result |
  |---|---|
  | `--spring.config.name=none` (no mode set) | report-only, `off` warning |
  | `--vaadin.content-security-policy=warn` | report-only |
  | `--vaadin.contentSecurityPolicy=WARN` | report-only |
  | `--vaadin.contentSecurityPolicy=bogus` or empty | Vaadin fails at startup with its own error |

- Not tested: war deployment, where the PR enforces the strict policy because
  production mode is not known yet when the filter chain is built.

## War deployment (vaadin/flow#27765, checked 2026-12-08)

This branch builds the same application as a war, for a standalone servlet
container, to check the path where Spring Security builds its filter chain
before Vaadin has a `Lookup` or an `ApplicationConfiguration`. With Spring
Boot's embedded server both exist by then; in a war they do not ("Lookup
instance is not found" at debug level).

Changes against `repro/csp-spring-security-nonce`:

- `pom.xml`: `war` packaging, `spring-boot-starter-tomcat-runtime` as
  `provided`, `spring-boot-web-server` for `SpringBootServletInitializer`,
  `vaadin-dev` no longer optional (so a development mode war has it), and the
  frontend goal is the property `frontend.goal` (`build-frontend` by default,
  `prepare-frontend` for development mode).
- `Application` extends `SpringBootServletInitializer`.
- `CustomRoutePathConfig` (profile `custom-route-path`): a `RoutePathProvider`
  bean that serves `LoginView` at `/signin` instead of `/login`.

Steps, with a standalone Tomcat 11 (checked with 11.0.29):

```
./mvnw clean package -DskipTests                                   # production mode war
./mvnw clean package -DskipTests -Dfrontend.goal=prepare-frontend  # development mode war
```

Deploy `target/spring-skeleton-1.0-SNAPSHOT.war` and pick the case as a Spring
profile of the container, for example
`CATALINA_OPTS="-Dspring.profiles.active=configurer"` (add
`custom-route-path` for the login path case). The browser tests run against
it with `-Dlocal.server.port=<port>`, since `MainView` reads that property
for the image URL and a standalone Tomcat does not set it.

### Results

- Production mode war: `CspCaseIT` 19 of 19 pass, as with the jar.
- Development mode war, case `configurer`: the strict configurer policy is
  sent as an enforced `Content-Security-Policy`, while Vaadin's own policy
  is report-only. The jar sends both as report-only in development mode.
- Not caused by #27765, also on `main`: with `loginView(LoginView.class)` and
  the `custom-route-path` profile, the war sends a user who is not logged in
  to `/login`, where Vaadin shows "Could not navigate". The jar sends them to
  `/signin`. When the filter chain is built in a war, there is no `Lookup`,
  so `RouteUtil.resolve` falls back to `DefaultRoutePathProvider` and does
  not use the bean. No open issue covers this; vaadin/flow#27133 (a war
  without Spring Boot, with `ContextLoaderListener`) has the same root cause.

## Running

The Flow version is `25.5-SNAPSHOT` (Flow `main`). Install the PR branch of
Flow first, including `flow-client`. #27471 is merged into `main`, so `main`
is enough for the first 13 cases. The report-only cases need
`feat/csp-warn-report-only` (vaadin/flow#27612), which also has #27471:

```
cd <flow>
git checkout feat/csp-warn-report-only
mvn install -DskipTests -pl flow-bom,flow-server,flow-client,flow-build-tools,flow-push,flow-data,flow-html-components,flow-lit-template,flow-polymer-template,flow-react,flow-dnd,flow-webpush,flow-plugins/flow-plugin-base,flow-plugins/flow-maven-plugin,vaadin-dev-server,vaadin-spring,flow-devloop-daemon -am
```

A newer remote `25.5-SNAPSHOT` can win over a local install. To be safe,
install the branch with its own version (`mvn versions:set
-DnewVersion=25.5.csp-ro-SNAPSHOT -DprocessAllModules` in a separate
worktree) and run the reproducer with `-Dflow.version=25.5.csp-ro-SNAPSHOT`.
That is how the results above were made.

If the build fails with `Provider ... FeatureFlagProvider not found`, a broken
local install of a component snapshot is in `~/.m2`. Run with a separate local
repository that reads the rest from `~/.m2`:
`-Dmaven.repo.local=<dir> -Dmaven.repo.local.tail=$HOME/.m2/repository`.
`maven.repo.local.tail` and the `MAVEN_ARGS` variable need Maven 3.9, but the
wrapper is Maven 3.8.4, which ignores them without a message and then runs a
`25.5-SNAPSHOT` from `~/.m2`. Use `mvn` 3.9 instead of `./mvnw` for these
runs.

Run one case by hand, then open http://localhost:8080/:

```
./mvnw spring-boot:run -Dcsp.case=configurer   # development mode
```

To run one case by hand in production mode, build the jar, then start it with
the case as the Spring profile. The `build-frontend` goal runs in the normal
build, so the jar has the production bundle. `-Dcsp.case` does not work with
`java -jar`: use `--spring.profiles.active=<case>` with the same names. The jar
can be started again with another case, without a new build. Add
`--server.port=<port>` to use another port.

```
./mvnw package -DskipTests
java -jar target/spring-skeleton-1.0-SNAPSHOT.jar --spring.profiles.active=warn-vaadin-only
```

Run the tests of one case (production mode, Playwright with headless Chromium;
`it.port` and `it.jmxPort` change the ports, default 8080 and 9001):

```
./mvnw -Pit verify -Dcsp.case=configurer
```

`CspCaseIT` checks the case the application was started with. Every case
needs its own run.

`CspDevModeIT` checks the report-only cases (and `configurer-warn`) in
development mode. It is skipped in the runs above. Start the application in
one terminal, then run the test in another:

```
./mvnw spring-boot:run -Dcsp.case=warn-vaadin-only
./mvnw -Pit failsafe:integration-test failsafe:verify -Dit.test=CspDevModeIT -Dit.devMode=true -Dcsp.case=warn-vaadin-only
```

Call the failsafe goals directly, not the `verify` phase: the phase would
build the production bundle and start another application. The test prints the
violation events with the source file and line of each one.

To run with Vite instead of the dev bundle, start the application with hot
deploy. This creates `package.json`, `node_modules`, `vite.config.ts` and other
files in the project, so use a separate copy of the project (for example a
`git worktree`):

```
./mvnw spring-boot:run -Dcsp.case=configurer-warn-report-only -Dspring-boot.run.arguments=--vaadin.frontend.hotdeploy=true
```

Wait until http://localhost:8080/ loads (the first page waits for Vite), then
run the test as above.

To test with a dev bundle that the application builds itself (instead of the
prebuilt one), use a separate copy of the project, add a frontend file that
the prebuilt bundle does not have, and delete the old bundles before each
change of the Flow version:

```
echo "window.forceDevBundle = true;" > src/main/frontend/force-dev-bundle.js
# add @JsModule("./force-dev-bundle.js") to MainView
rm -rf target/dev-bundle src/main/bundles/dev.bundle
./mvnw spring-boot:run -Dcsp.case=configurer-warn
```

The log then says "Frontend import Frontend/force-dev-bundle.js is missing
from the bundle" and "Development frontend bundle built".
