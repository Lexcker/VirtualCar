package org.example;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class TelemetryClient {

    private static final URI URL = URI.create("http://127.0.0.1:8080/telemetry");

    private final Consumer<TelemetryData> onData;
    private final Consumer<Boolean> onConnected;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicBoolean active = new AtomicBoolean(false);

    private Thread worker;
    private HttpClient http;

    public TelemetryClient(Consumer<TelemetryData> onData, Consumer<Boolean> onConnected) {
        this.onData = onData;
        this.onConnected = onConnected;
    }

    public synchronized void start() {
        if (active.getAndSet(true)) return;
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        worker = Thread.ofVirtual().name("car-sse").start(this::loop);
    }

    public synchronized void stop() {
        active.set(false);
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
        if (http != null) {
            http.close();
            http = null;
        }
    }

    private void loop() {
        HttpRequest req = HttpRequest.newBuilder(URL)
                .header("Accept", "text/event-stream")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        while (active.get()) {
            onConnected.accept(false);
            try {
                var resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() != 200) {
                    sleep(1500);
                    continue;
                }
                onConnected.accept(true);

                try (var reader = new BufferedReader(new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
                    String line;
                    while (active.get() && (line = reader.readLine()) != null) {
                        if (line.startsWith("data:")) {
                            String json = line.substring(5).trim();
                            if (!json.isEmpty()) {
                                onData.accept(mapper.readValue(json, TelemetryData.class));
                            }
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ignored) {
                onConnected.accept(false);
                sleep(1500);
            }
        }
        onConnected.accept(false);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
