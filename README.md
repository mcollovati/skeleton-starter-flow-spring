# Build-time `productionMode` (vaadin/flow#28111)

Tests for [vaadin/flow#28111](https://github.com/vaadin/flow/pull/28111)
(part of [vaadin/flow#26161](https://github.com/vaadin/flow/issues/26161)).
With the PR, when the build info file (`flow-build-info.json`) has
`productionMode`, a different runtime value is ignored and Flow logs one error.
Without a build value, the runtime value is used as before.

The tests start the application once for each case and read what Flow uses:

- `app`: `ApplicationConfiguration.isProductionMode()`
- `servlet`: `DeploymentConfiguration.isProductionMode()` of the Vaadin servlet
- `errors`: the number of `BuildTimeProperties` error lines in the log

Each case writes its own build info file (`productionMode` `true`, `false`, or
no file) into a folder at the start of the class path, and sets runtime values
with system properties, `application.properties`, environment variables,
arguments, context parameters or servlet init parameters. No frontend build is
needed: the application stops when it has started.

## Projects

- The root project: Spring Boot. Cases in
  [`Cases.java`](src/test/java/org/vaadin/example/repro/Cases.java).
- [`plain-servlet/`](plain-servlet): no Spring, embedded Jetty, so that
  `ServletDeployer` runs, and a second servlet that is not a Vaadin servlet has
  a `productionMode` init parameter. Cases in
  [`PlainCasesTest.java`](plain-servlet/src/test/java/org/vaadin/example/repro/PlainCasesTest.java).
- [`harness/`](harness): starts the application and checks the result, shared
  by both projects.

## Expected results

Each case has two expected results:

- `main`: Flow `main` before the PR (vaadin/flow@9ceca0d702). All cases pass.
- `pr`: the PR. It differs from `main` only where the PR documents a change:
  with a build value, a different runtime value is ignored, and exactly one
  error is logged. Without a build value, it is the same as `main`, with one
  accepted change: a package-prefixed system property alone
  (`-D<servlet package>.productionMode`) now sets the production mode of the
  servlet. Before the PR, it was read only when the servlet also had a
  `productionMode` init parameter (cases `n-pkg` and `n-pkg-lower`).

## How to run

Install the Flow build to test into its own local Maven repository, so that
other builds do not replace the snapshot (Flow version `25.5-SNAPSHOT`):

```bash
cd <flow>
mvn install -DskipTests -Dmaven.repo.local=<repo> \
    -pl flow,flow-build-tools,flow-server,flow-react,flow-polymer-template,flow-lit-template,flow-push,flow-webpush,flow-data,flow-client,flow-html-components,flow-dnd,flow-plugins/flow-plugin-base,flow-plugins/flow-maven-plugin,flow-bom,vaadin-dev-server,vaadin-spring,flow-server-production-mode -am
```

Then run the cases, with `-Dexpect=main` or `-Dexpect=pr`:

```bash
mvn clean test -Dmaven.repo.local=<repo> -Dtest=SpringCasesTest -Dexpect=pr
cd plain-servlet && mvn clean test -Dmaven.repo.local=<repo> -Dexpect=pr
```

Options:

- `-Dcases=<regex>`: run only the cases whose id matches, for example
  `-Dcases='t-.*'`.

The log of each case is in `target/repro-logs/<expect>/<case>.log`, and a
summary in `target/repro-logs/<expect>/results.md`.

Case ids: `n-` no build value, `o-` no build value and two sources, `t-` build
value `true`, `f-` build value `false`. The rest of the id is the source:
`sys` `-Dvaadin.productionMode`, `pkg` `-D<servlet package>.productionMode`,
`ctx` context parameter, `init` servlet init parameter, `prop`
`application.properties`, `relaxed` `vaadin.production-mode`, `env`
`VAADIN_PRODUCTIONMODE`, `arg` `--vaadin.productionMode`, `other` init
parameter of a servlet that is not a Vaadin servlet, `same` the same value as
the build. `-lower` means the name in lower case.

## Results (2026-12-21)

| Project | Flow | Cases | Passed | Failed |
| --- | --- | --- | --- | --- |
| Spring Boot | `main` vaadin/flow@9ceca0d702 | 41 | 41 | 0 |
| Plain servlet | `main` vaadin/flow@9ceca0d702 | 30 | 30 | 0 |
| Spring Boot | PR vaadin/flow@86b54dd3bf | 41 | 36 | 5 |
| Plain servlet | PR vaadin/flow@86b54dd3bf | 30 | 28 | 2 |
| Spring Boot | PR vaadin/flow@60b630f898 | 41 | 41 | 0 |
| Plain servlet | PR vaadin/flow@60b630f898 | 30 | 30 | 0 |

All cases for the documented change pass on the PR, in Spring Boot and in the
servlet container: with build value `true` or `false`, a different value from
any source is ignored and logs exactly one error, and the same value or a
servlet that is not a Vaadin servlet logs nothing.

The cases where the PR differs from `main` without a build value:

- The three `o-` cases failed on vaadin/flow@86b54dd3bf, because the PR changed
  the order of the runtime sources (see the [review comment](https://github.com/vaadin/flow/pull/28111#issuecomment-7909786691)).
  vaadin/flow@60b630f898 keeps the order of `main`.
- `n-pkg` and `n-pkg-lower`: the package-prefixed system property alone now
  sets the servlet mode. This change is accepted, and the `pr` expected result
  has it. The first two runs counted these cases as failures.

| Project | Case | Settings | `main` | PR @86b54dd3bf | PR @60b630f898 |
| --- | --- | --- | --- | --- | --- |
| Spring Boot | `o-sys-arg` | `-Dvaadin.productionMode=false`, `--vaadin.productionMode=true` | app=false, servlet=false | app=true, servlet=true | same as `main` |
| Spring Boot | `o-prop-init` | `application.properties` `vaadin.productionMode=true`, servlet init parameter `false` | app=true, servlet=true | app=true, servlet=false | same as `main` |
| Spring Boot | `o-env-init` | `VAADIN_PRODUCTIONMODE=true`, servlet init parameter `false` | app=true, servlet=true | app=true, servlet=false | same as `main` |
| Spring Boot | `n-pkg`, `n-pkg-lower` | `-Dcom.vaadin.flow.spring.productionMode=true` (also lower case) | app=false, servlet=false | app=false, servlet=true | app=false, servlet=true |
| Plain servlet | `n-pkg`, `n-pkg-lower` | `-Dorg.vaadin.example.plain.productionMode=true` (also lower case) | app=false, servlet=false | app=false, servlet=true | app=false, servlet=true |

No case logged an error without a build value.
