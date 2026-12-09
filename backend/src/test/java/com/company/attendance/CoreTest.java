package com.company.attendance;

import com.company.attendance.core.*;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    private static final byte[] RFC_KEY = "12345678901234567890".getBytes();

    @Test
    void totpMatchesRfc6238() {
        assertEquals("287082", Totp.code(RFC_KEY, 59 / 30));
        assertEquals("081804", Totp.code(RFC_KEY, 1111111109L / 30));
        assertEquals("005924", Totp.code(RFC_KEY, 1234567890L / 30));
    }

    @Test
    void totpCodeCannotBeReused() {
        String secret = Totp.base32Encode(RFC_KEY);
        var step = Totp.verify(secret, "287082", 59, 0);
        assertTrue(step.isPresent());
        assertTrue(Totp.verify(secret, "287082", 59, step.getAsLong()).isEmpty());
    }

    @Test
    void distance() {
        assertEquals(0, Geo.distanceMeters(32.7767, -96.797, 32.7767, -96.797), 0.001);
        assertEquals(111_195, Geo.distanceMeters(0, 0, 1, 0), 5);
    }

    @Test
    void secretsRoundTrip() {
        var cipher = new SecretCipher("k");
        assertEquals("ABC", cipher.decrypt(cipher.encrypt("ABC")));
        assertNotEquals(cipher.encrypt("ABC"), cipher.encrypt("ABC"));
    }

    @Test
    void forgottenClockOutExpires() {
        Instant now = Instant.now();
        assertTrue(PunchRules.isClockedIn(true, now.minus(Duration.ofHours(8)), now));
        assertFalse(PunchRules.isClockedIn(true, now.minus(Duration.ofHours(17)), now));
        assertFalse(PunchRules.isClockedIn(false, now, now));
    }

    @Test
    void csvBlocksFormulas() {
        assertEquals("\"'=1+1\"", Csv.cell("=1+1"));
    }
}
