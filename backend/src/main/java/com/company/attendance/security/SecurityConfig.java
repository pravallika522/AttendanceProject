package com.company.attendance.security;

import com.company.attendance.AppProperties;
import com.company.attendance.core.SecretCipher;
import com.company.attendance.model.EmployeeRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain chain(HttpSecurity http, EmployeeRepository employees) throws Exception {
        // Tokens travel in the Authorization header, not cookies, so CSRF protection is not needed.
        return http.cors(c -> c.configurationSource(corsConfigurationSource()))
        .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter(employees))))
                .build();
    }

    /** Re-checks the database on every request so disabling someone takes effect at once. */
    private Converter<Jwt, AbstractAuthenticationToken> converter(EmployeeRepository employees) {
        return jwt -> {
            if (!"access".equals(jwt.getClaimAsString("purpose"))) {
                throw new BadCredentialsException("Not an access token");
            }
            var e = employees.findById(Long.valueOf(jwt.getSubject()))
                    .orElseThrow(() -> new BadCredentialsException("Unknown user"));
            Number version = jwt.getClaim("ver");
            if (!e.active || version.intValue() != e.tokenVersion) {
                throw new BadCredentialsException("Session expired");
            }
            return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + e.role.name())));
        };
    }

    private static SecretKey key(AppProperties props) {
        byte[] bytes = props.jwtSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("APP_JWT_SECRET must be at least 32 characters");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean JwtEncoder jwtEncoder(AppProperties p) { return new NimbusJwtEncoder(new ImmutableSecret<>(key(p))); }

    @Bean JwtDecoder jwtDecoder(AppProperties p) {
        return NimbusJwtDecoder.withSecretKey(key(p)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean SecretCipher secretCipher(AppProperties p) { return new SecretCipher(p.encryptionKey()); }

    @Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();

    config.setAllowedOrigins(List.of(
            "https://attendance-frontend-jul5.onrender.com"
    ));

    config.setAllowedMethods(List.of(
            "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
    ));

    config.setAllowedHeaders(List.of(
            "Authorization", "Content-Type"
    ));

    UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

    source.registerCorsConfiguration("/**", config);

    return source;
}
}
