package edu.neumont.rawmilkclub.data;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MappingIterator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.zip.GZIPInputStream;

@Component
public class ScryfallDownloader {

    private static final Logger log = LoggerFactory.getLogger(ScryfallDownloader.class);
    private static final URI BULK_DATA_URI = URI.create("https://api.scryfall.com/bulk-data");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper;
    private final Path dataDir;

    public ScryfallDownloader(ObjectMapper mapper,
                              @Value("${app.scryfall.data-dir:./data}") String dataDir) {
        this.mapper = mapper;
        this.dataDir = Path.of(dataDir);
    }

    public Path downloadLatest() throws IOException, InterruptedException {
        Files.createDirectories(dataDir);

        URI downloadUri = findDownloadUri();

        Path tmp = dataDir.resolve("default-cards.jsonl.gz.part");
        Path target = dataDir.resolve("default-cards.jsonl.gz");

        try {
            HttpResponse<Path> res = http.send(request(downloadUri),
                    HttpResponse.BodyHandlers.ofFile(tmp));
            if (res.statusCode() != 200) {
                throw new IOException("Download failed, HTTP " + res.statusCode());
            }

            int count = verify(tmp);

            Files.move(tmp, target,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            log.info("Saved {} cards to {} ({} bytes)", count, target, Files.size(target));
            return target;
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private URI findDownloadUri() throws IOException, InterruptedException {
        HttpResponse<InputStream> res = http.send(request(BULK_DATA_URI),
                HttpResponse.BodyHandlers.ofInputStream());

        try (InputStream in = res.body()) {
            if (res.statusCode() != 200) {
                throw new IOException("Bulk data request failed, HTTP " + res.statusCode());
            }
            for (JsonNode item : mapper.readTree(in).path("data")) {
                if ("default_cards".equals(item.path("type").asString(""))) {
                    String link = item.path("jsonl_download_uri").asString("");
                    if (link.isBlank()) {
                        throw new IOException("default_cards entry has no jsonl_download_uri");
                    }
                    return URI.create(link);
                }
            }
        }
        throw new IOException("No default_cards entry in Scryfall bulk data");
    }

    private int verify(Path file) throws IOException {
        int count = 0;
        try (InputStream in = new GZIPInputStream(Files.newInputStream(file));
             MappingIterator<JsonNode> rows = mapper.readerFor(JsonNode.class).readValues(in)) {
            while (rows.hasNextValue()) {
                if (!rows.nextValue().isObject()) {
                    throw new IOException("Expected one card object per line");
                }
                count++;
            }
        }
        if (count == 0) {
            throw new IOException("Scryfall download contained no cards");
        }
        return count;
    }

    private HttpRequest request(URI uri) {
        return HttpRequest.newBuilder(uri)
                .header("User-Agent", "RawMilkClub/1.0 (contacts: {pparadise@student.neumont.edu, sguillory@student.neumont.edu, itsamber@proton.me})")
                .header("Accept", "application/json;q=0.9,*/*;q=0.8")
                .timeout(Duration.ofMinutes(5))
                .GET()
                .build();
    }
}