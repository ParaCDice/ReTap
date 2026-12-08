package edu.neumont.rawmilkclub.data;

import edu.neumont.rawmilkclub.model.Card;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CardRepository extends JpaRepository<Card, UUID> {

    @Query("select c.id from Card c")
    List<UUID> findAllIds();

    @Transactional
    long deleteByFetchedAtBefore(Instant cutoff);

    @Query(value = """
        SELECT * FROM cards
        WHERE layout NOT IN ('token', 'double_faced_token', 'emblem', 'art_series', 'planar', 'scheme', 'vanguard')
                      AND image_status = 'highres_scan'
        ORDER BY RAND()
        LIMIT :limit
        """, nativeQuery = true)
    List<Card> getRandomRegularCards(@Param("limit") int limit);

    @Query(value = "SELECT * FROM cards ORDER BY RAND() LIMIT :limit", nativeQuery = true)
    List<Card> getRandomCards(@Param("limit") int limit);

    /** Name search, e.g. for a search box. */
    List<Card> findByNameContainingIgnoreCase(String name);

    Page<Card> findByNameContainingIgnoreCase(String name, Pageable pageable);

    default Page<Card> findByNameContainingIgnoreCasePageable(String name, Pageable pageable) {
        return findByNameContainingIgnoreCase(name, pageable);
    }

    Optional<Card> findFirstByNameIgnoreCaseOrderByIdAsc( String name );

    Optional<Card> findFirstByNameIgnoreCaseAndSetCodeIgnoreCaseOrderByIdAsc( String name, String setCode );

    Optional<Card> findFirstByNameIgnoreCaseAndSetCodeIgnoreCaseAndCollectorNumberIgnoreCaseOrderByIdAsc( String name, String setCode, String collectorNumber );

    long countBySetCodeIsNotNull();

}