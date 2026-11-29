package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CardRepository extends JpaRepository<Card, UUID> {

    List<Card> findByFetchedAtBefore(Instant cutoff);

    Page<Card> findByFetchedAtBeforeOrderByFetchedAtAsc(Instant cutoff, Pageable pageable);

    boolean existsByIdAndFetchedAtBefore(UUID id, Instant cutoff);

    long countByFetchedAtBefore(Instant cutoff);

    //stale stuff

    default List<Card> findStale() {
        return findByFetchedAtBefore(Instant.now().minus(Card.MAX_AGE));
    }

    default Page<Card> findStale(Pageable pageable) {
        return findByFetchedAtBeforeOrderByFetchedAtAsc(Instant.now().minus(Card.MAX_AGE), pageable);
    }

    default boolean isStaleByID(UUID id) {
        return existsByIdAndFetchedAtBefore(id, Instant.now().minus(Card.MAX_AGE));
    }

    default long countStale() {
        return countByFetchedAtBefore(Instant.now().minus(Card.MAX_AGE));
    }

    /** Name search, e.g. for a search box. */
    List<Card> findByNameContainingIgnoreCase(String name);

    Page<Card> findByNameContainingIgnoreCase(String name, Pageable pageable);

    default Page<Card> findByNameContainingIgnoreCasePageable(String name, Pageable pageable) {
        return findByNameContainingIgnoreCase(name, pageable);
    }
}