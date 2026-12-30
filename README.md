# Token file (`flow-build-info.json`) found inside a jar

Test cases for [vaadin/flow#25682](https://github.com/vaadin/flow/pull/25682).
When the application has no token file outside a jar, Flow uses one from a jar
on the class path. The pull request ignores a development mode file that was
written for another project.

## Layout

| Folder | What it is |
|---|---|
| `ui` | Module with the views, `src/main/frontend` and the Vaadin plugin. Gets the token file. |
| `app` | Spring Boot starter module, depends on `ui`, has no token file |
| `war` | Plain WAR that packages `ui`, for Tomcat |
| `bad-addon` | Another project that packages its token file by mistake |
| `single` | Single-module application that uses `bad-addon` |
| `gradle-multi` | `ui` and `app` as a Gradle build |

`ui-module.js` and `single-module.js` are only found when Vaadin uses the
right project folder.

## How to run

`scripts/run-cases.sh` starts the application once for each case (about one
minute) and prints the configuration. To test the pull request, install it
first, from a checkout of it: `mvn install -DskipTests -pl flow-server`.

With the frontend build and a browser:

    mvn install -DskipTests && mvn -pl app spring-boot:run            # M1
    cd gradle-multi && gradle :app:bootRun                            # M2
    # M3: deploy war/target/token-file-war to Tomcat, start Tomcat from its bin folder
    (cd bad-addon && mvn install) && cd single && mvn spring-boot:run # M4

For M2 with a local `flow-server`, add `-PlocalFlowServer`.

### Production mode file of a dependency (C8 with a real add-on)

Build the add-on for production, and run a development mode `app.jar` outside
its project. Use a new folder for each Flow version.

    X=/tmp/production-addon
    (cd bad-addon && mvn clean install -Pproduction)
    cd single
    mvn com.vaadin:vaadin-maven-plugin:prepare-frontend package \
        dependency:copy-dependencies -DoutputDirectory=$X/lib
    cp target/token-file-single-1.0-SNAPSHOT.jar.original $X/app.jar
    cd $X && java -cp "app.jar:lib/*" org.vaadin.example.single.SingleApplication

`main` starts in development mode with the file of `app.jar`. The pull request
ignores that file and starts in production mode with the file of the add-on.
Run `mvn clean install` in `bad-addon` afterwards: the other cases need its
development mode file.

## Results

Tested 2026-12-30 with 25.5-SNAPSHOT: `main` at 2589d654fc, pull request at
01a41e9c38. "Folder" is the project folder Vaadin uses.

### Real tools

| Case | main | pull request |
|---|---|---|
| M1 Maven multi-module, `mvn -pl app spring-boot:run` | works | **fails**: `Failed to find the following files: ./ui-module.js` |
| M2 Gradle multi-module, `bootRun` | works | **fails**, same error |
| M3 exploded WAR on Tomcat 11 | works | **fails**: deployment error, `Failed to determine project directory for dev mode` |
| M4 `single` with `bad-addon`, dev loop | fails: frontend build runs in `bad-addon` | works, also after a hotswap |
| M5 `app` with the dev loop, `ui` is `target/classes` | works | works, also after a hotswap |

### A: a dependency of another project has a token file by mistake

| Case | main | pull request |
|---|---|---|
| A1 its project is not on this machine | startup fails | fixed |
| A2 its project is on this machine | folder and Node.js version of the add-on | fixed |
| A3 as A2, old Node.js version | folder of the add-on | fixed |
| A4 production mode file | production mode | same (vaadin/flow#18915) |
| A5 development file and production file, in two dependencies | folder of the add-on | **production mode** |
| A6 `ui/target/classes` on the class path too | `ui` | same |
| A7 started from `target/test-classes` | folder of the add-on | fixed |
| A8 classes in `out/production/classes` | folder of the add-on | fixed |

### B: another module of the same build has the token file

The `ui` module only has a token file when `prepare-frontend` runs in it. That
should not be done in Vaadin 25, so B1-B10 show an outdated configuration that
works on `main` with M1-M3. B11 is the case without the token file. In M1, `ui` is not
in the reactor and comes from the local repository; Gradle (M2) and the WAR (M3)
always use the jar of the module.

B4, B5, B6 and B10 only show which folder is chosen. Development mode does not
work from a Spring Boot executable jar, on `main` or with the pull request: Flow
copies no frontend files from the nested jars, so the frontend build fails with
`Failed to find the following files: ./generated/jar-resources/...`.

| Case | main | pull request |
|---|---|---|
| B1 `ui/target/classes` (IDE, dev loop) | `ui` | same |
| B2 `ui` as a jar, started in the root | `ui` | **`app`** |
| B3 `ui` as a jar, started in `app` | `ui` | **`app`** |
| B4 executable jar, started in the root | `ui` | same |
| B5 executable jar, started in `app` | `ui` | **`app`** |
| B6 executable jar, started outside | `ui` | **startup fails** |
| B7 from `target/test-classes`, `ui` as a jar, in the root | `ui` | same |
| B8 as B7, started in `app` | `ui` | **`app`** |
| B9 as B2, `npmFolder` is the root | root | **`app`** |
| B10 executable jar inside `npmFolder`, started outside | root | **startup fails** |
| B11 no token file at all (IDE, no Maven build before) | `app`, `ui-module.js` not found | same |

### C: the application is a plain jar with its own token file

| Case | main | pull request |
|---|---|---|
| C1-C3 jar in its project, started in the project, outside, or in another project | own project | same |
| C4 copy of the jar, started outside | own project | startup fails |
| C5 production jar | production mode | same |
| C6 production jar after `bad-addon` on the class path | folder of the add-on | fixed |
| C7 as C2, a dependency has a production file | own project | same |
| C8 as C4, a dependency has a production file | own project | **production mode** |
| C9 space and `+` in the path | own project | same |

### D: unusual content of the file in a dependency

| Case | main | pull request |
|---|---|---|
| D1 empty, D2 not JSON | startup fails | fixed |
| D3 `productionMode` is a string, D4 `npmFolder` is null | startup fails | same |
| D5 only `externalStatsUrl` | used | same |

## Manual IDE checks

Install the pull request first (see above), then reload the Maven project.

Steps 1 to 3 need the token file of `ui`. An IDE does not run the Maven plugin,
so run `mvn install -DskipTests` in the root first and check that
`ui/target/classes/META-INF/VAADIN/config/flow-build-info.json` exists.
Without it, `ui-module.js` is not found, with and without the pull request
(B11, seen in IntelliJ on `main`). "Rebuild Project" can remove the file. The
other steps are not tested in a real IDE yet.

1. **IntelliJ, `ui` from the workspace.** Open the root project, run
   `mvn install -DskipTests`, start `Application`. Expected: project folder is
   `ui`, no "Ignoring the file" warning (B1).
2. **IntelliJ, `ui` from the local repository.** Unload or remove the `ui`
   module so that it comes from the local repository, start `Application`.
   Expected on the pull request: warning, folder is `app`, `ui-module.js` is
   not found (B2).
3. **IntelliJ with Tomcat.** Run configuration "Tomcat Server, Local", deploy
   `token-file-war:war exploded`. Check that `WEB-INF/lib` has the `ui` jar.
   Expected on the pull request: deployment fails (M3).
4. **IntelliJ, single module.** Install `bad-addon`, open `single` as a
   project, start `SingleApplication`. Expected: folder is `bad-addon` on
   `main`, `single` on the pull request (M4).
5. **IntelliJ with Gradle.** Open `gradle-multi`, start `Application` once
   with "Build and run using: Gradle" (expected as M2) and once with
   "IntelliJ IDEA".
6. **Eclipse.** Steps 1 and 4. For Gradle the output folder is `bin/main`,
   which Flow does not recognise as a project output folder.
