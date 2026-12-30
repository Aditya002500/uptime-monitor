package com.site.uptime;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
class SecurityConfig {
    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        // Authentication uses only explicit bearer headers, never cookies.
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/index.html", "/api/auth/login", "/api/auth/register",
                                "/actuator/health", "/error").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .requestMatchers("/actuator/prometheus").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(r -> r.jwt(j -> {})).build();
    }

    @Bean
    BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(); }

    @Bean
    SecretKey signingKey(@Value("${JWT_SECRET:}") String secret) throws Exception {
        if (secret.isBlank()) return KeyGenerator.getInstance("HmacSHA256").generateKey();
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET needs at least 32 decoded bytes");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder encoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }

    @Bean
    JwtDecoder decoder(SecretKey key) { return NimbusJwtDecoder.withSecretKey(key).build(); }
}
