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
    private final URI base;
    LocalDialogueModel() { this(17941); }
    LocalDialogueModel(int port) {
        if (port < 1 || port > 65535) throw new IllegalArgumentException("port");
        base = URI.create("http://127.0.0.1:" + port + "/");
    }
    private volatile Process owned;
    private volatile String apiKey = "";
    private volatile boolean stopped;
    private Properties settings = new Properties();

    synchronized void load() {
        load(Path.of("config", "chronicles-dialogue.properties"));
    }
    synchronized void load(Path config) {
        stopped = false;
        settings = new Properties();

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

    long timeoutNanos(){
        int seconds;
        try{seconds=Integer.parseInt(settings.getProperty("responseTimeoutSeconds","45"));}
        catch(NumberFormatException bad){seconds=45;}
        return Math.max(2,Math.min(90,seconds))*1_000_000_000L;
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

    boolean scripted(){return Boolean.parseBoolean(settings.getProperty("scriptedOnly","false"));}
    void warmUp() {
        if(scripted())return;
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
                "-c", "4096", "--parallel", "1", "-t", "5", "--n-gpu-layers", Boolean.parseBoolean(settings.getProperty("gpu", "false")) ? "99" : "0"));
            String key = java.util.UUID.randomUUID() + "-" + java.util.UUID.randomUUID();
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.environment().put("LLAMA_API_KEY", key);
            try {
                Files.createDirectories(Path.of("logs"));
                owned = builder.redirectErrorStream(true)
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
        apiKey = "";
        if (owned != null) {
            owned.destroy();
            owned = null;
        }
    }

    private HttpURLConnection open(String path) throws IOException {
        var connection = (HttpURLConnection) base.resolve(path).toURL().openConnection(java.net.Proxy.NO_PROXY);
        connection.setConnectTimeout(1500);
        connection.setReadTimeout(2500);
        connection.setInstanceFollowRedirects(false);
        if (!apiKey.isBlank()) connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        return connection;
    }

    String stream(Request request, JsonObject payload, Consumer<String> update) throws IOException, InterruptedException {
        request.check();
        if(stopped || scripted())throw new IOException("Model stopped");
        warmUp();
        long until=System.nanoTime()+15_000_000_000L;
        while(!healthy()){
            request.check();
            if(stopped || !Boolean.parseBoolean(settings.getProperty("startLocalModel","false")) || System.nanoTime()>until || owned==null || !owned.isAlive()) throw new IOException("Local model is unavailable");
            Thread.sleep(300);
        }
        var connection = open("v1/chat/completions");
        StringBuilder answer = new StringBuilder();
        boolean finished = false;
        try {
            request.bind(connection);
            connection.setRequestMethod("POST");
            connection.setReadTimeout((int)Math.min(25000L,timeoutNanos()/1_000_000L));
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "text/event-stream");
            connection.setRequestProperty("Connection", "close");
            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (var output = connection.getOutputStream()) { output.write(body); }
            if (connection.getResponseCode()!=200) throw new IOException("Local model HTTP error");
            try (InputStream response = connection.getInputStream();
                 var reader = new BufferedReader(new InputStreamReader(response, StandardCharsets.UTF_8.newDecoder()))) {
                long last = 0;
                for (String event; (event = SseDataReader.next(reader, request::check)) != null;) {
                    request.check();
                    String data = event.strip();
                    if (data.isEmpty()) continue;
                    if ("[DONE]".equals(data)) { finished = true; break; }
                    var choices = JsonParser.parseString(data).getAsJsonObject().getAsJsonArray("choices");
                    if (choices == null) throw new IOException("Missing local model choices");
                    if (choices.isEmpty()) continue; // usage-only frame
                    var content = choices.get(0).getAsJsonObject().getAsJsonObject("delta").get("content");
                    if (content == null || content.isJsonNull()) continue;
                    if (!content.isJsonPrimitive() || !content.getAsJsonPrimitive().isString())
                        throw new IOException("Expected text in local model response");
                    answer.append(content.getAsString());
                    if (answer.length() > 3000) throw new IOException("Output limit exceeded");
                    if (System.nanoTime() - last > 70_000_000L) {
                        update.accept(answer.toString());
                        last = System.nanoTime();
                    }
                }
            }
        } catch (RuntimeException invalid) {
            request.check();
            throw new IOException("Malformed local model response");
        } finally {
            request.connection = null;
            connection.disconnect();
        }
        request.check();
        if (!finished || answer.toString().isBlank()) throw new IOException("Incomplete model response");
        return answer.toString().strip();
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
