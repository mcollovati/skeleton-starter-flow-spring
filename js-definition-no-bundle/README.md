# JS definitions without a bundle build (vaadin/flow#27884)

An application with no JavaScript of its own. Its only JavaScript comes from
`plain-addon`, an add-on that moved from `executeJs(String)` to
`@JsDefinition` and has nothing else that needs a bundle: no `@JsModule`, no
npm packages, no `@JsDefinitionImport`.

Before the add-on used definitions, such an application needed no bundle
build: development mode used the pre-compiled dev bundle and the production
build used the pre-compiled production bundle. With definitions, both build a
bundle, only to put the add-on's functions in it.

vaadin/flow#27884 plans to keep the old behavior when the CSP mode is `off`:
JavaScript that the bundle lacks is sent as a string, as before. The cases
here check plan steps 3, 4 and 5, which the prototype vaadin/flow#27889
covers:

- step 3: development mode does not build a dev bundle for such definitions
  when the CSP mode is `off`;
- step 4: the build setting `vaadin.reuse.production.bundle`
  (`reuseProductionBundle`) never builds a production bundle, and fails when
  the application needs one;
- step 5: an application built with that setting refuses to start with the
  CSP mode `warn` or `strict`.

Steps 1, 2 and 6 for definitions that the bundle lacks are checked in
[`js-definition-reachability`](../js-definition-reachability/README.md).

## The add-on

`com.acme.plain.PlainBox`, a component whose methods use:

| Case | What | Definition |
|---|---|---|
| P1 | element call | `PlainJs.mark` |
| P2 | element call with a result | `PlainJs.twice` |
| P3 | page call, reports `this` | `PlainPageJs.markThis` |
| P4 | filter snippet | `PlainSnippets.isKey` |
| P5 | event data snippet | `PlainSnippets.keyWith` |
| P6 | initializer snippet | `PlainSnippets.initializer` |
| P7 | `@DomEvent` filter and `@EventData` | `PlainKeyEvent` |
| P8 | snippet passed to a call | `PlainJs.callWith` + `PlainSnippets.marker` |

Each expression has a marker comment (`// P1-js` and so on), so the test can
find it in the UIDL responses when it is sent as a string.

The view `NoBundleView` (route `""`) has one row per case: a target, a Run
button, a result and a verdict. P4, P5 and P7 need a key press on the target
(`x`, any key, `u`). Below each row are what Run does, what to expect, and
how the JavaScript gets to the browser in the setup that runs now: as a
string (then the UIDL response has the marker comment), from the bundle, or
from the frontend development server. The verdict (`VerdictJs`) turns green
("PASS: as expected") when the target and the result show what is expected,
and red ("FAIL: differs") when they still differ two seconds after Run or a
key press.

### Menu and help

Every page has a menu on the left (`MainLayout`), which lists the pages of
the profiles that are on. The "? Help for this page" button opens a help
dialog: how the application runs now (`Setup`: production or development
mode, CSP mode, the frontend development server, whether
`app/src/main/bundles` has a development bundle, and the profiles), the
groups of cases of the page, and the setups that cover them, with the
commands to build and start each one. The dialog marks the setup that runs
now. The pages implement `PageHelp`; the common setups and commands are in
`Setups`, and the needs-* pages share `NeedsHelp`.

- `/`: P1-P8 with verdicts.
- `/hot`: H1, H2 and H4, each with the JavaScript the class declares now,
  read by reflection, so a reload after a hotswap shows the new text. No
  verdict, as the expected text changes with each edit.
- `/import-forms`: one row per form with its JavaScript and the startup log
  list it must be in. Nothing runs there; the result is in the log.
- `/string-fallback`: FB1 with a Run button and a verdict.
- `/needs-*`: the page shows the result of its call; the help says which.

The "sent as a string" line of the page assumes that a development bundle of
the project has the add-on's JavaScript, as one that a `warn` or `strict`
run made does. A bundle from elsewhere may lack it; the startup log tells.

`VerdictJs` is a definition of the application like any other, so the
startup log lists it too, and with CSP off and no project bundle it is sent
as a string. It has no marker comment, so `NoBundleIT` does not count it.

## The application profiles

- `production`: runs `build-frontend` of `flow-maven-plugin`. The platform's
  `vaadin-maven-plugin` would ignore `vaadin.reuse.production.bundle` until
  the platform is built with the new Flow: its plugin descriptor lists only
  the parameters that Flow had then. Without it the application runs in
  development mode.
- `development`: runs the tests against development mode.
- `seed`: builds the application without the add-on (`NoBundleView` left
  out, `SeedView` in its place), so that the bundle it makes has this
  Flow's client but none of the add-on's JavaScript. The `*-project-*` runs
  then reuse that bundle. They are needed while the pre-compiled bundles of
  the nightly platform do not match the Flow under test.
- `it`: starts the application, runs `NoBundleIT` and stops it.
- `needs-import`, `needs-requires-bundle`, `needs-relative-import`,
  `needs-package-import`: add a route with a definition that needs a bundle:
  `@JsDefinitionImport`, `@JsExpression(requiresBundle = true)`, a dynamic
  `import()` of a `./` path, and one of an npm package name (`lit`). `needs-requires-bundle` compiles only with vaadin/flow#28107
  (or the prototype #27889).
- `requires-bundle`, `requires-bundle-control`: the cases of
  vaadin/flow#28107, see below.
- `build-csp`: on when `-Dbuild.csp=off|warn|strict` is given. Sets the
  `contentSecurityPolicy` build setting of `flow-maven-plugin`
  (vaadin/flow#28173). Without it, the build uses the default.
- `security`: Spring Security with
  `VaadinSecurityConfigurer.contentSecurityPolicy()` (`src/security`).

`NoBundleIT` checks that each case works. With `-Dit.strings=true` it also
checks that each expression is in a UIDL response, so it was sent as a
string. With `false`, it checks that it was not, so it ran from the bundle.

## Running

Install Flow with the change into a local repository first, including
`flow-client` and the Maven plugin:

```
mvn install -DskipTests -pl flow-server,flow-client,flow-build-tools,flow-data,flow-html-components,flow-polymer-template,vaadin-spring,vaadin-dev-server,flow-plugins/flow-maven-plugin -am
```

Then, from this folder:

```
VAADIN_VERSION=25.5-SNAPSHOT scripts/no-bundle-cases.sh
```

The script header lists the runs. Logs are in `cases-no-bundle/`.

| Run | Build | CSP | Expected |
|---|---|---|---|
| `dev-off` | development mode | off | no dev bundle build, no Vite; all cases pass as strings |
| `dev-strict` | development mode | strict | a dev bundle is built; all cases pass from the bundle |
| `dev-project-off` | a dev bundle that a `-Pseed` run made, then development mode | off | no new build; all cases pass as strings |
| `prod-off` | `-Pproduction -Dbuild.csp=off` | off | since vaadin/flow#28173: no bundle build; all cases pass as strings (before: a bundle is built) |
| `prod-strict` | `-Pproduction -Dbuild.csp=strict` | strict | a bundle is built; all cases pass from the bundle |
| `reuse-off` | `-Pproduction -Dvaadin.reuse.production.bundle=true` | off | no bundle build; all cases pass as strings |
| `reuse-project-off` | a forced `-Pseed` build, then the reuse build | off | the project bundle is reused; all cases pass as strings |
| `reuse-warn` | the same | warn | the application refuses to start |
| `reuse-strict` | the same | strict | the application refuses to start |
| `reuse-force` | reuse + `-Dvaadin.force.production.build=true` | | the build fails |
| `reuse-needs-*` | reuse + a `needs-*` profile | | the build fails |
| `needs-*` | `-Pproduction` + a `needs-*` profile | | the build passes |

## Results

### Baseline (2026-12-17, main 25.5-SNAPSHOT with vaadin/flow#27885, without #27889)

```
dev-off      Tests run: 9, Failures: 7  [A development mode bundle build is needed]
dev-strict   Tests run: 9, Failures: 0
prod-off     Tests run: 9, Failures: 0  [A production mode bundle build is needed]
reuse-off    Tests run: 9, Failures: 7  [A production mode bundle build is needed]
```

This is the problem of the issue. Development mode builds a dev bundle
("Detected JavaScript that the bundle does not carry, declared by:
com.acme.plain.PlainJs, ...") and the production build builds a bundle,
only for the add-on's definitions. Nothing is sent as a string, so the
UIDL checks of `dev-off` and `reuse-off` fail. `reuse-off` builds a bundle
because the setting does not exist yet. (The `dev-strict` row of this run
reused the dev bundle of `dev-off`. The script now deletes
`app/target/dev-bundle` between runs.)

### vaadin/flow#27889 792d236463 (2026-12-17, merged with main after #27885)

Flow from the PR head, on the 25.5 nightly platform
(`VAADIN_VERSION=25.5-SNAPSHOT`):

```
dev-off                      Tests run: 9, Failures: 7  [A development mode bundle build is needed]
dev-strict                   Tests run: 9, Failures: 0  [A development mode bundle build is needed]
dev-project-off              Tests run: 9, Failures: 0  [A development mode bundle build is not needed]
prod-off                     Tests run: 9, Failures: 0  [A production mode bundle build is needed]
prod-strict                  Tests run: 9, Failures: 0  [A production mode bundle build is needed]
reuse-off                    Tests run: 9, Failures: 4  [A production mode bundle build is not needed]
reuse-project-off            Tests run: 9, Failures: 0  [A production mode bundle build is not needed]
reuse-warn                   OK: refused to start
reuse-strict                 OK: refused to start
reuse-force                  build failed [can not both be set]
reuse-needs-import           build failed [... reuse the existing one with 'reuseProductionBundle']
reuse-needs-requires-bundle  build failed [the same]
reuse-needs-relative-import  build failed [the same]
reuse-needs-package-import   build failed [the same]
needs-import                 build passed
needs-requires-bundle        build passed
needs-relative-import        build passed
needs-package-import         build passed
```

All as expected. The two failures come from the test setup, not from the PR:

- `dev-off`: the definitions no longer need a dev bundle ("The bundle does
  not carry JavaScript declared by com.acme.plain.PlainJs, ... which is sent
  to the browser as a string instead"), but the nightly pre-compiled dev
  bundle is older than the nightly combo box jar ("Detected changed content
  for frontend files: vaadin-combo-box/comboBoxConnector.ts"). With a dev
  bundle of the same Flow (`dev-project-off`) nothing is built and every
  case runs as a string.
- `reuse-off`: P4, P5, P6 and P8 (the snippets) fail in the browser with
  "@v-fn 'body' must be a string". The nightly pre-compiled production
  bundle has the client of main, which does not know the new `src` form of
  `@v-fn`. A released `vaadin-prod-bundle` is built with the same Flow, so
  this only happens when Flow and the pre-compiled bundle differ. With a
  project bundle of the same Flow (`reuse-project-off`) every case works.

The startup refusal:

> The application was built with 'vaadin.reuse.production.bundle', so its
> production bundle may lack JavaScript of @JsDefinition interfaces that is
> then sent to the browser as a string. That does not work with the Content
> Security Policy mode 'strict'. Build the application without
> 'vaadin.reuse.production.bundle', or set 'contentSecurityPolicy' to 'off'.

Mixing Flow 25.5 with the 25.4.0-rc5 platform does not help: the bundles of
the platform then lack the `react-router` version of Flow 25.5, so a bundle
is built anyway.

## The development bundle check of vaadin/flow#28105

vaadin/flow#28105 is the part of #27889 for development mode without the
frontend development server. When the CSP mode is `off`, the development
bundle is not rebuilt only because it lacks JavaScript that the server can
send as a string. With `warn` or `strict`, it is rebuilt as before. The PR
reads the mode at startup from the application configuration (Spring
properties included) and from the init parameters of the servlets.

JavaScript that only works from the bundle is always a reason to rebuild: a
definition with `@JsDefinitionImport`, a module definition, and JavaScript
with `import.meta` or with an `import(` that is not a literal absolute path
or `http:`, `https:`, `data:` or `blob:` URL.

### Cases

`scripts/no-bundle-cases.sh` (see its header for all runs):

| Run | CSP | Expected |
|---|---|---|
| `dev-off` | off | no dev bundle build, P1-P8 sent as strings |
| `dev-warn`, `dev-strict` | warn, strict | a dev bundle is built, nothing sent as a string |
| `dev-hotdeploy-off`, `dev-hotdeploy-strict` | off, strict | the frontend development server serves everything |
| `bundled-import-forms` | off | a project dev bundle with P1-P8, then the `import-forms` profile: the startup log lists each F* definition as a reason to rebuild and each S* one as sent as a string |
| `bundled-fallback-off` | off | the same project dev bundle, then the `string-fallback` profile: the `@JsStringFallback` interface does not cause a rebuild, the string is sent |
| `bundled-fallback-warn`, `bundled-fallback-strict` | warn, strict | the same: the dev bundle is rebuilt for the fallback interface, and the call runs from it |

The CSP mode reaches the application as a Spring argument
(`--vaadin.contentSecurityPolicyOverride=...` since vaadin/flow#28172, before
that `--vaadin.contentSecurityPolicy=...`), so these runs also check that the
dev bundle check finds a mode set through Spring. For an older Flow, add
`-Dit.cspProperty=contentSecurityPolicy`. A production build gets the mode
from `-Dbuild.csp` (profile `build-csp`, see below).

The forms of `import-forms` (`ImportFormsView`):

| Case | JavaScript | Expected |
|---|---|---|
| F1 | `import('./plain-import.js')` | rebuild |
| F2 | `import('lit')` | rebuild |
| F3 | `import(/* @vite-ignore */ $0)`, a computed path | rebuild |
| F4 | `$0.replace(/'/g, '')` before `import('lit')`: the quote hid the import from the first version of the check | rebuild |
| F5 | `import.meta.url` | rebuild |
| F6 | `import('lit')` only in a comment | rebuild (the check errs on the side of the bundle) |
| F7 | one method with no import, one with `import('lit')` | rebuild for the second; the first is in the strings list |
| F8 | `@EventData("(import('lit'), event.type + '-F8')")` | rebuild |
| S1-S4 | `import()` of `/VAADIN/s1.js`, `https://...`, `data:...`, `//cdn...` | sent as strings |
| S5 | `myimport.meta`, no import | sent as a string |

`scripts/hotswap-cases.sh` runs `HotView` (route `/hot`) in the Vaadin dev
loop with the development bundle, and changes its definitions. A pure
redefine (`apply --no-restart`) is what an IDE hotswap does: it goes through
`JsDefinitionHotswapper`. See the script header for each step.

| Case | CSP | Change | Expected |
|---|---|---|---|
| H1 | off | the text of a function that can run as a string | pure redefine: no warning, the new text runs as a string |
| H2 | off | the function gets `import('./plain-import.js')` | pure redefine: a warning, the call fails in the browser; restart: the dev bundle is rebuilt and the call works |
| H4 | off | an `@EventData` value | pure redefine: the new value works |
| H3 | strict | as H1 | pure redefine: a warning that the call finds no function and a restart rebuilds the bundle, and the call fails; restart: rebuilt, works |

### Results (2026-12-22, vaadin/flow#28105 acaf60d1a0)

Flow from the PR head, on the 25.5 nightly platform.

`scripts/no-bundle-cases.sh`, the default runs: all as expected.

```
dev-off                  Tests run: 9, Failures: 0  [A development mode bundle build is not needed]
dev-warn                 Tests run: 9, Failures: 0  [A development mode bundle build is needed]
dev-strict               Tests run: 9, Failures: 0  [A development mode bundle build is needed]
dev-hotdeploy-off        Tests run: 9, Failures: 0  [Vite started]
dev-hotdeploy-strict     Tests run: 9, Failures: 0  [Vite started]
bundled-import-forms     Tests run: 9, Failures: 0  [A development mode bundle build is needed] forms: all forms as expected
bundled-fallback-off     Tests run: 1, Failures: 0  [A development mode bundle build is not needed] fallback: kept, listed as a string
bundled-fallback-warn    Tests run: 1, Failures: 0  [A development mode bundle build is needed] fallback: rebuilt for it
bundled-fallback-strict  Tests run: 1, Failures: 0  [A development mode bundle build is needed] fallback: rebuilt for it
prod-off                 Tests run: 9, Failures: 0  [A production mode bundle build is needed]
prod-strict              Tests run: 9, Failures: 0  [A production mode bundle build is needed]
needs-import             build passed
needs-relative-import    build passed
needs-package-import     build passed
```

`dev-off` builds nothing now: the nightly pre-compiled dev bundle matches
this Flow, unlike on 2026-12-17. For the same reason the `-Pseed` run of
`dev-project-off` builds nothing either and saves no project bundle, so the
`bundled-*` runs make their project bundle with a `dev-strict` run instead.

The `js-definition-reachability` runs of `scripts/27884-cases.sh` (`off`,
`warn`, `strict`, `uses-fix-off`, `uses-fix-strict`, production mode) all
pass on the same Flow: 37 tests, 1 skipped, in each. S16 (a definition used
only through reflection, with `import('./acme-module.js')`) is sent as a
string with `off` and fails in the browser, as the PR describes.

`scripts/hotswap-cases.sh`: all steps as expected.

```
== H1 off, plain apply
   loop: restart: frontend imports changed (HotView$HotStringJs): @JsModule and friends are read at startup (dev bundle rebuild)
   app: A development mode bundle build is not needed
   page: OK (h1=H1:v2)
== H1 off, pure redefine
   page: OK (h1=H1:v3)
== H2 off, pure redefine
   app: The JavaScript declared by hot.HotView$HotImportJs is not the JavaScript the frontend bundle carries. [...]
   page: OK (h2=h2:not run)
== H2 off, restart
   app: Detected JavaScript that the bundle does not carry, declared by: hot.HotView$HotImportJs
   page: OK (h1=H1:v3,h2=H2:imported:v2)
== H4 off, pure redefine
   page: OK (h4=H4:v2)
== H3 strict, pure redefine
   app: The JavaScript declared by hot.HotView$HotStringJs is not in the development bundle. The Content Security Policy mode does not allow sending it as a string, so a call made through the definition finds no function. Restart the application, which rebuilds the bundle with it, [...]
   page: OK (h1=h1:not run)
== H3 strict, restart
   app: Detected JavaScript that the bundle does not carry, declared by: hot.HotView$HotStringJs
   page: OK (h1=H1:v4,h2=H2:imported:v2,h4=H4:v2)
```

Finding (fixed in 63027580eb, see below): the dev loop restarts the
application for every change of a
`@JsExpression`, `@EventData` or `@DomEvent` filter, also when the CSP mode
is `off` and the JavaScript can run as a string (H1 plain apply).
`DevLoopRedefiner.frontendDependencies` (vaadin-dev-server) counts them as
frontend imports. The restart builds nothing, so the result is right, but
with the dev loop the change takes a restart instead of a hotswap. An IDE
hotswap does not have this problem.

### Results (2026-12-22, vaadin/flow#28105 63027580eb)

The PR head after bcc7cdf512 ("fix: let the dev loop hotswap JavaScript that
runs as a string") and a merge of main. `scripts/no-bundle-cases.sh`: the
same 14 runs, all as expected, with the same results as on acaf60d1a0.

`scripts/hotswap-cases.sh` now also checks, for each apply, whether the dev
loop found changed frontend imports (which makes a plain apply restart), and
has two more steps: H4 with a plain apply (`off`) and H3 with a plain apply
(`strict`). All steps as expected:

```
== H1 off, plain apply
   loop: hot-reload: redefineClasses(4); onHotswap completed=true
   frontend imports changed: no (as expected)
   page: OK (h1=H1:v2)
== H1 off, pure redefine
   frontend imports changed: no (as expected)
   page: OK (h1=H1:v3)
== H2 off, pure redefine
   loop: redefine applied but frontend imports changed (HotView$HotImportJs) [...]
   app: The JavaScript declared by hot.HotView$HotImportJs is not the JavaScript the frontend bundle carries. [...]
   frontend imports changed: yes (as expected)
   page: OK (h2=h2:not run)
== H2 off, restart
   app: Detected JavaScript that the bundle does not carry, declared by: hot.HotView$HotImportJs
   page: OK (h1=H1:v3,h2=H2:imported:v2)
== H4 off, pure redefine
   frontend imports changed: no (as expected)
   page: OK (h4=H4:v2)
== H4 off, plain apply
   loop: hot-reload: redefineClasses(4); onHotswap completed=true
   frontend imports changed: no (as expected)
   page: OK (h4=H4:v3)
== H3 strict, pure redefine
   app: The JavaScript declared by hot.HotView$HotStringJs is not in the development bundle. [...]
   frontend imports changed: yes (as expected)
   page: OK (h1=h1:not run)
== H3 strict, restart
   page: OK (h1=H1:v4,h2=H2:imported:v2,h4=H4:v3)
== H3 strict, plain apply
   loop: restart: frontend imports changed (HotView$HotStringJs) [...]
   app: Detected JavaScript that the bundle does not carry, declared by: hot.HotView$HotStringJs
   frontend imports changed: yes (as expected)
   page: OK (h1=H1:v5)
```

With `off`, a plain apply of JavaScript that can run as a string (H1, H4) is
now a hotswap, as with an IDE. JavaScript that needs the bundle (H2), and
every change with `strict` (H3), still restart.

## requiresBundle of vaadin/flow#28107

Profiles `requires-bundle` (route `/requires-bundle`),
`requires-bundle-control` (`/requires-bundle-control`) and
`requires-bundle-hot` (`/requires-bundle-hot`), run by
`scripts/requires-bundle-cases.sh` with `RequiresBundleIT` and `HotswapIT`.

Each expression reads `VITE_ENABLED`, a constant of the `define` section of
Flow's Vite configuration. The build replaces it with `true`, and the
browser does not know it: from the bundle the box shows `RBn:true`, as a
string the browser throws `ReferenceError: VITE_ENABLED is not defined`.

| Case | What | Expected |
|---|---|---|
| RB1 | `@JsExpression(requiresBundle = true)` | with `off`, the dev bundle is rebuilt for it; `RB1:true` |
| RB2 | an unmarked method of the same interface | from the bundle too (no `RB2-js` in the UIDL) |
| RB3 | the attribute on a method inherited from an interface without `@JsDefinition` | `RB3:true` |
| RB0 | the RB1 JavaScript without the attribute (control) | with `off`, sent as a string and fails, in every version |
| H5 | dev loop, `off`: a plain apply of a changed function that has the attribute | restart, rebuild, the new text |
| H6 | dev loop, `off`: the attribute added on a definition that ran as a string | restart |
| H7 | the same, the attribute added in a parent interface in the same file | restart |
| H9 | the same, the parent interface in its own file | restart |
| H8 | the attribute added with `apply --no-restart` (as an IDE hotswap) | the server warns that a restart is needed |
| H10 | the same, the attribute added in a parent interface in its own file | the warning names the definition that extends it |
| H11 | a `@JsStringFallback` definition hotswapped with only a constant changed | no warning |
| H12 | `void blur();` (no `@JsExpression`) added to a `@JsStringFallback` interface, then removed | the dev loop does not fail inside, and recovers |
| H13 | an import of a missing module added with `apply --no-restart` | only the error about the module, no restart warning |

The attribute does not exist before #28107. For an older Flow the script
compiles the classes against #28107 (`COMPILE_MAVEN_ARGS`) and runs them on
the older Flow (`MAVEN_ARGS`), which ignores the attribute. The dev loop
compiles itself, so `rb-hotswap*` run only on #28107. The dev loop compiles
only `src/main/java`, so for those runs the script copies the views there and
removes them afterwards.

### Results (2026-12-22, 137f52acbe)

#28107 merged with the head of #28105 (the same code as the PR head
137f52acbe), against #28105 at 63027580eb:

| Run | #28105 | #28107 |
|---|---|---|
| `rb-dev-off` | RB1, RB2, RB3 FAIL: no rebuild, all sent as strings | pass: rebuilt for `BuildConstantJs`, `BuildConstantChildJs` |
| `rb-dev-strict` | pass | pass |
| `rb-control-off` | pass (RB0 fails as a string, as expected) | pass |
| `rb-prod-off` | pass | pass |
| `rb-hotswap` (H5) | not run | pass |
| `rb-hotswap-add` (H6-H9) | not run | H6, H7, H9 pass; **H8 FAILS** |

H8: after the attribute is added without a restart, the call finds no
function in the browser (the box stays «Not run»), and the server logs
nothing. The dev loop reports the change ("frontend imports changed"), but
`JsDefinitionHotswapper`, which an IDE hotswap goes through, does not: the
attribute changes neither the function id nor the generated text, which is
what it compares.

H9 passed in this run only because the H8 step before it had left the whole
view to be redefined, the definition that extends the parent included. Run
alone it fails, see below.

### Results (2026-12-22, a52b4b16b6)

#28107 at a52b4b16b6, which merges main with #28105 (1b853ef5a2), against
main at 1b853ef5a2:

| Run | main | #28107 |
|---|---|---|
| `rb-dev-off` | RB1, RB2, RB3 FAIL: no rebuild, all sent as strings | pass |
| `rb-dev-strict`, `rb-control-off`, `rb-prod-off` | pass | pass |
| `rb-hotswap` (H5) | not run | pass |
| `rb-hotswap-add` (H6-H11) | not run | H6, H7, H8, H10 pass; **H9 and H11 FAIL** |

- H8, H10: fixed. The server warns that the call needs a restart.
- H11: the hotswap of `HotFallbackJs`, which only changes a constant, logs
  that its JavaScript is not what the bundle carries. The new hotswap check
  computes the ids with `JsCall.functionId`, while the build gives a fallback
  call method the id of `JsStringFallbacks.functionId`, so the check never
  finds it. The warning comes again after a restart.
- H9: the dev loop redefines only `HotSeparateParent` and does not restart;
  the browser then reports `No JavaScript in the bundle for ...`. An
  interface without `@JsDefinition` is fingerprinted in full, with the
  function id, which `requiresBundle` does not change, and the definition
  that extends it is not fingerprinted again since its class did not change.
  Also fails when run right after startup.

### Results (2026-12-22, 946b29ff4f)

| Run | #28107 |
|---|---|
| `rb-dev-off`, `rb-dev-strict`, `rb-control-off`, `rb-prod-off` | pass |
| `rb-hotswap` (H5) | pass |
| `rb-hotswap-add` (H6-H12) | H6-H11 pass (H9 and H11 fixed); **H12 FAILS** |

H12: adding the method restarts, as the JVM can not add a method by
hotswap. Removing it again fails in the dev loop's fingerprint of the
interface, before the redefine: `JsStringFallbacks.functionId` reads
`@JsExpression` of a method that has none. The dev loop catches it and
restarts, so the page works again, but the reason it shows is the
NullPointerException:

```
redefine rejected: Cannot invoke "com.vaadin.flow.js.JsExpression.value()" because the return value of "java.lang.reflect.Method.getAnnotation(java.lang.Class)" is null; escalating to restart
```

### Results (2026-12-22, 1631feeea3)

All runs pass on #28107 at 1631feeea3 (`rb-dev-off`, `rb-dev-strict`,
`rb-control-off`, `rb-prod-off`, `rb-hotswap`, `rb-hotswap-add` with
H6-H12). H12: removing the method now restarts with the real reason
("attempted to delete a method"), without the NullPointerException.

### Results (2026-12-22, 1981088a74)

All runs pass on #28107 at 1981088a74, with H6-H13. H13 is new: an import of
a module that does not exist, added by an IDE hotswap, is told only by the
error about the module. At 1631feeea3 the server also warned that
`HotMissingImportJs` needs a restart, which a restart can not fix, as it
stops on the missing module too.

## The CSP mode of vaadin/flow#28172 and #28173

vaadin/flow#28172 replaces the runtime property `contentSecurityPolicy` with
`contentSecurityPolicyOverride`. vaadin/flow#28173 adds the
`contentSecurityPolicy` build setting: a production build writes it to the
build info file, the application runs with it in production mode, and the
override can change it only for a build with `warn`. With `off` (the
default) the production build makes no bundle for JavaScript that can be sent
as a string.

`scripts/csp-mode-cases.sh` starts the application once per setup. It checks
the `/mode` page with `ModeIT`: the mode the application runs with, the value
in the build info file, the policy header of the page, and M1 (a JavaScript
string, refused with `strict`). For the runs with the mode `off` or no
production bundle, `NoBundleIT` also checks that P1-P8 work and whether they
were sent as strings. Other runs expect the startup to stop with a message.

Production runs start the jar (`java -jar`), not `target/classes`: after the
build, only the jar has the build info file.

| Run | Setup | Expected |
|---|---|---|
| `md-default` | development mode, no property | `off`, no header, no dev bundle build, P1-P8 as strings; the build info has no mode |
| `md-strict` | `--vaadin.contentSecurityPolicyOverride=strict` | `strict`, report-only header, the dev bundle is rebuilt |
| `md-kebab` | `--vaadin.content-security-policy-override=warn` | `warn`, rebuilt |
| `md-upper` | `--vaadin.contentSecurityPolicyOverride=STRICT` | `strict` |
| `md-sysprop` | `-Dvaadin.contentSecurityPolicyOverride=warn` | `warn`, rebuilt |
| `md-old-arg`, `md-old-off`, `md-old-kebab`, `md-old-sysprop` | `contentSecurityPolicy` at runtime: `strict`, `off`, Spring spelling, system property | ignored: runs `off`, and a warning names the override |
| `md-old-override` | `-Dvaadin.contentSecurityPolicy=off` and the override `strict` | `strict`, with the warning |
| `md-bogus` | override `bogus` | the startup stops; the message names the override |
| `mp-default-none` | built without the setting, no override | `off`, no header, no production bundle build, P1-P8 as strings |
| `mp-default-off` | the same, override `off` | `off` |
| `mp-default-warn`, `mp-default-strict` | the same, override `warn` or `strict` | the startup stops: an `off` build allows only `off` |
| `mp-warn-none` | `-Dbuild.csp=warn` | `warn`, report-only, a bundle with P1-P8 |
| `mp-warn-off` | the same, override `off` | `off`, no header |
| `mp-warn-strict` | the same, override `strict` | `strict`, enforced header, M1 refused |
| `mp-strict-none`, `mp-strict-strict` | `-Dbuild.csp=strict`, no override or `strict` | `strict`, enforced |
| `mp-strict-off`, `mp-strict-warn` | the same, override `off` or `warn` | the startup stops: allows only `strict` |
| `mp-old-arg`, `mp-old-sysprop`, `mp-old-kebab` | built `strict`, `contentSecurityPolicy=strict` at runtime (argument, system property, `--vaadin.content-security-policy=STRICT`) | the same value as the build: `strict` |
| `mp-old-mismatch` | built `strict`, `-Dvaadin.contentSecurityPolicy=off` | the startup stops; the message names the build value and the override |
| `mp-old-default` | built without the setting, `-Dvaadin.contentSecurityPolicy=strict` | the startup stops |
| `mp-bogus-build` | `-Dbuild.csp=bogus` | the build fails with a message |
| `mp-cli` | `-Dvaadin.contentSecurityPolicy=strict` on the Maven command line | the build info gets `strict` (user property of the parameter) |
| `mp-control` | default build, profile `requires-bundle-control` | no production bundle; RB0 is sent as a string and fails (before #28173, a production build always made a bundle) |
| `ms-default-none` | profile `security`, default build | Spring Security sends its policy report-only, and warns about `off` |
| `ms-strict-none` | `security`, built `strict` | Spring Security enforces its policy |
| `ms-warn-strict` | `security`, built `warn`, override `strict` | enforced |
| `ms-warn-none` | `security`, built `warn` | report-only |

The dev loop scripts and `no-bundle-cases.sh` pass the mode with
`contentSecurityPolicyOverride` now. Their `prod-*` runs build with
`-Dbuild.csp`.

### War deployment (`scripts/war-cases.sh`, 2026-12-23, #28173 cfcd2ff181)

`scripts/war-cases.sh` checks `VaadinSecurityConfigurer.contentSecurityPolicy()`
in a war (profiles `production,security,war`) deployed as `ROOT.war` to an
external Tomcat 11.0.27, the Tomcat version of Spring Boot 4.2. In a war,
Spring Security builds the filter chain before the Vaadin configuration
exists, so the configurer reads the build info file and the override itself.
Each run records which path ran, from the debug log of the configurer: all
runs took the war path.

| Run | Setup | Result |
|---|---|---|
| `w-default-none` | built without the setting | `off`, report-only, the configurer warns about `off` |
| `w-warn-none` | built `warn` | `warn`, report-only |
| `w-strict-none` | built `strict` | `strict`, enforced |
| `w-warn-strict` | built `warn`, override `strict` as a system property | `strict`, enforced |
| `w-warn-strict-ctx` | the override as a Tomcat context parameter | `strict`, enforced |
| `w-warn-strict-env` | the override as `VAADIN_CONTENTSECURITYPOLICYOVERRIDE` | `strict`, enforced |
| `w-old-same` | built `strict`, `-Dvaadin.contentSecurityPolicy=strict` | `strict`, enforced |
| `w-old-default` | built without the setting, `-Dvaadin.contentSecurityPolicy=strict` | the deployment fails with the message |
| `w-strict-off` | built `strict`, override `off` | **the war deploys**, and every request gets HTTP 500 with the message |

`w-strict-off` differs from the Spring Boot jar (`mp-strict-off`), where the
startup stops. The override is checked against the build mode only when the
Vaadin servlet creates its deployment configuration. The jar does that at
startup (load-on-startup). In the war, the servlet was first initialized by
the first request, so Tomcat deployed the application, and the error shows
only then. `w-old-default` fails the deployment, because the application
configuration checks `contentSecurityPolicy` when the servlet context starts.

### Results (2026-12-23, #28173 cfcd2ff181, after the review)

The review asked for a user property of the build setting and a new rule
for `contentSecurityPolicy` at runtime: the value is only a copy of the build
value, so it is never used. The expected results of `md-old-*`, `mp-old-*` and
`mp-cli` changed with it, and `md-old-override`, `mp-old-kebab`,
`mp-old-mismatch` and `mp-old-default` are new. All 35 runs pass.

| Run | Result |
|---|---|
| `md-old-arg`, `md-old-off`, `md-old-kebab`, `md-old-sysprop` | start with `off`; a warning says the value has no effect in development mode and names the override |
| `md-old-override` | `contentSecurityPolicy=off` and the override `strict`: runs `strict`, with the warning |
| `mp-old-arg`, `mp-old-sysprop`, `mp-old-kebab` | built `strict`, the same value at runtime (also `STRICT` in the Spring spelling): runs `strict`, enforced |
| `mp-old-mismatch` | built `strict`, `-Dvaadin.contentSecurityPolicy=off`: stops; the message names the build value, the build setting and the override |
| `mp-old-default` | built without the setting, `-Dvaadin.contentSecurityPolicy=strict` (a 25.4 setup): stops with the same message |
| `mp-cli` | `-Dvaadin.contentSecurityPolicy=strict` on the Maven command line: the build info gets `strict` |

The other runs give the same results as on b7dd17bdea.

### Results (2026-12-22, #28173 b7dd17bdea)

All 30 runs pass.

- Development mode follows the override in every spelling, and the dev
  bundle check reads it: `warn` and `strict` rebuild the dev bundle.
- The former property stops the startup in both modes, also with `off`, as
  a Spring argument, in the Spring spelling and as a system property. The
  message names the build setting and the override.
- Production mode runs with the mode of the build, and the override rules
  (`off` only `off`, `strict` only `strict`, `warn` any) hold. The message
  says which mode the build allows.
- A build without the setting writes `off` and makes no production bundle:
  P1-P8 are sent as strings and work. RB0 (`mp-control`) fails in
  production mode, as the build makes no bundle: the behaviour change the PR
  lists under risks.
- `VaadinSecurityConfigurer.contentSecurityPolicy()` follows the build mode
  in a Spring Boot jar: enforced for `strict` without an override.
- `mp-cli`: `-Dvaadin.contentSecurityPolicy=strict` on the command line has no
  effect (the build info gets `off`). The new `contentSecurityPolicy` mojo
  parameter has no user property, unlike `forceProductionBuild`, so it can
  only be set in the plugin configuration.

### Results (2026-12-22, #28172 8611582fdc and main 6a2533d51e)

The same script, for comparison:

- #28172 alone: all `md-*` runs and `mp-old-*` pass (the old message names
  only the override). The other `mp-*` and `ms-*` runs fail as expected:
  there is no build setting, the build info has no mode, production mode
  takes the override as it is, and a production build always makes a
  bundle, so P1-P8 are not sent as strings (`mp-default-*`).
- main: only `md-default` passes. Main ignores the override (`md-strict`
  runs with `off`), starts with the former property, and has no build
  setting. The `ms-*` warning check looks for the new text, so it says `no`
  on main.
