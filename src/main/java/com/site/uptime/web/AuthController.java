package com.site.uptime.web;

import com.site.uptime.domain.Account;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final EntityManager db;
    private final TransactionTemplate transactions;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;

    AuthController(EntityManager db, TransactionTemplate transactions, BCryptPasswordEncoder passwords, JwtEncoder encoder) {
        this.db = db;
        this.transactions = transactions;
        this.passwords = passwords;
        this.encoder = encoder;
    }

    record Credentials(@NotBlank @Email @Size(max = 254) String email,
                       @NotBlank @Size(min = 10, max = 72) String password) {
        Credentials {
            if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
        }
    }
    record Token(String token) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Token register(@Valid @RequestBody Credentials input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Account account = new Account(input.email(), passwords.encode(input.password()));
        try {
            transactions.executeWithoutResult(s -> db.persist(account));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        return token(input.email());
    }

    @PostMapping("/login")
    Token login(@Valid @RequestBody Credentials input) {
        Account account = db.find(Account.class, input.email());
        if (account == null || input.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwords.matches(input.password(), account.passwordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return token(input.email());
    }

    private Token token(String email) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(email).issuedAt(now).expiresAt(now.plusSeconds(3600)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }
}
