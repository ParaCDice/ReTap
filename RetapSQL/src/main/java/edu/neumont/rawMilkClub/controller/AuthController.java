
package edu.neumont.rawMilkClub.controller;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import edu.neumont.rawMilkClub.data.UserAccountRepository;
import edu.neumont.rawMilkClub.model.UserAccount;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    public AuthController(
            UserAccountRepository users,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder) {

        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
    }

    // ==========================================
    // REGISTER
    // ==========================================

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request) {

        String username = request.username().trim();
        String email = request.email().trim();

        String usernameLower =
                username.toLowerCase(Locale.ROOT);

        String emailLower =
                email.toLowerCase(Locale.ROOT);

        // BCrypt handles a maximum of 72 password bytes.
        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Password must not exceed 72 bytes."
            );
        }

        // Prevent duplicate usernames.
        if (users.existsByUsernameLower(usernameLower)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username is already taken."
            );
        }

        // Prevent duplicate emails.
        if (users.existsByEmailLower(emailLower)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email is already registered."
            );
        }

        // Create a new account.
        UserAccount account =
                new UserAccount(username, email);

        // Hash the password before saving.
        account.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        // The account starts unverified.
        account.setEmailVerified(false);

        try {
            UserAccount saved = users.save(account);

            // Never return password hashes.
            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of(
                        "id", saved.getId(),
                        "username", saved.getUsername(),
                        "email", saved.getEmail(),
                        "emailVerified", saved.isEmailVerified()
                    ));

        } catch (DuplicateKeyException ex) {

            // Handles simultaneous registration attempts.
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Username or email already exists."
            );
        }
    }

    // ==========================================
    // LOGIN
    // ==========================================

    @PostMapping("/login")
    public Map<String, Object> login(
            @Valid @RequestBody LoginRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        UserAccount account = users
                .findByEmailLower(email)
                .orElse(null);

        // Do not reveal whether an email exists.
        if (account == null ||
                account.getPasswordHash() == null ||
                !passwordEncoder.matches(
                    request.password(),
                    account.getPasswordHash()
                )) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password."
            );
        }

        // Generate a JWT valid for 30 minutes.
        Instant now = Instant.now();
        Instant expiration =
                now.plus(30, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("retap")
                .subject(account.getId())
                .issuedAt(now)
                .expiresAt(expiration)
                .claim("username", account.getUsername())
                .claim("role", account.getRole())
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return Map.of(
            "accessToken", token,
            "tokenType", "Bearer",
            "expiresInSeconds", 1800,
            "username", account.getUsername(),
            "role", account.getRole()
        );
    }

    // ==========================================
    // CURRENT USER
    // ==========================================

    @GetMapping("/me")
    public Map<String, String> currentUser(
            @AuthenticationPrincipal Jwt jwt) {

        return Map.of(
            "id", jwt.getSubject(),
            "username", jwt.getClaimAsString("username"),
            "role", jwt.getClaimAsString("role")
        );
    }
}
