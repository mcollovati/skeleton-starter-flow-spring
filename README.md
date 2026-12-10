# Manual Function/eval() overrides on Vaadin 25.4

Checks whether the manual strict-CSP approach that the 25.3 documentation
described still works on 25.4 (question in vaadin/docs#6882):

- a nonce listener (`IndexHtmlRequestListener` that sends
  `script-src 'nonce-...'` and puts the nonce on the scripts), and
- a script that overrides the `Function` constructor and `eval()` with
  functions collected in advance.

Vaadin 25.4.0-rc4, production build.

## The app

- `MainView` has three cases, each writes its result to a span:
  1. `executeJs()` with a string, sent from the server.
  2. An event data expression (`addEventData("event.button")`).
  3. `addon.js`, standing for the frontend file of an add-on, which calls
     `new Function('a', 'return a * 2')` and `eval('6 * 7')` itself. It is
     called through a declared `JsModuleInvokers` interface (`AddonJs`),
     which works in the `strict` mode.
- `content-security-policy.js` is the override script of the 25.3 docs. It
  installs the overrides only when the page has
  `<meta name="repro-overrides">`, so one build covers all cases.
- `ManualCspConfiguration` has the nonce listener of the 25.3 docs
  (`repro.manual-nonce=true`) and adds the meta tag (`repro.overrides=true`).

## Steps

```
mvn -Pproduction package
java -Dvaadin.contentSecurityPolicy=<mode> [-Drepro.manual-nonce=true] [-Drepro.overrides=true] -jar target/spring-skeleton-1.0-SNAPSHOT.jar
```

Open http://localhost:8080, click the three items, and look at the results
and the browser console.

## Results

| Case | Mode | Nonce listener | Overrides | executeJs string | Event data | Add-on `new Function` / `eval` |
|---|---|---|---|---|---|---|
| A0 | off | no | no | works | works | works (no policy) |
| A1 | off | yes | yes | works | works | works |
| A2 | off | yes | no | blocked by the browser | works | blocked (`EvalError`) |
| B0 | strict | - | no | server throws `ContentSecurityPolicyViolationException` | works | blocked (`EvalError`) |
| B1 | strict | - | yes | server throws `ContentSecurityPolicyViolationException` | works | works |

- **A1:** the full manual approach still works in the `off` mode. As before,
  each string the server sends needs an entry: the override logs the missing
  `functions.set(...)` line in the console, and the `executeJs` entry in
  `content-security-policy.js` was collected that way. The only console
  error left is the PWA service worker, which the minimal
  `script-src 'nonce-...'` policy of the old example blocks; that was the
  same before 25.4.
- **B1:** in the `strict` mode, the override script alone makes the add-on's
  frontend code work under Vaadin's enforced policy, with no console errors.
  It loads from the bundle, so it gets the nonce like the rest of the
  application.
- **B0/B1:** strings sent through a Vaadin API throw on the server in the
  `strict` mode before anything reaches the browser, so the overrides can't
  help with them.
- The event data expression worked in every case, without an entry.
