package org.vaadin.example.tests;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An HTTP client with its own session, which can talk to a Vaadin UI. It does
 * not follow redirects.
 */
class Browser {

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .cookieHandler(new CookieManager()).build();
    private final String baseUrl;

    /** The URL includes the prefix of the Vaadin servlet. */
    Browser(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20)).header("Accept", "text/html");
    }

    HttpResponse<String> send(HttpRequest.Builder request)
            throws IOException, InterruptedException {
        return client.send(request.build(),
                HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> get(String path)
            throws IOException, InterruptedException {
        return send(request(path).GET());
    }

    CompletableFuture<HttpResponse<String>> getAsync(String path) {
        return client.sendAsync(request(path).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    /** Submits the login form. */
    HttpResponse<String> login(String user)
            throws IOException, InterruptedException {
        return login("/login", user);
    }

    HttpResponse<String> login(String path, String user)
            throws IOException, InterruptedException {
        return send(request(path)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(BodyPublishers.ofString(
                        "username=" + user + "&password=" + user)));
    }

    /**
     * Calls a Flux method with the push connection of Hilla and returns all
     * text until {@code end}.
     */
    CompletableFuture<String> subscribe(String endpoint, String method,
            String end) throws Exception {
        CompletableFuture<String> result = new CompletableFuture<>();
        StringBuilder received = new StringBuilder();
        CompletableFuture<Void> handshake = new CompletableFuture<>();
        WebSocket socket = client.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(URI.create(baseUrl.replaceFirst("http", "ws")
                        + "/HILLA/push?X-Atmosphere-Framework=4.0.1-javascript"
                        + "&X-Atmosphere-Transport=websocket"
                        + "&X-Atmosphere-TrackMessageSize=true"
                        + "&Content-Type=application/json;%20charset=UTF-8"
                        + "&X-atmo-protocol=true&X-Atmosphere-tracking-id=0"),
                        new WebSocket.Listener() {
                            @Override
                            public CompletionStage<?> onText(
                                    WebSocket webSocket, CharSequence data,
                                    boolean last) {
                                received.append(data);
                                handshake.complete(null);
                                if (received.indexOf(end) >= 0) {
                                    result.complete(received.toString());
                                }
                                webSocket.request(1);
                                return null;
                            }
                        })
                .get(10, TimeUnit.SECONDS);
        handshake.get(10, TimeUnit.SECONDS);
        socket.sendText("""
                {"@type":"subscribe","id":"0","endpointName":"%s",\
                "methodName":"%s","params":[]}""".formatted(endpoint, method),
                true);
        return result;
    }

    /**
     * Opens a view with the two requests that the browser sends after it has
     * loaded the page: init, and the navigation to the route.
     */
    Ui open(String route) throws IOException, InterruptedException {
        HttpResponse<String> init = get(
                "/?v-r=init&query=&location=" + route);
        assertEquals(200, init.statusCode(), "init request");
        return new Ui(init, route);
    }

    static String find(String regex, String text) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        assertTrue(matcher.find(), regex + " is not in the response");
        return matcher.group(1);
    }

    /** A UI in the session of this browser. */
    class Ui {
        final HttpResponse<String> init;
        /** The UIDL response of the navigation. */
        final String content;
        private final String uiId;
        private final String csrfToken;
        private final String pushId;
        private int clientId;

        private Ui(HttpResponse<String> init, String route)
                throws IOException, InterruptedException {
            this.init = init;
            uiId = find("\"v-uiId\":(\\d+)", init.body());
            csrfToken = find("\"Vaadin-Security-Key\":\"([^\"]+)\"",
                    init.body());
            pushId = find("\"Vaadin-Push-ID\":\"([^\"]+)\"", init.body());
            content = rpc("""
                    {"type":"event","node":1,"event":"ui-navigate",\
                    "data":{"route":"%s","query":"","appShellTitle":"",\
                    "historyState":null,"trigger":""}}""".formatted(route));
        }

        String rpc(String invocation)
                throws IOException, InterruptedException {
            HttpResponse<String> response = send(
                    request("/?v-r=uidl&v-uiId=" + uiId)
                            .header("Content-Type", "application/json")
                            .POST(BodyPublishers.ofString("""
                                    {"csrfToken":"%s","rpc":[%s],"syncId":%d,\
                                    "clientId":%d}""".formatted(csrfToken,
                                    invocation, clientId, clientId))));
            clientId++;
            assertEquals(200, response.statusCode(), "UIDL request");
            return response.body();
        }

        /** Clicks the element with the given id. */
        String click(String id) throws IOException, InterruptedException {
            String node = find("\"node\":(\\d+),\"type\":\"put\","
                    + "\"key\":\"id\",\"feat\":\\d+,\"value\":\"" + id + "\"",
                    content);
            return rpc("{\"type\":\"event\",\"node\":" + node
                    + ",\"event\":\"click\",\"data\":{}}");
        }

        private String pushPath(String transport) {
            return "/VAADIN/push?v-r=push&v-uiId=" + uiId + "&v-pushId="
                    + URLEncoder.encode(pushId, StandardCharsets.UTF_8)
                    + "&X-Atmosphere-Framework=4.0.1-javascript"
                    + "&X-Atmosphere-Transport=" + transport
                    + "&X-Atmosphere-TrackMessageSize=true"
                    + "&Content-Type=application/json;%20charset=UTF-8"
                    + "&X-atmo-protocol=true&X-Atmosphere-tracking-id=";
        }

        /** Atmosphere's handshake. Returns the path of the poll requests. */
        String connectLongPolling() throws IOException, InterruptedException {
            HttpResponse<String> response = get(
                    pushPath("long-polling") + "0");
            assertEquals(200, response.statusCode(), "push handshake");
            return pushPath("long-polling")
                    + find("\\|([0-9a-f-]{36})\\|", response.body());
        }

        /** Connects a WebSocket and returns all text until {@code end}. */
        CompletableFuture<String> connectWebSocket(String end)
                throws Exception {
            CompletableFuture<String> result = new CompletableFuture<>();
            StringBuilder received = new StringBuilder();
            CompletableFuture<Void> handshake = new CompletableFuture<>();
            client.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10))
                    .buildAsync(
                            URI.create(baseUrl.replaceFirst("http", "ws")
                                    + pushPath("websocket") + "0"),
                            new WebSocket.Listener() {
                                @Override
                                public CompletionStage<?> onText(
                                        WebSocket webSocket, CharSequence data,
                                        boolean last) {
                                    received.append(data);
                                    handshake.complete(null);
                                    if (received.indexOf(end) >= 0) {
                                        result.complete(received.toString());
                                    }
                                    webSocket.request(1);
                                    return null;
                                }
                            })
                    .get(10, TimeUnit.SECONDS);
            handshake.get(10, TimeUnit.SECONDS);
            return result;
        }
    }
}
