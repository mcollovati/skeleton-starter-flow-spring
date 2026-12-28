# vaadin/flow#27806 with plain Spring (no Spring Boot)

Tests [vaadin/flow#27806](https://github.com/vaadin/flow/pull/27806), the follow-up of
[vaadin/flow#27805](https://github.com/vaadin/flow/pull/27805) for issue
[vaadin/flow#27797](https://github.com/vaadin/flow/issues/27797): a Spring MVC application
without Spring Boot uses `VaadinSecurityConfigurer` and gets the security beans from
`@Import(SpringSecurityConfiguration.class)`. War in a standalone Tomcat 11, context path `/app`.

This branch starts from `repro/spring-security-27805-plain-spring`. The only differences:

- `SecurityConfig` imports `SpringSecurityConfiguration` instead of declaring the beans
  (`RequestUtil`, `NavigationAccessControl`, `NavigationAccessControlInitializer`, ...) by hand.
- `OverrideConfig` (profile `override`) declares the app's own `AccessAnnotationChecker`. It must
  replace the `@Fallback` bean of `SpringSecurityConfiguration`. It denies the admin view to
  everyone.

Other branches:
- `repro/spring-security-27805-plain-spring`: the same app with #27805 only, beans by hand
- `repro/spring-security-27805-boot`, `repro/spring-security-27805-boot-war`: Spring Boot

The app:
- `AppInitializer` extends `VaadinMVCWebAppInitializer`; `SecurityInitializer` registers the
  Spring Security filter. No `web.xml`.
- The Maven enforcer plugin fails the build if any `org.springframework.boot` jar is on the class path.
- Views: public (`/`), logged-in users (`/private`), ADMIN (`/admin`), and `@PWA`. Production mode.

## Install the PRs

`SpringSecurityConfiguration` is not in a 25.5 snapshot yet, so the build needs Flow with both
PRs. #27806 contains #27805 since head `e372056d6f`. The merge below is only needed when #27805 has
newer commits:

```
# in a vaadin/flow clone
gh pr checkout 27806
git fetch origin pull/27805/head && git merge --no-edit FETCH_HEAD
mvn versions:set -DnewVersion=25.5.pr27806-SNAPSHOT -DgenerateBackupPoms=false -DprocessAllModules=true
mvn install -DskipTests -Dcheckstyle.skip=true -Dspotless.skip=true -Dmaven.javadoc.skip=true \
  -pl '!flow-plugins/flow-gradle-plugin,!vaadin-quarkus,!vaadin-quarkus/deployment,!vaadin-quarkus/runtime'
git checkout -- .   # undo the version change
git checkout -      # back to your branch; the local PR branch keeps the merge
```

The pom uses `25.5.pr27806-SNAPSHOT` by default.

## Users

- `user` / `user`: role USER
- `admin` / `admin`: roles USER and ADMIN

## Checks

The same checks for every case. Steps 1-4 need no browser (`curl -i`). All paths are under the
context path, for example `GET /app/private`.

1. anonymous `GET /` (public view, `@AnonymousAllowed`) gives 200, not a redirect to the login
2. anonymous `GET /private` redirects to the login view
3. anonymous `GET /manifest.webmanifest` gives 200
4. anonymous `GET /icons/icon-192x192.png` gives 200
5. browser: the public view opens; "Server round trip" shows "Round trip OK" (anonymous UIDL request)
6. browser: `/private` shows the login view; log in as `user`; the private view shows "User: user"; "Server round trip" works
7. browser: `user` does not get `/admin`
8. browser: "Log out", then `/private` shows the login view again
9. browser: log in as `admin`; `/admin` shows the admin view

## Run

```
mvn clean package cargo:run -DskipTests [-Dwar.jvmargs="<case>"]
```

Open http://localhost:8080/app/ (for the URL mapping cases: http://localhost:8080/app/ui/).
`-Dwar.port=<port>` changes the port. Ctrl-C stops Tomcat.

| Case | `-Dwar.jvmargs` | What it checks |
|---|---|---|
| default | none | root mapping |
| urlMapping | `-Dvaadin.urlMapping=/ui/*` | camelCase property |
| url-mapping | `-Dvaadin.url-mapping=/ui/*` | dash-separated property |
| lazy | `-Dvaadin.load-on-startup=false` | servlet starts on the first request |
| override | `-Dspring.profiles.active=override` | the app's `AccessAnnotationChecker` replaces the `@Fallback` bean |

## Results (2026-12-28)

Flow: #27806 head `e372056d6f`, which already contains #27805 head `532aa93829`.
Vaadin 25.5-SNAPSHOT, Spring Framework 7.1.0, Spring Security 7.2.0, Tomcat 11.0.27 (started
directly, not with Cargo).

| Case | Result |
|---|---|
| default | 13/13 |
| urlMapping | 13/13 |
| url-mapping | 13/13 |
| lazy | 12/13: the first anonymous `GET /` goes to the login view (expected) |
| override | 12/13: admin does not get `/admin` (expected: the app's bean is used) |

- Same results as on 2026-12-14. No errors in the server logs.
- The later head `ee32ba96ab` only changes Javadoc.

## Results (2026-12-14)

Flow: #27806 head `a5fa83e00b` with #27805 head `ac94e9282d` merged into it (no conflicts).
Vaadin 25.5-SNAPSHOT of 2026-12-14, Spring Framework 7.1.0, Spring Security 7.2.0, Tomcat 11.0.27.

| Case | Result |
|---|---|
| default | 13/13 |
| urlMapping | 13/13 |
| url-mapping | 13/13 |
| lazy | 12/13: the first anonymous `GET /` goes to the login view (expected, same as with #27805 only) |
| override | 12/13: admin does not get `/admin` (expected: the app's bean is used) |

- The single `@Import` gives the same results as the beans declared by hand on
  `repro/spring-security-27805-plain-spring`.
- With #27805 only, importing Boot's `SpringSecurityAutoConfiguration` instead does not work: the
  war does not deploy (`No qualifying bean of type 'com.vaadin.flow.spring.VaadinConfigurationProperties'`
  for the `accessPatchChecker` bean). That is why #27806 is needed.
- The app's bean replaces the `@Fallback` bean, and there is no error about two beans of the same type.
