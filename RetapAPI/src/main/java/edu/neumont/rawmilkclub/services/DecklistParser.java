
package edu.neumont.rawmilkclub.services;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DecklistParser {

    private static final int MAX_CARDS = 500;

    // example:
    // 1 Sol Ring
    private static final Pattern CARD_LINE = Pattern.compile(
            "^(\\d{1,3})\\s*x?\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );

    // Example:
    // Ognis, the Dragon's Lash (SNC) 210
    private static final Pattern PRINTING = Pattern.compile(
            "^(.+?)\\s+\\(([A-Za-z0-9]{2,8})\\)(?:\\s+([A-Za-z0-9]+))?$"
    );

    public enum Section {
        MAIN,
        COMMANDER,
        SIDEBOARD
    }

    public record ParsedEntry(
            int quantity,
            String name,
            Section section,
            String setCode,
            String collectorNumber,
            int lineNumber
    ) {}

    public record ParseError(
            int lineNumber,
            String message
    ) {}

    public record ParseResult(
            List<ParsedEntry> entries,
            List<ParseError> errors
    ) {
        public boolean valid() {
            return errors.isEmpty();
        }
    }

    public ParseResult parse(String decklist) {

        List<ParsedEntry> entries = new ArrayList<>();
        List<ParseError> errors = new ArrayList<>();

        if (decklist == null || decklist.isBlank()) {
            errors.add(new ParseError(0, "Decklist is empty."));
            return new ParseResult(entries, errors);
        }

        Section currentSection = Section.MAIN;
        int totalCards = 0;

        String[] lines = decklist.split("\\R");

        for (int i = 0; i < lines.length; i++) {

            String line = lines[i].trim();
            int lineNumber = i + 1;

            if (line.isEmpty()) {
                continue;
            }

            String heading = line.toUpperCase(Locale.ROOT);

            if (heading.endsWith(":")) {
                heading = heading.substring(0, heading.length() - 1);
            }

            switch (heading) {
                case "COMMANDER" -> {
                    currentSection = Section.COMMANDER;
                    continue;
                }
                case "DECK", "DECKLIST", "MAIN", "MAINBOARD" -> {
                    currentSection = Section.MAIN;
                    continue;
                }
                case "SIDEBOARD" -> {
                    currentSection = Section.SIDEBOARD;
                    continue;
                }
            }

            Matcher cardMatch = CARD_LINE.matcher(line);

            if (!cardMatch.matches()) {
                errors.add(new ParseError(
                        lineNumber,
                        "Invalid card entry: " + line
                ));
                continue;
            }

            int quantity = Integer.parseInt(cardMatch.group(1));
            String cardName = cardMatch.group(2).trim();

            if (quantity < 1 || quantity > 250) {
                errors.add(new ParseError(
                        lineNumber,
                        "Card quantity must be between 1 and 250."
                ));
                continue;
            }

            if (totalCards + quantity > MAX_CARDS) {
                errors.add(new ParseError(
                        lineNumber,
                        "Deck exceeds the 500-card import limit."
                ));
                continue;
            }

            String setCode = null;
            String collectorNumber = null;

            Matcher printingMatch = PRINTING.matcher(cardName);

            if (printingMatch.matches()) {
                cardName = printingMatch.group(1).trim();
                setCode = printingMatch.group(2).toUpperCase(Locale.ROOT);
                collectorNumber = printingMatch.group(3);
            }

            entries.add(new ParsedEntry(
                    quantity,
                    cardName,
                    currentSection,
                    setCode,
                    collectorNumber,
                    lineNumber
            ));

            totalCards += quantity;
        }

        if (entries.isEmpty() && errors.isEmpty()) {
            errors.add(new ParseError(0, "No cards found."));
        }

        return new ParseResult(
                List.copyOf(entries),
                List.copyOf(errors)
        );
    }
}
