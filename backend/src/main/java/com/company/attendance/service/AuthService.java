package com.company.attendance.service;

import com.company.attendance.AppProperties;
import com.company.attendance.core.SecretCipher;
import com.company.attendance.core.Totp;
import com.company.attendance.model.Employee;
import com.company.attendance.model.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {
    private static final int MAX_FAILURES = 5;

    /** Either token (signed in) or enrollmentToken + secret (first sign-in) is set. */
    public record LoginResult(String token, String enrollmentToken, String secret, String otpauthUri,
                              String name, String role) {}

    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;
    private final SecretCipher cipher;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AppProperties props;

    public AuthService(EmployeeRepository employees, PasswordEncoder passwords, SecretCipher cipher,
                       JwtEncoder encoder, JwtDecoder decoder, AppProperties props) {
        this.employees = employees;
        this.passwords = passwords;
        this.cipher = cipher;
        this.encoder = encoder;
        this.decoder = decoder;
        this.props = props;
    }

    // noRollbackFor: the failed-attempt counter must be saved even though we throw.
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult login(String email, String password, String code) {
        Employee e = employees.lockByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(x -> x.active)
                .orElseThrow(AuthService::badLogin);
        checkLock(e);
        if (!passwords.matches(password, e.passwordHash)) throw fail(e);

        if (!e.totpEnabled) {
            String secret = Totp.newSecret();
            e.totpSecret = cipher.encrypt(secret);
            String issuer = UriUtils.encode(props.issuer(), StandardCharsets.UTF_8);
            String uri = "otpauth://totp/" + issuer + ":" + UriUtils.encode(e.email, StandardCharsets.UTF_8)
                    + "?secret=" + secret + "&issuer=" + issuer;
            return new LoginResult(null, token(e, "enroll", Duration.ofMinutes(10)), secret, uri, e.name, null);
        }
        if (code == null || code.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Enter the 6-digit code from your authenticator");
        }
        useCode(e, code);
        return signedIn(e);
    }

    /** First sign-in: prove the authenticator works and replace the temporary password. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult enroll(String enrollmentToken, String code, String newPassword) {
        Jwt jwt;
        try {
            jwt = decoder.decode(enrollmentToken);
        } catch (JwtException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Setup expired. Sign in again");
        }
        Employee e = employees.lockById(Long.valueOf(jwt.getSubject())).orElseThrow(AuthService::badLogin);
        Number version = jwt.getClaim("ver");
        if (!"enroll".equals(jwt.getClaimAsString("purpose")) || !e.active || e.totpEnabled
                || version.intValue() != e.tokenVersion) {
            throw badLogin();
        }
        checkLock(e);
        checkPassword(newPassword);
        useCode(e, code);
        e.passwordHash = passwords.encode(newPassword);
        e.totpEnabled = true;
        return signedIn(e);
    }

    public static void checkPassword(String password) {
        if (password == null || password.length() < 10
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be 10 to 72 characters");
        }
    }

    private void useCode(Employee e, String code) {
        var step = Totp.verify(cipher.decrypt(e.totpSecret), code.trim(),
                Instant.now().getEpochSecond(), e.lastTotpStep);
        if (step.isEmpty()) throw fail(e);
        e.lastTotpStep = step.getAsLong();
        e.failedLogins = 0;
        e.lockedUntil = null;
    }

    private void checkLock(Employee e) {
        if (e.lockedUntil != null && e.lockedUntil.isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again in 15 minutes");
        }
    }

    private ApiException fail(Employee e) {
        if (++e.failedLogins >= MAX_FAILURES) {
            e.failedLogins = 0;
            e.lockedUntil = Instant.now().plus(Duration.ofMinutes(15));
        }
        return badLogin();
    }

    private static ApiException badLogin() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Sign-in failed. Check your details and try again");
    }

    private LoginResult signedIn(Employee e) {
        return new LoginResult(token(e, "access", Duration.ofHours(12)), null, null, null, e.name, e.role.name());
    }

    private String token(Employee e, String purpose, Duration life) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(e.id))
                .issuedAt(now)
                .expiresAt(now.plus(life))
                .claim("purpose", purpose)
                .claim("ver", e.tokenVersion)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
