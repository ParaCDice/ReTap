package edu.neumont.rawmilkclub.data;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import edu.neumont.rawmilkclub.model.UserAccount;

public interface UserAccountRepository extends MongoRepository<UserAccount, String> {
    Optional<UserAccount> findByEmailLower(String emailLower);

    Optional<UserAccount> findByUsernameLower(String usernameLower);

    boolean existsByEmailLower(String emailLower);

    boolean existsByUsernameLower(String usernameLower);
}