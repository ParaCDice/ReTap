package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CardRepository extends JpaRepository<Card, UUID> {

    @Query("select c.id from Card c")
    List<UUID> findAllIds();

    @Transactional
    long deleteByFetchedAtBefore(Instant cutoff);

    @Query(value = "SELECT * FROM cards ORDER BY RAND() LIMIT 1", nativeQuery = true)
    Optional<Card> getRandomCard();

    /** Name search, e.g. for a search box. */
    List<Card> findByNameContainingIgnoreCase(String name);

    Page<Card> findByNameContainingIgnoreCase(String name, Pageable pageable);

    default Page<Card> findByNameContainingIgnoreCasePageable(String name, Pageable pageable) {
        return findByNameContainingIgnoreCase(name, pageable);
    }
}