package chronicles.expansion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

final class LocalDialogueModel {
    private static final URI BASE = URI.create("http://127.0.0.1:17941/");
    private volatile Process owned;
    private volatile String apiKey = "";
    private boolean stopped;
    private Properties settings = new Properties();

    synchronized void load() {
        stopped = false;
        settings = new Properties();
        Path config = Path.of("config", "chronicles-dialogue.properties");
        if (Files.isRegularFile(config)) {
            try (var reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                settings.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                settings = new Properties();
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Cannot load local dialogue settings", e);
            }
        }
        apiKey = settings.getProperty("apiKey", "");
    }

    int limit() {
        try {
            return Math.max(100, Math.min(4000, Integer.parseInt(settings.getProperty("messageLimit", "2000"))));
        } catch (NumberFormatException ignored) {
            return 2000;
        }
    }

    boolean healthy() {
        HttpURLConnection health = null;
        try {
            health = open("health");
            return health.getResponseCode() == 200;
        } catch (IOException ignored) {
            return false;
        } finally {
            if (health != null) health.disconnect();
        }
    }

    void warmUp() {
        if (healthy()) return;
        synchronized (this) {
            if (stopped || owned != null && owned.isAlive()) return;
            if (!Boolean.parseBoolean(settings.getProperty("startLocalModel", "false"))) return;
            String exe = settings.getProperty("llama");
            String model = settings.getProperty("model");
            if (exe == null || model == null) return;
            try {
                if (!Files.isRegularFile(Path.of(exe)) || !Files.isRegularFile(Path.of(model))) return;
            } catch (java.nio.file.InvalidPathException e) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Invalid local model path", e);
                return;
            }
            List<String> command = new ArrayList<>(List.of(exe, "-m", model,
                "--host", "127.0.0.1", "--port", "17941", "--alias", "veil-npc",
                "-c", "4096", "--parallel", "1", "-t", "5", "--n-gpu-layers", "0"));
            String key = java.util.UUID.randomUUID() + "-" + java.util.UUID.randomUUID();
            command.addAll(List.of("--api-key", key));
            try {
                Files.createDirectories(Path.of("logs"));
                owned = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.appendTo(Path.of("logs", "chronicles-dialogue-model.log").toFile()))
                    .start();
                apiKey = key;
            } catch (IOException e) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Cannot launch local model", e);
            }
        }
    }

    synchronized void stop() {
        stopped = true;
        if (owned != null) {
            owned.destroy();
            owned = null;
        }
    }

    private HttpURLConnection open(String path) throws IOException {
        var connection = (HttpURLConnection) BASE.resolve(path).toURL().openConnection(java.net.Proxy.NO_PROXY);
        connection.setConnectTimeout(1500);
        connection.setReadTimeout(2500);
        connection.setInstanceFollowRedirects(false);
        if (!apiKey.isBlank()) connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        return connection;
    }

    String stream(Request request, JsonObject payload, Consumer<String> update) throws IOException, InterruptedException {
        request.check();
        warmUp();
        for (int attempt = 0; !healthy(); attempt++) {
            request.check();
            if (attempt == 10) throw new IOException("Local model is unavailable");
            Thread.sleep(300);
        }
        var connection = open("v1/chat/completions");
        StringBuilder answer = new StringBuilder();
        boolean finished = false;
        try {
            request.bind(connection);
            connection.setRequestMethod("POST");
            connection.setReadTimeout(25000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "text/event-stream");
            connection.setRequestProperty("Connection", "close");
            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (var output = connection.getOutputStream()) { output.write(body); }
            try (InputStream response = connection.getInputStream();
                 var reader = new BufferedReader(new InputStreamReader(response, StandardCharsets.UTF_8))) {
                long last = 0;
                for (String line; (line = boundedLine(reader, request)) != null;) {
                    request.check();
                    if (!line.startsWith("data:")) continue;
                    String data = line.substring(5).strip();
                    if ("[DONE]".equals(data)) { finished = true; break; }
                    var choices = JsonParser.parseString(data).getAsJsonObject().getAsJsonArray("choices");
                    if (choices == null || choices.isEmpty()) continue;
                    var content = choices.get(0).getAsJsonObject().getAsJsonObject("delta").get("content");
                    if (content == null || content.isJsonNull()) continue;
                    answer.append(content.getAsString());
                    if (answer.length() > 3000) throw new IOException("Output limit exceeded");
                    if (System.nanoTime() - last > 70_000_000L) {
                        update.accept(answer.toString());
                        last = System.nanoTime();
                    }
                }
            }
        } finally {
            connection.disconnect();
            request.connection = null;
        }
        request.check();
        if (!finished || answer.toString().isBlank()) throw new IOException("Incomplete model response");
        return answer.toString().strip();
    }

    // Bound allocation even when a local HTTP peer sends an unterminated SSE line.
    private static String boundedLine(BufferedReader reader, Request request) throws IOException {
        StringBuilder line = new StringBuilder();
        for (int ch; (ch = reader.read()) != -1;) {
            request.check();
            if (ch == '\n') return line.toString();
            if (line.length() >= 65536) throw new IOException("SSE line limit exceeded");
            line.append((char) ch);
        }
        return line.length() == 0 ? null : line.toString();
    }

    static final class Request {
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private volatile HttpURLConnection connection;

        void bind(HttpURLConnection value) {
            connection = value;
            if (cancelled.get()) {
                value.disconnect();
                check();
            }
        }

        void check() {
            if (cancelled.get()) throw new CancellationException();
        }

        void cancel() {
            if (!cancelled.compareAndSet(false, true)) return;
            HttpURLConnection current = connection;
            if (current != null) CompletableCancellation.close(current);
        }
    }

    private static final class CompletableCancellation {
        static void close(HttpURLConnection connection) {
            Thread thread = new Thread(connection::disconnect, "chronicles-cancel-http");
            thread.setDaemon(true);
            thread.start();
        }
    }
}
