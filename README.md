# vaadin/flow#27805 with Spring Boot, war in a standalone Tomcat

Tests [vaadin/flow#27805](https://github.com/vaadin/flow/pull/27805) (issue
[vaadin/flow#27797](https://github.com/vaadin/flow/issues/27797)) in a Spring Boot
application that is deployed as a war (`SpringBootServletInitializer`) in a standalone
Tomcat 11, with the context path `/app`. The servlets start in the order of the
external container here, not of the embedded server.

Other branches for the same PR:
- `repro/spring-security-27805-boot`: the same app as an executable jar (more details there)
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

All paths are under the context path, for example `GET /app/private`.

## Run

The Cargo plugin downloads Tomcat 11.0.27 from Maven Central and deploys the war:

```
mvn clean package cargo:run -DskipTests [-Dflow.version=25.5.pr27805-SNAPSHOT] [-Dwar.jvmargs="<case>"]
```

Open http://localhost:8080/app/ (for `url-mapping`: http://localhost:8080/app/ui/).
`-Dwar.port=<port>` changes the port. Ctrl-C stops Tomcat.

| Case | `-Dwar.jvmargs` | What it checks |
|---|---|---|
| default | none | root mapping |
| url-mapping | `-Dspring.profiles.active=url-mapping` | `vaadin.url-mapping=/ui/*` |
| two-servlets | `-Dspring.profiles.active=two-servlets` | a second `SpringServlet` at `/second/*` (load-on-startup 2) |
| two-servlets, second first | `"-Dspring.profiles.active=two-servlets -Dsecond.load-on-startup=0"` | the second servlet starts first |
| custom-servlet | `-Dspring.profiles.active=custom-servlet` | the [documented servlet customization](https://vaadin.com/docs/latest/flow/integrations/spring/configuration#customizing-vaadin-servlet-and-service) (`CustomServletConfig`) |

## Results (2026-12-14)

Baseline: Vaadin 25.5-SNAPSHOT of 2026-12-14. PR: head `ac94e9282d`. Spring Boot 4.2.0, Tomcat 11.0.27.

| Case | Baseline | PR | Servlet used by the checks (PR) |
|---|---|---|---|
| default | 13/13 | 13/13 | springServlet |
| url-mapping | 13/13 | 13/13 | springServlet |
| two-servlets | 13/13 | 13/13 | springServlet |
| two-servlets, second first | 13/13 | 13/13 | secondVaadinServlet |
| custom-servlet | 13/13 | 13/13 | springServlet (`OverriddenSpringServlet`) |

No change for a Spring Boot war with a non-root context path, also with the documented servlet
customization (see `repro/spring-security-27805-boot` for details).
