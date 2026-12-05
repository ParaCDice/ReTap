package edu.neumont.rawmilkclub.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Serves card images from local disk, downloading them from Scryfall the first time they are asked for.
 * The database keeps Scryfall's URL as the source; whether we have a copy is just whether the file exists.
 */
@Service
public class ImageCacher {

    private static final Logger log = LoggerFactory.getLogger(ImageCacher.class);
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_QUEUED = 8;                    // requests allowed to wait for a download
    private static final long SPACING_NANOS = 100_000_000L;     // 100 ms apart, so ~10 downloads/s overall

    private final CardService cards;
    private final ImageStorage storage;
    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)   // never leave scryfall.io
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final Object[] locks = new Object[64];
    private final Semaphore queue = new Semaphore(MAX_QUEUED);
    private long nextSlot = System.nanoTime();

    public ImageCacher(CardService cards, ImageStorage storage) {
        this.cards = cards;
        this.storage = storage;
        Arrays.setAll(locks, i -> new Object());
    }

    /** Returns the local storage key, downloading from Scryfall first if we don't have it yet. */
    public String ensureLocal(UUID cardId, FaceType variant) {
        String source = variant.get(cards.getImages(cardId));

        if (source == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such image");
        }

        String imagePath = URI.create(source).getPath();

        if (!imagePath.endsWith(".jpg") && !imagePath.endsWith(".webp")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Unsupported image format"
            );
        }

        String localKey = variant.storageKey(cardId);

        if (imagePath.endsWith(".jpg")) {
            localKey = localKey.replace(".webp", ".jpg");
        }

        if (storage.exists(localKey)) return localKey;

        // one download at a time per card + variant
        synchronized (locks[Math.floorMod(cardId.hashCode() * 31 + variant.ordinal(), locks.length)]) {
            if (!storage.exists(localKey)) {                    // another request may have finished
                throttledDownload(source, localKey);
                log.info("Cached {} for card {}", variant, cardId);
            }
        }
        return localKey;
    }

    /** Caps how many requests wait for a download and how fast we hit Scryfall overall. */
    private void throttledDownload(String source, String localKey) {
        try {
            if (!queue.tryAcquire(5, TimeUnit.SECONDS)) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Too many image downloads in progress, try again shortly");
            }
            try {
                pace();
                download(source, localKey);
            } finally {
                queue.release();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Interrupted", e);
        }
    }

    /** Spaces download starts at least SPACING_NANOS apart across all requests. */
    private synchronized void pace() throws InterruptedException {
        long now = System.nanoTime();
        long start = Math.max(now, nextSlot);
        nextSlot = start + SPACING_NANOS;
        if (start > now) TimeUnit.NANOSECONDS.sleep(start - now);
    }

    private void download(String url, String localKey) {
        URI uri = URI.create(url);
        String host = uri.getHost();
        // the source URL can be set through PUT /api/images/{id}, so never fetch arbitrary hosts
        if (!"https".equals(uri.getScheme()) || host == null
                || !(host.equals("scryfall.io") || host.endsWith(".scryfall.io"))) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Refusing to download from " + host);
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .header("User-Agent", "RawMilkClub/1.0 (contacts: {pparadise@student.neumont.edu, sguillory@student.neumont.edu, itsamber@proton.me})")
                    .header("Accept", "image/webp")
                    .timeout(Duration.ofSeconds(30))
                    .GET().build();
            HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = res.body()) {
                String type = res.headers().firstValue("Content-Type").orElse("").split(";")[0].trim();
                String expectedType = localKey.endsWith(".jpg") ? "image/jpeg" : "image/webp";

                if (res.statusCode() != 200 || !type.equals(expectedType)) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "Scryfall returned " + res.statusCode() + " " + type);
                }
                byte[] bytes = in.readNBytes(MAX_BYTES + 1);
                if (bytes.length > MAX_BYTES) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image too large");
                }
                storage.save(localKey, new ByteArrayInputStream(bytes));
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Download failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Download interrupted", e);
        }
    }
}