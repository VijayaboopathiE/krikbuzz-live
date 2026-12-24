package com.krikbuzz.backend;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class WebSocketLoadCheck implements WebSocket.Listener {
    private static final int FANS = 50;
    private static final int BALLS = 10;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6)).build();

    // Only read the scalar fields used by this check from Krikbuzz's flat JSON.
    private static final Pattern FIELD = Pattern.compile(
            "\"(type|seq|lastSequence|createdAt)\"\\s*:\\s*(?:\"([^\"]*)\"|([0-9.]+))");

    private final int id;
    private final StringBuilder frame = new StringBuilder();
    private final Map<Long, Instant> arrivals = new ConcurrentHashMap<>();
    private final Map<Long, Instant> created = new ConcurrentHashMap<>();
    private long last;
    private volatile String failure;
    private WebSocket socket;

    private WebSocketLoadCheck(int id, long since) {
        this.id = id;
        this.last = since;
    }

    private static String field(String json, String name) {
        Matcher m = FIELD.matcher(json);
        while (m.find()) {
            if (m.group(1).equals(name)) {
                return m.group(2) != null ? m.group(2) : m.group(3);
            }
        }
        throw new IllegalArgumentException("Missing field: " + name);
    }

    private static Instant timestamp(String value) {
        if (value.contains("T")) return Instant.parse(value);
        BigDecimal number = new BigDecimal(value);
        if (number.compareTo(BigDecimal.valueOf(1_000_000_000_000L)) >= 0) {
            return Instant.ofEpochMilli(number.longValueExact());
        }
        return Instant.ofEpochSecond(number.longValue(),
                number.remainder(BigDecimal.ONE).movePointRight(9).longValue());
    }

    private static long latest(String base) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/api/matches/demo"))
                .timeout(Duration.ofSeconds(6)).GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("GET /api/matches/demo returned " + response.statusCode());
        }
        return Long.parseLong(field(response.body(), "lastSequence"));
    }

    @Override
    public void onOpen(WebSocket ws) {
        ws.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence part, boolean complete) {
        Instant receivedAt = Instant.now();
        frame.append(part);
        try {
            if (complete) {
                String json = frame.toString();
                frame.setLength(0);
                if ("ball".equals(field(json, "type"))) {
                    long seq = Long.parseLong(field(json, "seq"));
                    if (seq != last + 1) {
                        fail("expected seq " + (last + 1) + ", got " + seq);
                    }
                    last = seq;
                    created.put(seq, timestamp(field(json, "createdAt")));
                    arrivals.putIfAbsent(seq, receivedAt);
                }
            }
        } catch (RuntimeException ex) {
            fail("invalid message: " + ex.getMessage());
        }
        ws.request(1);
        return null;
    }

    private void fail(String reason) {
        if (failure == null) failure = "Client " + id + ": " + reason;
    }

    @Override
    public void onError(WebSocket ws, Throwable error) {
        fail(error.toString());
    }

    @Override
    public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
        fail("socket closed early, status " + code);
        return null;
    }

    private static void measure(List<WebSocketLoadCheck> fans, long baseline)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45);
        int count = 0;
        int late = 0;
        long worst = 0;
        boolean success = true;
        for (long seq = baseline + 1; seq <= baseline + BALLS; seq++) {
            final long target = seq;
            while (System.nanoTime() < deadline
                    && fans.stream().noneMatch(f -> f.failure != null)
                    && fans.stream().anyMatch(f -> !f.arrivals.containsKey(target))) {
                Thread.sleep(20);
            }

            int delivered = 0;
            long maxDelay = 0;
            for (WebSocketLoadCheck fan : fans) {
                Instant arrival = fan.arrivals.get(seq);
                if (arrival == null) continue;
                delivered++;
                long delay = Duration.between(fan.created.get(seq), arrival).toNanos();
                if (delay < 0) {
                    throw new IllegalStateException("Clock mismatch. Check server and client time.");
                }
                if (delay >= 1_000_000_000L) late++;
                maxDelay = Math.max(maxDelay, delay);
            }

            count += delivered;
            worst = Math.max(worst, maxDelay);
            System.out.printf("seq=%d  received=%d/%d  slowest=%.2f ms%n",
                    seq, delivered, FANS, maxDelay / 1_000_000.0);
            for (WebSocketLoadCheck fan : fans) {
                if (fan.failure != null) {
                    System.err.println(fan.failure);
                    success = false;
                }
            }
            if (delivered != FANS || !success) break;
        }

        System.out.printf("Deliveries: %d/%d | >= 1 second: %d | Max: %.2f ms%n",
                count, FANS * BALLS, late, worst / 1_000_000.0);
        if (!success || count != FANS * BALLS || late > 0) {
            throw new AssertionError("FAIL: check sequence, connection, timeout or delivery latency");
        }
        System.out.println("PASS: 50 clients received the same 10 live balls in order, each under 1 second.");
    }

    public static void main(String[] args) throws Exception {
        String base = (args.length == 0 ? "http://localhost:8080" : args[0])
                .replaceAll("/+$", "");
        long since = latest(base);
        URI uri = URI.create(base.replaceFirst("^http", "ws")
                + "/ws?matchId=demo&since=" + since);
        List<WebSocketLoadCheck> fans = new ArrayList<>();
        try {
            for (int i = 1; i <= FANS; i++) {
                WebSocketLoadCheck fan = new WebSocketLoadCheck(i, since);
                fan.socket = HTTP.newWebSocketBuilder()
                        .connectTimeout(Duration.ofSeconds(6)).buildAsync(uri, fan).join();
                fans.add(fan);
            }
            // Ignore the warm-up deliveries received while opening connections.
            long baseline = latest(base);
            System.out.println("Connected: " + fans.size() + " | First measured seq: " + (baseline + 1));
            measure(fans, baseline);
        } finally {
            for (WebSocketLoadCheck fan : fans) {
                try {
                    fan.socket.sendClose(WebSocket.NORMAL_CLOSURE, "done");
                } catch (RuntimeException ignored) {
                    fan.socket.abort();
                }
            }
        }
    }
}
