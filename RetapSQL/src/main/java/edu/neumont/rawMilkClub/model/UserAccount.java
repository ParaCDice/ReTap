package edu.neumont.rawMilkClub.model;

import java.time.Instant;
import java.util.Locale;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
public class UserAccount {

    @Id
    private String id;

    private String role = "USER";
    private String username;

    @Indexed(unique = true)
    private String usernameLower;

    private String email;

    @Indexed(unique = true)
    private String emailLower;

    private String passwordHash;
    private boolean emailVerified;

    private Instant createdAt;
    private Instant updatedAt;

    public UserAccount() {
    }

    public UserAccount(String username, String email) {
        this.username = username.trim();
        this.usernameLower = username.toLowerCase(Locale.ROOT).trim();

        this.email = email.trim();
        this.emailLower = email.toLowerCase(Locale.ROOT).trim();

        this.emailVerified = false;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getUsernameLower() {
        return usernameLower;
    }

    public String getEmail() {
        return email;
    }

    public String getEmailLower() {
        return emailLower;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        this.updatedAt = Instant.now();
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
    public String getRole() {
    return role == null ? "USER" : role;
}
}
