package edu.neumont.rawmilkclub.services;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DecklistParserReleaseTests {
    private final DecklistParser parser = new DecklistParser();

    @Test
    void rejectsNullDecklist() {
        var result = parser.parse(null);
        assertFalse(result.valid());
        assertTrue(result.entries().isEmpty());
        assertEquals("Decklist is empty.", result.errors().get(0).message());
    }

    @Test
    void rejectsBlankDecklist() {
        var result = parser.parse("  \n \t ");
        assertFalse(result.valid());
        assertEquals(1, result.errors().size());
        assertTrue(result.entries().isEmpty());
    }

    @Test
    void rejectsDecklistWithOnlyHeadings() {
        var result = parser.parse("Commander\nMainboard\nSideboard");
        assertFalse(result.valid());
        assertEquals("No cards found.", result.errors().get(0).message());
    }

    @Test
    void treatsUnsectionedCardsAsMainDeck() {
        var result = parser.parse("1 Sol Ring");
        assertTrue(result.valid());
        assertEquals(DecklistParser.Section.MAIN, result.entries().get(0).section());
    }

    @Test
    void acceptsQuantityWithXNotation() {
        var result = parser.parse("4x Forest");
        assertTrue(result.valid(), result.errors().toString());
        assertEquals(4, result.entries().get(0).quantity());
        assertEquals("Forest", result.entries().get(0).name());
    }

    @Test
    void recognizesCaseInsensitiveSectionHeadersAndColons() {
        var result = parser.parse("commander:\n1 Ognis, the Dragon's Lash\nMAINBOARD:\n1 Sol Ring\nsideboard:\n1 Negate");
        assertTrue(result.valid(), result.errors().toString());
        assertEquals(DecklistParser.Section.COMMANDER, result.entries().get(0).section());
        assertEquals(DecklistParser.Section.MAIN, result.entries().get(1).section());
        assertEquals(DecklistParser.Section.SIDEBOARD, result.entries().get(2).section());
    }

    @Test
    void normalizesLowercasePrintingSetCode() {
        var result = parser.parse("1 Sol Ring (cmm) 396");
        assertTrue(result.valid(), result.errors().toString());
        var entry = result.entries().get(0);
        assertEquals("Sol Ring", entry.name());
        assertEquals("CMM", entry.setCode());
        assertEquals("396", entry.collectorNumber());
    }

    @Test
    void acceptsPrintingWithoutCollectorNumber() {
        var result = parser.parse("1 Sol Ring (CMM)");
        assertTrue(result.valid(), result.errors().toString());
        var entry = result.entries().get(0);
        assertEquals("CMM", entry.setCode());
        assertNull(entry.collectorNumber());
    }

    @Test
    void rejectsZeroQuantity() {
        var result = parser.parse("0 Sol Ring");
        assertFalse(result.valid());
        assertEquals(1, result.errors().size());
        assertTrue(result.entries().isEmpty());
    }

    @Test
    void rejectsQuantityGreaterThan250() {
        var result = parser.parse("251 Forest");
        assertFalse(result.valid());
        assertEquals(1, result.errors().size());
        assertTrue(result.entries().isEmpty());
    }

    @Test
    void rejectsDeckOver500CardsWithoutDiscardingEarlierValidLines() {
        var result = parser.parse("250 Forest\n250 Mountain\n1 Swamp");
        assertFalse(result.valid());
        assertEquals(2, result.entries().size());
        assertEquals(1, result.errors().size());
        assertEquals(3, result.errors().get(0).lineNumber());
    }

    @Test
    void retainsSourceLineNumbersAcrossBlankLines() {
        var result = parser.parse("Commander\n\nnot a card entry\n1 Ognis, the Dragon's Lash");
        assertFalse(result.valid());
        assertEquals(3, result.errors().get(0).lineNumber());
        assertEquals(4, result.entries().get(0).lineNumber());
    }
}
