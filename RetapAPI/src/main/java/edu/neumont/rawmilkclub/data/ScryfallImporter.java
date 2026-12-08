package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import edu.neumont.rawmilkclub.model.CardFace;
import edu.neumont.rawmilkclub.model.CardImages;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MappingIterator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPInputStream;

/** Imports a Scryfall default-cards dump: inserts new cards, refreshes existing ones. */
@Component
public class ScryfallImporter {

    private static final Logger log = LoggerFactory.getLogger(ScryfallImporter.class);
    private static final int BATCH_SIZE = 500;

    private final ObjectMapper mapper;
    private final CardRepository cards;
    private final TransactionTemplate tx;

    public ScryfallImporter(ObjectMapper mapper, CardRepository cards,
                            PlatformTransactionManager txManager) {
        this.mapper = mapper;
        this.cards = cards;
        this.tx = new TransactionTemplate(txManager);
    }

    public record Result(int inserted, int updated, int skipped, Instant startedAt) {}

    public Result importFrom(Path file) throws IOException {
        Instant startedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        int inserted = 0, updated = 0, skipped = 0;

        try (InputStream in = new GZIPInputStream(Files.newInputStream(file));
             MappingIterator<JsonNode> rows = mapper.readerFor(JsonNode.class).readValues(in)) {

            List<Card> batch = new ArrayList<>(BATCH_SIZE);
            while (rows.hasNextValue()) {
                Card card = toCard(rows.nextValue(), startedAt);
                if (card == null) {
                    skipped++;
                    continue;
                }
                batch.add(card);
                if (batch.size() == BATCH_SIZE) {
                    int[] r = saveBatch(batch, startedAt);
                    inserted += r[0];
                    updated += r[1];
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                int[] r = saveBatch(batch, startedAt);
                inserted += r[0];
                updated += r[1];
            }
        }

        log.info("Scryfall import done: {} inserted, {} updated, {} skipped", inserted, updated, skipped);
        return new Result(inserted, updated, skipped, startedAt);
    }

    private int[] saveBatch(List<Card> incoming, Instant startedAt) {
        return tx.execute(status -> {
            List<UUID> ids = incoming.stream().map(Card::getId).toList();
            Map<UUID, Card> existing = new HashMap<>();
            for (Card c : cards.findAllById(ids)) {
                existing.put(c.getId(), c);
            }

            List<Card> toSave = new ArrayList<>(incoming.size());
            int ins = 0, upd = 0;
            for (Card in : incoming) {
                Card db = existing.get(in.getId());
                if (db == null) {
                    toSave.add(in);
                    ins++;
                } else {
                    db.setName(in.getName());
                    db.setLayout(in.getLayout());
                    db.setScryfallUri(in.getScryfallUri());
                    db.setImageStatus(in.getImageStatus());
                    db.setSetName(in.getSetName());
                    db.setSetCode(in.getSetCode());
                    db.setCollectorNumber(in.getCollectorNumber());
                    db.setFaceOne(in.getFaceOne());
                    db.setFaceTwo(in.getFaceTwo());
                    mergeImages(db, in.getImages());
                    db.setFetchedAt(startedAt);
                    toSave.add(db);
                    upd++;
                }
            }
            cards.saveAll(toSave);
            return new int[]{ins, upd};
        });
    }

    private void mergeImages(Card db, CardImages fresh) {
        if (fresh == null) return;                      // keep what we have
        CardImages current = db.getImages();
        if (current == null) {
            db.setImages(fresh);
        } else {
            current.update(fresh.getFaceOneThumbKey(), fresh.getFaceOneGridKey(),
                    fresh.getFaceTwoThumbKey(), fresh.getFaceTwoGridKey());
        }
    }

    private Card toCard(JsonNode n, Instant startedAt) {
        String id = n.path("id").asText(null);
        String name = n.path("name").asText(null);
        String layout = n.path("layout").asText(null);
        String uri = n.path("scryfall_uri").asText(null);
        String imageStatus = n.path("image_status").asText(null);
        String setName = n.path("set_name").asText(null);
        if (id == null || name == null || layout == null || uri == null
                || imageStatus == null || setName == null) {
            return null;
        }

        JsonNode faces = n.path("card_faces");
        JsonNode first = faces.size() > 0 ? faces.get(0) : n;
        JsonNode second = faces.size() > 1 ? faces.get(1) : null;

        Card card = new Card(UUID.fromString(id), name, layout, URI.create(uri),
                imageStatus, setName, toFace(first, name));
        
        card.setSetCode(n.path("set").asText(null));
        card.setCollectorNumber(n.path("collector_number").asText(null));
        
        if (second != null) {
            card.setFaceTwo(toFace(second, null));
        }
        card.setFetchedAt(startedAt);

        JsonNode uris1 = first.has("image_uris") ? first.get("image_uris") : n.path("image_uris");
        JsonNode uris2 = second == null ? null : second.path("image_uris");
        String thumb1 = uris1.path("thumb").asText(null);
        String grid1 = uris1.path("grid").asText(null);
        if (thumb1 != null && grid1 != null) {
            card.setImages(new CardImages(
                    thumb1, grid1,
                    uris2 == null ? null : uris2.path("thumb").asText(null),
                    uris2 == null ? null : uris2.path("grid").asText(null)));
        }
        return card;
    }

    private CardFace toFace(JsonNode f, String fallbackName) {
        return new CardFace(
                f.path("name").asText(fallbackName),
                f.path("mana_cost").asText(null),
                f.path("type_line").asText(null),
                f.path("oracle_text").asText(null));
    }
}