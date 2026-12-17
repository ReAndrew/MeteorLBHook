package meteordevelopment.meteorclient.utils.network;

import com.google.gson.Gson;
import meteordevelopment.meteorcompat.BugNotifier;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Minimal Meteor-style HTTP helper on java.net.http. */
public class Http {
    public static final int SUCCESS = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final Gson GSON = new Gson();

    private enum Method { GET, POST }

    public static Request get(String url) { return new Request(Method.GET, url); }

    public static Request post(String url) { return new Request(Method.POST, url); }

    public static class Request {
        private final HttpRequest.Builder builder;
        private final Method method;
        private HttpRequest.BodyPublisher body = HttpRequest.BodyPublishers.noBody();
        private boolean ignore;
        private Consumer<Exception> handler;

        private Request(Method method, String url) {
            this.method = method;
            this.builder = HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "Meteor Client");
        }

        public Request header(String name, String value) { builder.header(name, value); return this; }

        public Request bearer(String token) { return header("Authorization", "Bearer " + token); }

        public Request bodyString(String s) { body = HttpRequest.BodyPublishers.ofString(s); return this; }

        public Request bodyForm(String s) { header("Content-Type", "application/x-www-form-urlencoded"); return bodyString(s); }

        public Request bodyJson(String s) { header("Content-Type", "application/json"); return bodyString(s); }

        public Request bodyJson(Object o) { return bodyJson(GSON.toJson(o)); }

        public Request ignoreExceptions() { ignore = true; return this; }

        public Request exceptionHandler(Consumer<Exception> handler) { this.handler = handler; return this; }

        private <T> HttpResponse<T> run(HttpResponse.BodyHandler<T> h) {
            try {
                return CLIENT.send(builder.method(method.name(), body).build(), h);
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                if (handler != null) handler.accept(e);
                else if (!ignore) BugNotifier.report("HTTP " + method, e);
                return null;
            }
        }

        public void send() { run(HttpResponse.BodyHandlers.discarding()); }

        public HttpResponse<Void> sendResponse() { return run(HttpResponse.BodyHandlers.discarding()); }

        public InputStream sendInputStream() { var r = sendInputStreamResponse(); return r == null ? null : r.body(); }

        public HttpResponse<InputStream> sendInputStreamResponse() { return run(HttpResponse.BodyHandlers.ofInputStream()); }

        public String sendString() { var r = sendStringResponse(); return r == null ? null : r.body(); }

        public HttpResponse<String> sendStringResponse() { return run(HttpResponse.BodyHandlers.ofString()); }

        public Stream<String> sendLines() { var r = sendLinesResponse(); return r == null ? null : r.body(); }

        public HttpResponse<Stream<String>> sendLinesResponse() { return run(HttpResponse.BodyHandlers.ofLines()); }

        public <T> T sendJson(Type type) {
            var r = sendStringResponse();
            return r == null ? null : GSON.fromJson(r.body(), type);
        }

        public <T> HttpResponse<T> sendJsonResponse(Type type) {
            return run(info -> HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofString(java.nio.charset.StandardCharsets.UTF_8),
                    s -> GSON.<T>fromJson(s, type)));
        }
    }
}
