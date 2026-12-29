# Reproducer: CSS imported with `?inline` is also applied to the document

Issue: [vaadin/flow#28210](https://github.com/vaadin/flow/issues/28210).
Fix: [vaadin/flow#28211](https://github.com/vaadin/flow/pull/28211).

A `@JsModule` file imports CSS with `?inline`, to use it in its shadow root.
Flow also adds the CSS file to the generated imports, without `?inline`. Vite
then applies the styles to the whole page.

## Manual steps

1. `mvn spring-boot:run`, or
   `mvn spring-boot:run -Dspring-boot.run.arguments=--vaadin.frontend.hotdeploy=true`
2. Open http://localhost:8080/ and select a case. The text of each paragraph
   says which color it must have.

In "The case of the issue" on 25.4.1, the paragraph outside the component is
red. It must be black.

## Automated test

```
mvn clean verify -Pit
```

This tests a production build. For the other modes, add:

- development bundle: `-Dfrontend.build.phase=none`
- hot deploy: `-Dfrontend.build.phase=none
  -Dspring-boot.run.arguments=--vaadin.frontend.hotdeploy=true`

`InlineCssIT` uses Playwright for Java, which downloads its own browser on the
first run. For another port, set the `PORT` environment variable and
`-Dit.base.url=http://localhost:<port>/`.

## Results

2026-12-29. "25.4.1 + fix" is Vaadin 25.4.1 where only `flow-build-tools` is
replaced, by 25.4.1 with the two commits of the pull request (`8d5b517aff`,
`e26c4d5923`). The results are the same in the three modes.

| Case | CSS must apply to | 25.4.1 | 25.4.1 + fix |
|---|---|---|---|
| `issue` | component | **also the document** | pass |
| `typescript` | component | **also the document** | pass |
| `nested`: the workaround of the issue | component | pass | pass |
| `plain`: import without `?inline` | document | pass | pass |
| `plain-then-inline`: both imports of one file | both | pass | pass |
| `inline-then-plain`: both imports of one file | both | pass | pass |
| `css-import`: `@CssImport` and `?inline` | both | pass | pass |
| `unused-theme`: file in `themes/`, value not used | nothing | **also the document** | pass |

Development bundle, when the application is started again. These were
tested without the `unused-theme` case, which causes a build on every start
(see below):

| Change before the start | Version | Result |
|---|---|---|
| none | 25.4.1 + fix | bundle not built again |
| edit of `my-element.css`, imported only with `?inline` | 25.4.1 + fix | bundle built again, new color shown |
| `flow-build-tools` changed from 25.4.1 to 25.4.1 + fix | 25.4.1 + fix | bundle **not** built again: the old bundle still has the bug |

The last row changes only `flow-build-tools`. A real upgrade changes the
Vaadin version too, which was not tested here. To build the bundle
again, delete `src/main/bundles` and `target/dev-bundle`.

## Regression: the bundle is built on every start

This happens with the fix when a CSS file under `themes/` is imported with
`?inline` and the value is not used, as in `unused-theme-element.js`. The
automated test does not check it.

Start the application three times with `mvn spring-boot:run`, without `clean`.
The log says if a "development mode bundle build is needed".

| Version | Start 1 | Start 2 | Start 3 |
|---|---|---|---|
| 25.4.1 | build | no build | no build |
| 25.4.1 + fix | build | **build** | **build** |

With the fix, the log of starts 2 and 3 says
`No hash info for 'themes/foo/themed.css'`.

Other CSS files that are not used do not have the problem: when Vite removes
them, `vite.generated.ts` still hashes them, but it skips `themes/`. To stop
the builds, remove `UnusedThemeView` and its link in `MainView`.

## Test the fix

1. In a clone of vaadin/flow:

   ```
   git switch --detach 25.4.1
   git fetch origin pull/28211/head
   git cherry-pick 8d5b517aff e26c4d5923
   ```

2. In `flow-build-tools/pom.xml`:
   - set the parent version to `25.4.1` and add an empty `<relativePath/>` to
     the parent
   - add `<version>25.4.1-pr-28211</version>` below the parent
   - replace `${project.version}` with `25.4.1` in the dependencies

   Then:

   ```
   mvn -f flow-build-tools/pom.xml install -Dmaven.test.skip=true
   ```

3. In this project:

   ```
   mvn clean verify -Pit -Dflow-build-tools.version=25.4.1-pr-28211
   ```
