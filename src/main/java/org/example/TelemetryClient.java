package org.example;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class TelemetryClient {

    private final String url;
    private final Consumer<TelemetryData> onData;
    private final Consumer<Boolean> onConnectionChange;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread workerThread;

    public TelemetryClient(String url,
                           Consumer<TelemetryData> onData,
                           Consumer<Boolean> onConnectionChange) {
        this.url = url;
        this.onData = onData;
        this.onConnectionChange = onConnectionChange;
    }

    public void start() {
        if (running.compareAndSet(false, true)) {
            workerThread = new Thread(this::runLoop, "telemetry-sse-client");
            workerThread.setDaemon(true);
            workerThread.start();
        }
    }

    public void stop() {
        running.set(false);
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    private void runLoop() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

        while (running.get()) {
            onConnectionChange.accept(false);

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Accept", "text/event-stream")
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<InputStream> response =
                        client.send(request, HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() != 200) {
                    sleepQuietly(1500);
                    continue;
                }

                onConnectionChange.accept(true);

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {

                    String line;
                    while (running.get() && (line = reader.readLine()) != null) {
                        if (line.startsWith("data:")) {
                            String json = line.substring(5).trim();
                            TelemetryData data = TelemetryData.fromJson(json);
                            onData.accept(data);
                        }
                    }
                }
            } catch (Exception ignored) {
                onConnectionChange.accept(false);
            }

            sleepQuietly(1500);
        }

        onConnectionChange.accept(false);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
