# Reproducer: UI hangs when a push message is lost while a client message is pending

Issue: [vaadin/flow#28174](https://github.com/vaadin/flow/issues/28174).
Fix: [vaadin/flow#28205](https://github.com/vaadin/flow/pull/28205).

With `@Push(transport = Transport.WEBSOCKET)`, a push message is lost and the
user clicks a button before the client gives up waiting for it (5 seconds).
The client then sends the click again every 5 seconds and never asks for the
resynchronization. The UI stays in the `loading` state until the page is
reloaded.

## The app

- `PushView` (`/`) pushes a counter every 500 ms and counts button clicks on
  the server.
- `lossy-push.js` is inlined into the page. It loses messages of the push
  WebSocket, selected with the `lose` query parameter, and logs what happens
  after that in the browser console and in `window.lossyPush.log`.

## Manual steps

1. `mvn spring-boot:run`
2. Open http://localhost:8080/?lose=push
3. The counter stops at 5: one push message was lost. Click the button within
   5 seconds.

Expected: about 5 seconds after the loss the counter goes on and the click is
counted once. Actual on 25.4.1: the counter stays at 5 and the click at 0.
Without the click, or with `/?lose=push&transport=WEBSOCKET_XHR`, the UI
recovers.

## Automated test

```
mvn verify -Pit
```

`LostPushIT` opens the page in Chromium with Playwright for Java, which
downloads its own browser on the first run. For another port, set the `PORT`
environment variable and `-Dit.base.url=http://localhost:<port>/`.

Results on 2026-12-29, production build. "25.4.1 + fix" is Vaadin 25.4.1 where
only `flow-client` is replaced, by 25.4.1 with commit `95860fbc12` of the pull
request.

| Test | Lost | 25.4.1 | 25.4.1 + fix |
|---|---|---|---|
| `websocket_nothingLost` | nothing | pass | pass |
| `websocket_pushLost_noClick` | push | pass | pass |
| `websocketXhr_pushLost_clickPending` | push | pass | pass |
| `websocket_pushLost_clickPending` | push | **hangs** | pass, resync 5 s after the loss |
| `websocket_pushAndResponseLost` | push, response to the click | **hangs** | pass, resync 5.5 s after the loss |
| `websocket_pushAndClickLost` | push, click | **hangs** | pass, resync 11 s after the loss |

Every test also checks that the click is counted exactly once and that a new
click works after the recovery.

`websocket_pushLost_clickPending` on 25.4.1:

```
  3.10s LOST server push     syncId=7 clientId=1
  3.11s      client message  clientId=1 CLICK
  3.12s      server response syncId=8 clientId=2
  8.12s      client message  clientId=1 CLICK
  8.12s      server response syncId=8 clientId=2
 13.12s      client message  clientId=1 CLICK
 13.12s      server response syncId=8 clientId=2
 ... the same every 5 seconds
```

With the fix (the last click is the new click of the test):

```
  3.46s LOST server push     syncId=7 clientId=1
  3.47s      client message  clientId=1 CLICK
  3.48s      server response syncId=8 clientId=2
  8.49s      client message  clientId=2 RESYNC
  8.51s      server response syncId=19 clientId=3 RESYNC
  9.27s      client message  clientId=3 CLICK
  9.29s      server response syncId=21 clientId=4
```

In `websocket_pushAndClickLost` the server never received the click, so the
client must send it again before the resynchronization. That is why it needs
one more round of 5 seconds.

## Test the fix

1. In a clone of vaadin/flow:

   ```
   git switch --detach 25.4.1
   git fetch origin pull/28205/head
   git cherry-pick 95860fbc12e82ba52cad8572d0a821a2a4a40be0
   ```

2. In `flow-client/pom.xml`, set the parent version to `25.4.1`, add an empty
   `<relativePath/>` to the parent, and add
   `<version>25.4.1-pr-28205</version>` below the parent. Then:

   ```
   mvn -f flow-client/pom.xml install -DskipTests
   ```

3. In this project:

   ```
   mvn clean verify -Pit -Dflow-client.version=25.4.1-pr-28205
   ```

`pom.xml` sets `forceProductionBuild`, because the pre-built production bundle
contains the released `flow-client`.
