# vaadin/flow#27805 with plain Spring (no Spring Boot)

Tests [vaadin/flow#27805](https://github.com/vaadin/flow/pull/27805), the fix for the
Spring Boot dependency of issue [vaadin/flow#27797](https://github.com/vaadin/flow/issues/27797):
`VaadinSecurityConfigurer` in a Spring MVC application without Spring Boot. War in a
standalone Tomcat 11, context path `/app`.

Other branches for the same PR:
- `repro/spring-security-27805-boot`: Spring Boot executable jar
- `repro/spring-security-27805-boot-war`: Spring Boot war in a standalone Tomcat

The app:
- `AppInitializer` extends `VaadinMVCWebAppInitializer`; `SecurityInitializer` registers the
  Spring Security filter. No `web.xml`.
- `SecurityConfig`: `VaadinSecurityConfigurer` with a Flow login view. The PR does not register
  the security beans without Boot (that is left for a follow-up), so this class creates the beans
  that Boot's `SpringSecurityAutoConfiguration` creates: `RequestUtil`, `NavigationAccessControl`,
  `NavigationAccessControlInitializer`, `VaadinDefaultRequestCache`, `VaadinRolePrefixHolder`,
  `AuthenticationContext`, and the Vaadin-aware `SecurityContextHolderStrategy`.
- The Maven enforcer plugin fails the build if any `org.springframework.boot` jar is on the class path.
- Views: public (`/`), logged-in users (`/private`), ADMIN (`/admin`), and `@PWA`. Production mode.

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

Open http://localhost:8080/app/ (for the URL mapping cases: http://localhost:8080/app/ui/).
`-Dwar.port=<port>` changes the port. Ctrl-C stops Tomcat. Vaadin properties are JVM system
properties here (the Spring environment reads them).

| Case | `-Dwar.jvmargs` | What it checks |
|---|---|---|
| default | none | root mapping: `DispatcherServlet` at `/*`, Vaadin at `/vaadinServlet/*` |
| urlMapping | `-Dvaadin.urlMapping=/ui/*` | camelCase property, Vaadin at `/ui/*` |
| url-mapping | `-Dvaadin.url-mapping=/ui/*` | dash-separated property (new in the PR) |
| lazy | `-Dvaadin.load-on-startup=false` | old lazy start (the PR starts the servlet at deploy time by default) |
| lazy, camelCase | `-Dvaadin.loadOnStartup=false` | same, camelCase property |
| empty load-on-startup | `-Dvaadin.load-on-startup=` | an empty value keeps the default (start at deploy time) |

## Results (2026-12-14)

Baseline: Vaadin 25.5-SNAPSHOT of 2026-12-14. PR: head `ac94e9282d`. Spring Framework 7.1.0,
Spring Security 7.2.0, Tomcat 11.0.27.

| Case | Baseline | PR |
|---|---|---|
| default | deploy fails | 13/13 |
| urlMapping | not run | 13/13 |
| url-mapping | not run | 13/13 |
| lazy | not run | 12/13 |
| lazy, camelCase | not run | 12/13 |
| empty load-on-startup | not run | 13/13 |

- Baseline: the war does not deploy. Creating the `requestUtil` bean fails with
  `java.lang.NoClassDefFoundError: org/springframework/boot/web/servlet/ServletRegistrationBean`.
  This is the problem of the issue.
- PR: login, logout, roles, anonymous public view, anonymous UIDL requests and PWA resources
  work. The security checks use `springServlet`.
- lazy (PR): the first anonymous `GET /` is redirected to the login view, because the servlet has
  not started yet. After the first request reaches the servlet, everything works. This is the
  behaviour that the PR describes for `vaadin.load-on-startup=false`; Spring Boot does the same.
