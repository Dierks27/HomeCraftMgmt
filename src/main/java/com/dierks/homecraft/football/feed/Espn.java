package com.dierks.homecraft.football.feed;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;

/**
 * The reads from ESPN's public address, the one its own website uses: no key, no account, nothing about anybody here. Never on
 * the main thread: {@link FootballFeed} sees to that and to how often. One read takes {@link #SECONDS} at the most, packed
 * with gzip, cut off at a size; a redirect is followed only within the same host.
 */
final class Espn implements FootballFeed.Fetcher {

    static final String HOME = "https://site.api.espn.com/apis/site/v2/sports/football/nfl/";
    static final int SECONDS = 8;
    /** One game is about 600 KB unpacked, 60 packed. */
    static final int MAX_PACKED = 4 * 1024 * 1024;
    static final int MAX_BYTES = 12 * 1024 * 1024;
    private static final int HOPS = 2;

    /** Made by the first read, in the background: making it takes a good while the first time. */
    private HttpClient client;
    private boolean closed;

    private synchronized HttpClient client() throws IOException {
        if (closed) {
            throw new IOException("closed");
        }
        if (client == null) {
            client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(SECONDS))
                    .proxy(ProxySelector.getDefault())
                    .followRedirects(HttpClient.Redirect.NEVER) // see next()
                    .build();
        }
        return client;
    }

    @Override
    public String get(String path) throws IOException, InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS);
        URI at = URI.create(HOME + path);
        for (int hop = 0; ; hop++) {
            HttpResponse<byte[]> r = ask(at, end - System.nanoTime());
            int code = r.statusCode();
            if (code / 100 == 2) {
                return new String(unpack(r.body(), r.headers().firstValue("Content-Encoding").orElse("")), StandardCharsets.UTF_8);
            }
            if (code / 100 != 3 || hop >= HOPS) {
                throw new IOException("HTTP " + code);
            }
            at = next(at, r.headers().firstValue("Location").orElse(""));
        }
    }

    private HttpResponse<byte[]> ask(URI at, long nanos) throws IOException, InterruptedException {
        HttpRequest q = HttpRequest.newBuilder(at)
                .timeout(Duration.ofSeconds(SECONDS))
                .header("User-Agent", "Mozilla/5.0")
                .header("Accept", "application/json")
                .header("Accept-Encoding", "gzip")
                .GET().build();
        // the request's own timeout ends with the first byte; this one holds for the whole answer
        CompletableFuture<HttpResponse<byte[]>> f =
                client().sendAsync(q, HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(), MAX_PACKED));
        try {
            return f.get(Math.max(1, nanos), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            f.cancel(true);
            throw new IOException("no answer in " + SECONDS + " seconds");
        } catch (InterruptedException e) {
            f.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            throw e.getCause() instanceof IOException io ? io : new IOException(e.getCause());
        }
    }

    /** Where a redirect leads, when that is the same host over https; anything else is an error. */
    static URI next(URI from, String location) throws IOException {
        try {
            URI to = from.resolve(location);
            if (!location.isBlank() && "https".equals(to.getScheme()) && from.getHost().equalsIgnoreCase(to.getHost()) && to.getPort() == from.getPort()) {
                return to;
            }
        } catch (IllegalArgumentException e) {
            // no address at all
        }
        throw new IOException("sent somewhere else");
    }

    static byte[] unpack(byte[] body, String encoding) throws IOException {
        if (!encoding.toLowerCase(java.util.Locale.ROOT).contains("gzip")) {
            return body;
        }
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(body))) {
            byte[] all = in.readNBytes(MAX_BYTES + 1);
            if (all.length > MAX_BYTES) {
                throw new IOException("the answer is too big");
            }
            return all;
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        if (client != null) {
            client.shutdownNow();
        }
    }
}
