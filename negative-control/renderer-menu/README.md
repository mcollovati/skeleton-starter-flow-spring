# Negative control: LitRenderer and ContextMenu through page calls

NOT part of the application. These are copies of the 25.4.0-rc4
`LitRenderer` and `ContextMenuBase` (flow-components tag 25.4.0-rc4), changed
to make the call that vaadin/flow-components#10891 keeps as an element call
a page call with an `@OptionalElement` argument instead:

- `LitRenderer` sets a declared template with `LeakyLitRendererJs` (page call)
  instead of `LitRendererJs.setCompiledLitRenderer` (element call).
- `ContextMenuBase` installs the target connector with `LeakyContextMenuJs`
  (page call) instead of `ContextMenuJs.initTargetConnector` (element call).

In the Spring Boot jar, the classes of the application are loaded before the
library jars, so these copies replace the real ones.

To run it, on a copy of the project:

```bash
cp -r negative-control/renderer-menu/src .
mvn clean package -DskipTests -Dvaadin.force.production.build=true
java -jar target/spring-skeleton-1.0-SNAPSHOT.jar --server.port=8090 &
mvn -Pit failsafe:integration-test -Dit.test=RendererMenuVisibilityIT \
    -Dit.baseUrl=http://localhost:8090
```

Result on 2026-12-10: 4 of 10 fail. LR1, LR2, LR4 and LR5 fail with "sent
while hidden": the template captures reach the browser while the component
is hidden. LR3 and CM1–CM5 pass; see docs/PAGE-CALLS-NOTES.md for why.
