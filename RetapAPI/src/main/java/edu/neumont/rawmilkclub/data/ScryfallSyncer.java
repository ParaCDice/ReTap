package edu.neumont.rawmilkclub.data;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class ScryfallSyncer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ScryfallSyncer.class);

    private final ScryfallDownloader downloader;
    private final ScryfallImporter importer;
    private final CardRepository cards;
    private final boolean prune;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public ScryfallSyncer(ScryfallDownloader downloader, ScryfallImporter importer,
                           CardRepository cards,
                           @Value("${app.scryfall.prune:false}") boolean prune) {
        this.downloader = downloader;
        this.importer = importer;
        this.cards = cards;
        this.prune = prune;
    }

    /** First run: fill an empty database right away instead of waiting until 4 AM. */
    @Override
    public void run(ApplicationArguments args) {

        long totalCards = cards.count();

        if (totalCards == 0) {
            log.info("Card database is empty. Starting initial Scryfall import.");
            sync();
            return;
        }

        if (cards.countBySetCodeIsNotNull() == 0) {
            log.info("Existing cards are missing printing metadata. Starting backfill.");
            sync();
        }
    }

    @Scheduled(cron = "${app.scryfall.sync.cron:0 0 4 * * *}",
            zone = "${app.scryfall.sync.zone:America/Denver}")
    public void sync() {
        if (!running.compareAndSet(false, true)) {
            log.warn("Scryfall sync already running, skipping");
            return;
        }
        try {
            Path file = downloader.downloadLatest();
            ScryfallImporter.Result r = importer.importFrom(file);

            long seen = r.inserted() + r.updated();
            long total = cards.count();
            if (prune && seen > 10_000 && seen >= total * 0.95) {
                long removed = cards.deleteByFetchedAtBefore(r.startedAt());
                log.info("Pruned {} cards no longer in Scryfall's dump", removed);
            } else if (prune) {
                log.warn("Skipped pruning: import saw {} of {} cards", seen, total);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Scryfall sync interrupted");
        } catch (Exception e) {
            log.error("Scryfall sync failed", e);
        } finally {
            running.set(false);
        }
    }
}