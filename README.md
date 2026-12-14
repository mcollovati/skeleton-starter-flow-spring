# vaadin/flow#27805 with Spring Boot (jar)

Tests [vaadin/flow#27805](https://github.com/vaadin/flow/pull/27805) (issue
[vaadin/flow#27797](https://github.com/vaadin/flow/issues/27797)) in a Spring Boot
application. The PR is for apps without Spring Boot; this branch checks that Spring Boot
apps still work the same. With the PR, `RequestUtil` finds the Vaadin service through a
servlet context attribute (the first Vaadin servlet that starts) instead of Boot's
`ServletRegistrationBean`.

Other branches for the same PR:
- `repro/spring-security-27805-boot-war`: the same app as a war in a standalone Tomcat
- `repro/spring-security-27805-plain-spring`: Spring MVC without Spring Boot (the case of the issue)

The app: `VaadinSecurityConfigurer` with a Flow login view (`SecurityConfig`), a public
view (`/`), a view for logged-in users (`/private`), a view for ADMIN (`/admin`), and `@PWA`.
Production mode.

## Install the PR

The app uses the latest `25.5-SNAPSHOT` by default: that is the baseline, without the PR.
To test the PR, install its Flow branch with its own version, so it never mixes with the
nightly snapshot:

```
# in a vaadin/flow clone
gh pr checkout 27805
mvn versions:set -DnewVersion=25.5.pr27805-SNAPSHOT -DgenerateBackupPoms=false -DprocessAllModules=true
mvn install -DskipTests -Dcheckstyle.skip=true -Dspotless.skip=true -Dmaven.javadoc.skip=true \
  -pl '!flow-plugins/flow-gradle-plugin,!vaadin-quarkus,!vaadin-quarkus/deployment,!vaadin-quarkus/runtime'
git checkout -- .   # undo the version change
```

Then add `-Dflow.version=25.5.pr27805-SNAPSHOT` to the build command below.

## Users

- `user` / `user`: role USER
- `admin` / `admin`: roles USER and ADMIN

## Checks

The same checks for every case. Steps 1-4 need no browser (`curl -i`).

1. anonymous `GET /` (public view, `@AnonymousAllowed`) gives 200, not a redirect to the login
2. anonymous `GET /private` redirects to the login view
3. anonymous `GET /manifest.webmanifest` gives 200 (`@PWA`, `RequestUtil.isPwaResource`)
4. anonymous `GET /icons/icon-192x192.png` gives 200
5. browser: the public view opens; "Server round trip" shows "Round trip OK" (anonymous UIDL request)
6. browser: `/private` shows the login view; log in as `user`; the private view shows "User: user"; "Server round trip" works
7. browser: `user` does not get `/admin`
8. browser: "Log out", then `/private` shows the login view again
9. browser: log in as `admin`; `/admin` shows the admin view

The public view also shows "Servlet used by the security checks": the servlet that the PR stores
in the servlet context (`<no attribute>` without the PR).

## Run

```
mvn clean package -DskipTests [-Dflow.version=25.5.pr27805-SNAPSHOT]
java -jar target/spring-security-27805-boot-1.0-SNAPSHOT.jar [arguments of the case]
```

Open http://localhost:8080/ (for `url-mapping`: http://localhost:8080/ui/).

| Case | Arguments | What it checks |
|---|---|---|
| default | none | root mapping |
| url-mapping | `--spring.profiles.active=url-mapping` | `vaadin.url-mapping=/ui/*` |
| two-servlets | `--spring.profiles.active=two-servlets` | a second `SpringServlet` at `/second/*` (load-on-startup 2), next to Vaadin's servlet (`TwoServletsConfig`) |
| two-servlets, second first | `--spring.profiles.active=two-servlets --second.load-on-startup=0` | the second servlet starts first, so the PR uses it for the security checks |
| lazy | `--vaadin.load-on-startup=false` | servlet starts on the first request |
| custom-servlet | `--spring.profiles.active=custom-servlet` | the [documented servlet customization](https://vaadin.com/docs/latest/flow/integrations/spring/configuration#customizing-vaadin-servlet-and-service): the app's `ServletRegistrationBean<SpringServlet>` with a `SpringServlet` subclass replaces Vaadin's registration (`CustomServletConfig`) |
| custom-servlet, /ui | `--spring.profiles.active=custom-servlet,url-mapping` | the same with `vaadin.url-mapping=/ui/*` |

## Results (2026-12-14)

Baseline: Vaadin 25.5-SNAPSHOT of 2026-12-14. PR: head `ac94e9282d`. Spring Boot 4.2.0.

| Case | Baseline | PR | Servlet used by the checks (PR) |
|---|---|---|---|
| default | 13/13 | 13/13 | springServlet |
| url-mapping | 13/13 | 13/13 | springServlet |
| two-servlets | 13/13 | 13/13 | springServlet |
| two-servlets, second first | 13/13 | 13/13 | secondVaadinServlet |
| lazy | 12/13 | 12/13 | springServlet |
| custom-servlet | 13/13 | 13/13 | springServlet (`OverriddenSpringServlet`) |
| custom-servlet, /ui | 13/13 | 13/13 | springServlet (`OverriddenSpringServlet`) |

- No change for Spring Boot apps in these cases.
- With two Vaadin servlets, the PR uses the first one that starts, also when it is not
  Vaadin's own servlet. Route checks still work, because the route registry is shared.
- lazy: the first anonymous `GET /` is redirected to the login view, because the servlet has
  not started yet. The same happens without the PR (expected, not caused by the PR).
- custom-servlet: the documented way to customize the servlet still works with the PR. The
  subclass stores itself in the servlet context through `VaadinServlet.init()`, so the checks find
  the same servlet that Boot's registration bean gave them before. (A bean declared as
  `ServletRegistrationBean<OverriddenSpringServlet>` does not start even without the PR: Vaadin's
  own registration does not back off, and the two servlet names clash.)
- Not tested: development mode; requests under the second servlet's mapping (`/second/*`).
