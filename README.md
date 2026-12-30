# vaadin/flow#27892: Spring Security and the mapping of the Vaadin servlet

Tests [vaadin/flow#27892](https://github.com/vaadin/flow/pull/27892). With the PR, the Vaadin
Spring Security integration reads the URL mapping from the registration of the Vaadin servlet.
Before, it read the `vaadin.urlMapping` property, which is wrong when the app registers the
servlet itself.

| Module | App |
|---|---|
| `boot` | Spring Boot. The same war runs with `java -jar` (`boot-*` cases) and in a standalone Tomcat (`bootwar-*` cases) |
| `mvc` | No Spring Boot, `VaadinMVCWebAppInitializer` |
| `custom` | No Spring Boot, own `WebApplicationInitializer`, like [flow-issue-28055](https://github.com/archiecobbs/vaadin-flow-bugs/tree/flow-issue-28055): own servlet name and mapping, `DispatcherServlet` at `/api/*` with a child context |
| `common` | The views, users and security configuration of all three apps |
| `tests` | Starts each app in its own process and checks it over HTTP. No browser needed |

The `repro/spring-security-27805-*` and `repro/spring-security-27806-*` branches do not cover this
PR: there, `vaadin.urlMapping` always matches the servlet.

## Install the PR

```
# in a vaadin/flow clone
gh pr checkout 27892
mvn versions:set -DnewVersion=25.5.pr27892-SNAPSHOT -DgenerateBackupPoms=false -DprocessAllModules=true
mvn install -DskipTests -Dcheckstyle.skip=true -Dspotless.skip=true -Dmaven.javadoc.skip=true \
  -pl '!flow-plugins/flow-gradle-plugin,!vaadin-quarkus,!vaadin-quarkus/deployment,!vaadin-quarkus/runtime'
git checkout -- .   # undo the version change
```

## Run the tests

```
mvn clean verify                                       # all cases, about 3 minutes
mvn verify -Dcases=boot-own,custom-register-first      # only cases that start with these names
mvn clean verify -Dflow.version=<version without the PR>
```

`tests/target/results.md` has the result table, `tests/target/app-logs` the log of each app.
The build passes on the PR and fails without it.

## Checks

The same checks for every case, under the real mapping of the servlet: login view, public view
(page, init and UIDL requests), redirect to the login view, `sw.js`, custom PWA icon and manifest,
no access outside the mapping, login as `user` and `admin`, private view, admin view (denied for
`user`), and whether the new warning is logged. `custom` also checks its REST API. See `Check.java`.

## Results (2026-12-30)

PR head `5dc4eb234c`, base `2589d654fc` (the commit of `main` that the PR contains). Vaadin
25.5-SNAPSHOT, Spring Boot 4.2.0, Tomcat 11.0.27. The `boot-*` and `bootwar-*` results are the same.

| Case | Servlet mapping | `vaadin.urlMapping` | Base | PR | |
|---|---|---|---|---|---|
| boot-vaadin-root | Vaadin's own, `/*` | not set | 13/13 | 13/13 | |
| boot-vaadin-ui | Vaadin's own, `/ui/*` | `/ui/*` | 14/14 | 14/14 | |
| boot-own-unset | `/ui/*` | not set | 2/14 | 14/14 | fixed |
| boot-own-same | `/ui/*` | `/ui/*` | 14/14 | 14/14 | |
| boot-own-different | `/ui/*` | `/other/*` | 2/14 | 14/14 | fixed |
| boot-own-root | `/*` | `/other/*` | 1/13 | 13/13 | fixed |
| boot-own-lazy | `/ui/*`, starts on the first request | not set | 2/14 | 14/14 | fixed |
| boot-own-path-rules | `/ui/*`, `RoutePathAccessChecker` | not set | 4/14 | 14/14 | fixed |
| boot-own-vaadin-folder | `/ui/*` and `/VAADIN/*` | not set | 2/14 | 14/14 | fixed |
| boot-own-early-filter | `/ui/*`, a filter bean needs the `SecurityFilterChain` | not set | 1/14 | 7/14 | limitation |
| boot-own-early-filter-same | the same | `/ui/*` | 14/14 | 14/14 | |
| boot-own-two-mappings | `/ui/*` and `/app2/*` | `/ui/*` | 14/14 | 14/14 | failed at `22e7db5555` |
| boot-own-exact-mapping | `/ui/*` and `/ui` | `/ui/*` | 14/14 | 14/14 | failed at `22e7db5555` |
| boot-own-two-mappings-unset | `/ui/*` and `/app2/*`, checked under `/app2/` | not set | 2/14 | 14/14 | fixed |
| boot-vaadin-root-slash | Vaadin's own, `/*` | `/` | 13/13 | 13/13 | |
| boot-own-slash | `/ui/*` | `/ui/` | 14/14 | 14/14 | |
| boot-own-second-unset | `/ui/*`, and a second servlet `/second/*` | not set | 1/14 | 7/14 | limitation |
| boot-second-last | Vaadin's own, and a second servlet `/second/*` | `/ui/*` | 14/14 | 14/14 | |
| boot-second-first | the same, the second servlet starts first | `/ui/*` | 14/14 | 14/14 | failed at `22e7db5555` |
| mvc-root | Vaadin's own, `/*` | not set | 13/13 | 13/13 | |
| mvc-ui | Vaadin's own, `/ui/*` | `/ui/*` | 14/14 | 14/14 | |
| mvc-ui-path-rules | the same, `RoutePathAccessChecker` | `/ui/*` | 14/14 | 14/14 | |
| mvc-ui-lazy | the same, starts on the first request | `/ui/*` | 14/14 | 14/14 | |
| mvc-root-extra-mapping | Vaadin's own `/*`, and the app adds `/extra/*` | not set | 13/13 | 13/13 | failed at `22e7db5555` |
| custom-register-first-unset | `/ui/*` | not set | 2/15 | 15/15 | fixed |
| custom-register-first-different | `/ui/*` | `/other/*` | 2/15 | 15/15 | fixed |
| custom-register-first-root | `/*` | `/other/*` | 1/14 | 14/14 | fixed |
| custom-register-first-lazy | `/ui/*`, starts on the first request | not set | 2/15 | 15/15 | fixed |
| custom-register-first-path-rules | `/ui/*`, `RoutePathAccessChecker` | not set | 4/15 | 15/15 | fixed |
| custom-register-first-vaadin-folder | `/ui/*` and `/VAADIN/*` | not set | 2/15 | 15/15 | fixed |
| custom-register-first-two-mappings | `/ui/*` and `/app2/*` | `/ui/*` | 15/15 | 15/15 | failed at `22e7db5555` |
| custom-register-first-second-first | `/ui/*`, and a second servlet `/second/*` that starts first | `/ui/*` | 15/15 | 15/15 | failed at `22e7db5555` |
| custom-register-first-slash | `/ui/*` | `/ui/` | 15/15 | 15/15 | |
| custom-refresh-first-same | `/ui/*` | `/ui/*` | 15/15 | 15/15 | |
| custom-refresh-first-unset | `/ui/*` | not set | 1/15 | 7/15 | limitation |
| custom-refresh-first-path-rules-unset | `/ui/*`, `RoutePathAccessChecker` | not set | 3/15 | 6/15 | limitation |

`register-first` and `refresh-first` tell whether the app registers the servlet before or after it
refreshes the application context. flow-issue-28055 refreshes first.

### Regressions in the first version, now fixed

The first tested head (`22e7db5555`) blocked too much in apps that work without the PR: two mappings
on one servlet, `/ui/*` together with `/ui`, a second Vaadin servlet that starts first, and an extra
mapping on Vaadin's root servlet. Since `59a9e516da` the property is used when a registered Vaadin
servlet has that mapping, and `/vaadinServlet/*` always counts as `/*`. All these cases pass.

### Limitations

The PR description explains these: the filter chain is built before the servlet is registered, so
the login page and the static files keep the property value. A warning is logged, and setting
`vaadin.urlMapping` to the real mapping helps (`*-same` cases). The tests expect these failures.

- This is also the order of flow-issue-28055. An app like that needs the property when it adds
  Spring Security.
- It also happens with Spring Boot and one Vaadin servlet, when a filter bean needs the
  `SecurityFilterChain` (`boot-own-early-filter`).
- With several Vaadin servlets, the mapping is only known when one of them has started
  (`boot-own-second-unset`). When the property has the mapping of one of them, it works at once.

### Not tested

- An application context that the `ContextLoaderListener` refreshes. Vaadin does not start in that
  setup, with or without the PR: its own `@WebListener` runs first and needs the refreshed context.
- A real browser, development mode, Hilla, servers other than Tomcat.

## Run one app by hand

Users: `user` / `user` (role USER) and `admin` / `admin` (roles USER and ADMIN). The public view
shows the mapping that the security checks use. The settings of each case are in `UrlMappingIT`.

```
java '-Dapp.servlet-mapping=/ui/*' -jar boot/target/boot.war          # http://localhost:8080/ui/

mvn package cargo:run -pl custom -am '-Dwar.jvmargs=-Dapp.order=REGISTER_FIRST'   # http://localhost:8080/app/ui/
mvn package cargo:run -pl mvc -am '-Dwar.jvmargs=-Dvaadin.urlMapping=/ui/*'       # http://localhost:8080/app/ui/
```
