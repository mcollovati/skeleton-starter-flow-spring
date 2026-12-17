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
button and a result. P4, P5 and P7 need a key press on the target (`x`, any
key, `u`).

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
  `import()` of a `./` path, and one of an npm package name (`lit`). `needs-requires-bundle` compiles only with vaadin/flow#27889.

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
| `prod-off` | `-Pproduction` | off | a bundle is built; all cases pass from the bundle |
| `prod-strict` | `-Pproduction` | strict | the same |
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
