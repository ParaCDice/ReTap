package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Runs once, right after the app starts (CommandLineRunner).
 * An empty database gets the 4 starting cards; a database that has cards is left alone.
 */
@Component
public class CardSeeder implements CommandLineRunner {

    private final CardRepository cards;

    public CardSeeder(CardRepository cards) {
        this.cards = cards;
    }

    @Override
    public void run(String... args) {
//        if (cards.count() == 0) {
//            for (String name : List.of("Happy", "Calm", "Tired", "Stressed")) {
//                cards.save(new Card(name));
//            }
//        }
    }
}
