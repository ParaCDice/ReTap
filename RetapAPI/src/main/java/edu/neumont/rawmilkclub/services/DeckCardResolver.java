package edu.neumont.rawmilkclub.services;

import java.util.Optional;

import org.springframework.stereotype.Service;

import edu.neumont.rawmilkclub.data.CardRepository;
import edu.neumont.rawmilkclub.model.Card;

@Service
public class DeckCardResolver {
    private final CardRepository cards;

    public DeckCardResolver(CardRepository cards){ this.cards = cards;}

    public Optional<Card> resolve(DecklistParser.ParsedEntry entry){
        String name = entry.name();
        String setCode = entry.setCode();
        String collectorNumber = entry.collectorNumber();

        if(setCode == null){
            return cards.findFirstByNameIgnoreCaseOrderByIdAsc(name);

        }

        if (collectorNumber == null) {
            return cards.findFirstByNameIgnoreCaseAndSetCodeIgnoreCaseOrderByIdAsc(name, setCode);

        }

        return cards.findFirstByNameIgnoreCaseAndSetCodeIgnoreCaseAndCollectorNumberIgnoreCaseOrderByIdAsc(name, setCode, collectorNumber);
    }
}