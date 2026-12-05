
package edu.neumont.rawmilkclub;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import edu.neumont.rawmilkclub.data.UserAccountRepository;
import edu.neumont.rawmilkclub.model.UserAccount;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserAccountRepositoryTests {

    @Autowired
    private UserAccountRepository userRepository;

    @Test
    void canSaveAndRetrieveUser() {

        String suffix = UUID.randomUUID().toString();
        String email = suffix + "@example.com";

        UserAccount user = new UserAccount(
                "TestUser_" + suffix,
                email
        );

        UserAccount saved = userRepository.save(user);

        try {
            assertNotNull(saved.getId());

            UserAccount found = userRepository
                    .findByEmailLower(email)
                    .orElseThrow();

            assertEquals(saved.getId(), found.getId());
            assertEquals(user.getUsername(), found.getUsername());
            assertEquals(email, found.getEmail());
            assertFalse(found.isEmailVerified());
        } finally {
            userRepository.deleteById(saved.getId());
        }
    }
}
