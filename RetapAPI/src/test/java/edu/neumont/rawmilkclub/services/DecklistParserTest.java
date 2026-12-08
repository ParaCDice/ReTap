
package edu.neumont.rawmilkclub.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DecklistParserTest {

    private final DecklistParser parser = new DecklistParser();

    @Test
    void parsesCommanderDecklist() {

        String decklist = """
                Commander
                1 Ognis, the Dragon's Lash (SNC) 210

                Deck
                1 Sol Ring (CMM) 396
                4 Forest
                1x Lightning Greaves

                Sideboard
                1 Negate
                """;

        var result = parser.parse(decklist);

        assertTrue(result.valid(), result.errors().toString());
        assertEquals(5, result.entries().size());

        var commander = result.entries().get(0);

        assertEquals("Ognis, the Dragon's Lash", commander.name());
        assertEquals(DecklistParser.Section.COMMANDER, commander.section());
        assertEquals("SNC", commander.setCode());
        assertEquals("210", commander.collectorNumber());

        var forest = result.entries().get(2);

        assertEquals(4, forest.quantity());
        assertEquals("Forest", forest.name());

        var sideboard = result.entries().get(4);

        assertEquals(DecklistParser.Section.SIDEBOARD, sideboard.section());
    }

    @Test
    void reportsInvalidEntries() {

        String decklist = """
                0 Sol Ring
                I am an evil card that doesn't exist
                1 Arcane Signet
                """;

        var result = parser.parse(decklist);

        assertFalse(result.valid());
        assertEquals(2, result.errors().size());
        assertEquals(1, result.entries().size());
        assertEquals("Arcane Signet", result.entries().get(0).name());
    }
}
