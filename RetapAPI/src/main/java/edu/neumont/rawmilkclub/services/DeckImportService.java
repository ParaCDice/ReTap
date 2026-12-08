
package edu.neumont.rawmilkclub.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import edu.neumont.rawmilkclub.data.SavedDeckRepository;
import edu.neumont.rawmilkclub.model.Card;
import edu.neumont.rawmilkclub.model.SavedDeck;
import edu.neumont.rawmilkclub.model.SavedDeck.DeckEntry;

@Service
public class DeckImportService {

    private final DecklistParser parser;
    private final DeckCardResolver resolver;
    private final SavedDeckRepository decks;

    public DeckImportService(
            DecklistParser parser,
            DeckCardResolver resolver,
            SavedDeckRepository decks) {

        this.parser = parser;
        this.resolver = resolver;
        this.decks = decks;
    }

    public record ImportError(
            int lineNumber,
            String message
    ) {}

    public record ImportResult(
            SavedDeck deck,
            List<ImportError> errors
    ) {
        public boolean successful() {
            return deck != null && errors.isEmpty();
        }
    }

    public ImportResult importDeck(
            String ownerId,
            String deckName,
            String decklist) {

        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException(
                    "A user is required to import a deck."
            );
        }

        List<ImportError> errors = new ArrayList<>();

        if (deckName == null || deckName.isBlank()
                || deckName.trim().length() > 100) {

            errors.add(new ImportError(
                    0,
                    "Deck name must be between 1 and 100 characters."
            ));

            return new ImportResult(null, List.copyOf(errors));
        }

        if (decklist != null && decklist.length() > 50000) {
            errors.add(new ImportError(
                    0,
                    "Decklist text is too large."
            ));

            return new ImportResult(null, List.copyOf(errors));
        }

        DecklistParser.ParseResult parsed = parser.parse(decklist);

        for (var error : parsed.errors()) {
            errors.add(new ImportError(
                    error.lineNumber(),
                    error.message()
            ));
        }

        List<DeckEntry> resolvedCards = new ArrayList<>();

        for (var entry : parsed.entries()) {

            Optional<Card> match = resolver.resolve(entry);

            if (match.isEmpty()) {

                String requested = entry.name();

                if (entry.setCode() != null) {
                    requested += " (" + entry.setCode() + ")";
                }

                if (entry.collectorNumber() != null) {
                    requested += " " + entry.collectorNumber();
                }

                errors.add(new ImportError(
                        entry.lineNumber(),
                        "Card not found: " + requested
                ));

                continue;
            }

            Card card = match.get();

            for (int i = 0; i < entry.quantity(); i++) {

                resolvedCards.add(new DeckEntry(
                        card.getId().toString(),
                        card.getName(),
                        entry.section().name()
                ));
            }
        }

        if (!errors.isEmpty()) {
            return new ImportResult(null, List.copyOf(errors));
        }

        SavedDeck deck = new SavedDeck(
                ownerId,
                deckName.trim()
        );

        deck.setCards(resolvedCards);

        SavedDeck saved = decks.save(deck);

        return new ImportResult(saved, List.of());
    }
}
