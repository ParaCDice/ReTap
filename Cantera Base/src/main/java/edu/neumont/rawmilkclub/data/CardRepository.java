package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CardRepository extends JpaRepository<Card, UUID> {
}
