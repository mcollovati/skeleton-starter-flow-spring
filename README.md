# vaadin/flow#27898: Spring MVC calls the Vaadin servlet directly

Tests [vaadin/flow#27898](https://github.com/vaadin/flow/pull/27898). With the root mapping, Spring
MVC gets every request and passes the ones that no other handler takes to the Vaadin servlet.
Before the PR it forwards them. With the PR it calls the servlet directly.

| Module | App |
|---|---|
| `boot` | Spring Boot. The same war runs with `java -jar` (`boot-*` cases) and in a standalone Tomcat (`bootwar-*`) |
| `hilla` | Spring Boot with Hilla: two React views and a `@BrowserCallable` service. Runs with `java -jar` (`hilla-*`) and in Tomcat (`hillawar-*`) |
| `mvc` | No Spring Boot, `VaadinMVCWebAppInitializer`. Runs in Tomcat (`mvc-*`) and Jetty (`mvcjetty-*`) |
| `custom` | No Spring Boot, own `WebApplicationInitializer`, like [flow-issue-28055](https://github.com/archiecobbs/vaadin-flow-bugs/tree/flow-issue-28055). Runs in Tomcat (`custom-*`) and Jetty (`customjetty-*`) |
| `common` | The views, security configuration, REST endpoints and probes of all apps |
| `tests` | Starts each app in its own process and checks it over HTTP. No browser needed |

## Install the PR

```
# in a vaadin/flow clone
gh pr checkout 27898
mvn versions:set -DnewVersion=25.5.pr27898-SNAPSHOT -DgenerateBackupPoms=false -DprocessAllModules=true
mvn install -DskipTests -Dcheckstyle.skip=true -Dspotless.skip=true -Dmaven.javadoc.skip=true \
  -pl '!flow-plugins/flow-gradle-plugin,!vaadin-quarkus,!vaadin-quarkus/deployment,!vaadin-quarkus/runtime'
git checkout -- .            # undo the version change
```

## Run the tests

```
mvn clean verify                                    # all cases, about 4 minutes
mvn verify -Dcases=boot-default,custom-root         # only cases that start with these names
mvn clean verify -Dflow.version=<version without the PR>
```

`tests/target/results.md` has the result table, `tests/target/app-logs` the log of each app.
Known failures do not fail the build.

## Checks

About 30 for each case, see `Check.java`:

- how the request reaches Vaadin: 20 parallel first requests, dispatcher type, paths, async support,
  `OPTIONS`, and other HTTP methods
- responses of the servlet: security headers, `sendError`, redirect, exception, HEAD, flush, 204,
  and a filter that writes the response after the servlet (`ShallowEtagHeaderFilter`)
- Vaadin: view, static files, 5 MB download, uploads, push with long polling and with a WebSocket
- Spring Security: redirect to the login view, login, roles
- Spring MVC next to Vaadin: REST endpoint, async endpoint, forward to a Vaadin page, resource
  handler, `vaadin.exclude-urls`, error page, unknown REST path
- Hilla: endpoints with and without login, CSRF token, push of a `Flux`, React views
- stopping the app, also when the Vaadin servlet never started

## Results (2026-12-30)

PR head `75c2a7608b`, compared with the `main` that it contains, `53e70071d7`: no regression. Vaadin
25.5-SNAPSHOT, Spring Boot 4.2.0, Tomcat 11, Jetty 12.1. "ok" means that all checks pass, apart from the
[known failures](#known-failures). `boot-*` and `bootwar-*` give the same results, and so do `hilla-*` and `hillawar-*`.

Without the PR, `DIRECT_CALL` fails in every root mapping case that goes through Spring MVC. That
is the purpose of the PR, so the table does not repeat it.

| Case | App | main | PR | |
|---|---|---|---|---|
| boot-default | root mapping | WRAPPER_FILTER | ok | fixed |
| boot-lazy | `vaadin.load-on-startup=false` | WRAPPER_FILTER | ok | fixed |
| boot-async-off | `vaadin.async-supported=false` | no async, WRAPPER_FILTER | ok, async works | documented change |
| boot-virtual-threads | virtual threads | WRAPPER_FILTER | ok | fixed |
| boot-ui | `vaadin.url-mapping=/ui/*` | ok | ok | |
| boot-own-servlet | own servlet, as in the documentation | WRAPPER_FILTER | ok | fixed |
| boot-own-servlet-lazy | the same, starts on the first request | WRAPPER_FILTER | ok | fixed |
| boot-own-servlet-renamed | own servlet with another name | Vaadin gets no request, 404 | ok | fixed |
| boot-decorated-controller | wraps the `vaadinForwardingController` bean | WRAPPER_FILTER | ok | fixed |
| boot-forwarding-controller | replaces that bean with a `ServletForwardingController` | ok | ok | |
| boot-second-servlet | second Vaadin servlet at `/second/*` | WRAPPER_FILTER | ok | fixed |
| boot-second-servlet-root-flag | the same, created with `rootMapping = true` | WRAPPER_FILTER | ok | fixed, [failed before](#fixed-regressions) |
| boot-second-first | second servlet starts before the root one | WRAPPER_FILTER | ok | fixed |
| boot-second-first-root-flag | the same, created with `rootMapping = true` | WRAPPER_FILTER | ok | fixed |
| boot-second-first-renamed | the same, and the root servlet has another name | Vaadin gets no request, 404 | ok | fixed |
| hilla-default, hilla-lazy | root mapping with Hilla | WRAPPER_FILTER | ok | fixed |
| hilla-async-off | `vaadin.async-supported=false` | no async, WRAPPER_FILTER | ok, async works | documented change |
| hilla-ui | `vaadin.url-mapping=/ui/*` | ok, HILLA_VIEW is known | ok, HILLA_VIEW is known | |
| hilla-dispatcher-star | `DispatcherServlet` at `/*` instead of `/` | WRAPPER_FILTER | ok | fixed |
| mvc-default, mvc-lazy, mvc-decorated-controller | root mapping | ASYNC_SUPPORTED, CONTROLLER_ASYNC, PUSH_LONG_POLLING, WRAPPER_FILTER and STOP (Tomcat) | ok | fixed |
| mvc-async-off | `vaadin.async-supported=false` | WRAPPER_FILTER (Tomcat) | ok | fixed |
| mvc-forwarding-controller | replaces the controller bean | ASYNC_SUPPORTED, CONTROLLER_ASYNC, PUSH_LONG_POLLING, STOP (Tomcat) | ok | fixed |
| mvc-ui | `vaadin.url-mapping=/ui/*` | ok | ok | |
| custom-ui | the servlets of flow-issue-28055 | ok | ok | |
| custom-root, custom-root-lazy | the same with Vaadin at `/*` | ok | ok | [failed before](#fixed-regressions) |
| custom-root-default-name | the same, and the servlet is named `springServlet` | ok, API_UNKNOWN is known | ok, API_UNKNOWN is known | |
| custom-dispatcher-root, custom-dispatcher-root-lazy | root mapping of Vaadin written by hand | WRAPPER_FILTER (Tomcat) | ok | fixed |
| custom-dispatcher-root-renamed | the same with another servlet name | Vaadin gets no request, 404 | ok | fixed |

`mvcjetty-*` and `customjetty-*` give the same results as `mvc-*` and `custom-*`, except that
WRAPPER_FILTER also passes on `main`.

In the full run at `4500dbf6f5`, PUSH_LONG_POLLING failed once in `boot-ui` with a timeout. The case passed in
7 more runs and in 6 on `main`, and in the full run at `75c2a7608b`. With `/ui/*`, requests do not go through the code of the PR.

### Fixed regressions

The PR had two regressions with the same cause at `c7abf44637`. `0231c6d1fc` fixes both with change A below. The cause:
each `SpringServlet` created with `rootMapping = true` registered itself as
the target of Spring MVC, whatever its name and its real mapping are.

- **Unknown REST paths reach Vaadin (`custom-root`).** The app has the Vaadin servlet at `/*`, and a
  `DispatcherServlet` at `/api/*` for its REST API. flow-issue-28055 passes
  `mapping.equals("/*")` as `rootMapping`, so it is `true` here. On `main` there is no servlet
  named `springServlet`, so an unknown path under `/api/` gives 404. With the PR at that commit,
  `GET /api/nope` gave 200 with the HTML page of the app, and Vaadin handled `/api/probe/unknown` as
  `/probe/unknown`. A REST client did not see that the path is wrong.
- **A second servlet takes the root (`boot-second-servlet-root-flag`).** The servlet that started
  last replaced the first one, so `/second/*` also got all requests of the root. `rootMapping` should
  be `false` for such a servlet, but the wrong value has no such effect on `main`.

A third regression was in the PR up to `4500dbf6f5`, and `051d8b232f` fixes it:

- **Vaadin answers `OPTIONS` requests.** On `main`, Spring MVC answers them with an `Allow` header. The
  controller of the PR passed them to the Vaadin servlet. The check OPTIONS covers this.

`75c2a7608b` makes `SpringServlet.destroy` work for a servlet that never started. Neither Tomcat nor Jetty
calls it for such a servlet, so the check STOP_UNUSED also passes without this change.

### Compared fixes

Two changes on top of the PR, each run with the 54 cases of that time. The PR now has A. Known failures
are left out. A was run on `c7abf44637`, B only on the PR before that merge of `main` (`23bd600798` merged with `2589d654fc`), where the
results of `main`, the PR and A were the same.

| Case (`boot-*` and `bootwar-*`) | main | PR at `c7abf44637` | A: mapping check | B: attribute of `VaadinServlet` |
|---|---|---|---|---|
| `custom-root*`, `customjetty-root*` | ok | **API_UNKNOWN** | ok | ok |
| second-servlet-root-flag | forwarded | **wrong servlet** | ok | ok |
| second-first, second-first-root-flag | forwarded | ok | ok | forwarded |
| second-first-renamed | 404 | ok | ok | 404 |
| all other cases | see above | ok | ok | ok |

"forwarded" means that the app works as on `main`: DIRECT_CALL fails, and a filter that buffers the
response loses the body in Tomcat (WRAPPER_FILTER).

**A: mapping check.** Keep the PR as it is, but let a servlet register itself only when it is
mapped where Vaadin puts the root servlet. All cases pass. Two new unit tests in
`SpringServletTest` then need a servlet registration in their mock servlet context.

```java
// SpringServlet.init
if (rootMapping && getServletContext()
        .getServletRegistration(getServletName()).getMappings()
        .contains(VaadinServletConfiguration.VAADIN_SERVLET_MAPPING)) {
    SpringServletController.register(this);
}
```

**B: attribute of `VaadinServlet`.** Since vaadin/flow#27805, `VaadinServlet.init` stores the servlet
in the servlet context. Remove the attribute of the PR, and let `SpringServletController` read that
one, with the same mapping check. Less code, and nothing is worse than on `main`. But the attribute
keeps the servlet that starts first. When another Vaadin servlet starts before the root one, the
requests of the root are still forwarded, and a root servlet with another name gets no requests.

### Known failures

They fail with and without the PR, for another reason. `CaseSpec.knownFailures` lists them.

- **Uploads without Spring Boot get 403** (vaadin/flow#28219) when the servlet that takes the request is mapped to
  `/*` (`mvc` with the root mapping, `custom-root`, `hilla-dispatcher-star`). vaadin/flow#28220 fixes it. The path has a leading slash, and
  `HandlerHelper.isUploadRequest` does not expect it, so the CSRF filter blocks the request.
- **Unknown REST paths reach Vaadin in `custom-root-default-name`.** The app maps the servlet to `/*` itself,
  but names it `springServlet`. Spring MVC finds it by this name and forwards the request.
- **Long polling needs async**, so it does not work in `mvc-async-off`. In Tomcat, Atmosphere
  also logs an exception for the open request when the app stops (STOP).
- **Public React views need login with `/ui/*`** (`hilla-ui`, `hillawar-ui`, check HILLA_VIEW). `RouteUtil`
  of Hilla compares the path with `/ui` to the view name, so it does not find the view.
- **An app that forwards by itself** (`*-forwarding-controller`) keeps the WRAPPER_FILTER problem in
  Tomcat.

### Notes

- A forward by servlet name does not run filters that are mapped to a URL pattern a second time.
  Only filters mapped to the servlet name `springServlet` run for the forward.
- `custom-dispatcher-root-renamed` with a servlet that starts on the first request does not work in
  Tomcat, with or without the PR: nothing starts the servlet. There is no case for it.
- `VaadinMVCWebAppInitializer` has no multipart configuration, so multipart uploads are not checked
  in `mvc`.

### Not tested

Development mode, native images, servers other than Tomcat and Jetty, and Spring Boot in Jetty. Only the
React views of the `hilla` module were also opened in a real browser (Chrome), by hand.

## Run one app by hand

Users: `user` / `user` and `admin` / `admin`. `/probe` shows how the request looks in the Vaadin
servlet. The settings of each case are in `DirectServletIT`.

```
java -jar boot/target/boot.war          # http://localhost:8080/ and http://localhost:8080/probe

# Hilla: http://localhost:8080/hilla and http://localhost:8080/hilla-private
java -jar hilla/target/hilla.war

# http://localhost:8080/app/ and http://localhost:8080/app/api/probe/unknown
mvn package cargo:run -pl custom -am '-Dwar.jvmargs=-Dapp.layout=ROOT'
```
