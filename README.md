# Spring Security nonce for the strict CSP mode (vaadin/flow#27471)

Reproducer for [vaadin/flow#27471](https://github.com/vaadin/flow/pull/27471),
"use Spring Security nonce for strict Content Security Policy" (branch
`feat/csp-spring-security-nonce`).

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

## Running

The Flow version is `25.5-SNAPSHOT` (Flow `main`). Install the PR branch of
Flow first, including `flow-client`:

```
cd <flow>
git checkout feat/csp-spring-security-nonce
mvn install -DskipTests -pl flow-bom,flow-server,flow-client,flow-build-tools,flow-push,flow-data,flow-html-components,flow-lit-template,flow-polymer-template,flow-react,flow-dnd,flow-webpush,flow-plugins/flow-plugin-base,flow-plugins/flow-maven-plugin,vaadin-dev-server,vaadin-spring,flow-devloop-daemon -am
```

A newer remote `25.5-SNAPSHOT` can win over a local install. To be safe,
install the branch with its own version (`mvn versions:set
-DnewVersion=25.5.csp-nonce-SNAPSHOT -DprocessAllModules` in a separate
worktree) and run the reproducer with `-Dflow.version=25.5.csp-nonce-SNAPSHOT`.
That is how the results above were made.

If the build fails with `Provider ... FeatureFlagProvider not found`, a broken
local install of a component snapshot is in `~/.m2`. Run with a separate local
repository that reads the rest from `~/.m2`:
`-Dmaven.repo.local=<dir> -Dmaven.repo.local.tail=$HOME/.m2/repository`.

Run one case by hand, then open http://localhost:8080/:

```
./mvnw spring-boot:run -Dcsp.case=configurer   # development mode
```

Run the tests of one case (production mode, Playwright with headless Chromium;
`it.port` and `it.jmxPort` change the ports, default 8080 and 9001):

```
./mvnw -Pit verify -Dcsp.case=configurer
```

`CspCaseIT` checks the case the application was started with. Every case
needs its own run.
