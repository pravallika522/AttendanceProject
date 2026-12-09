package com.company.attendance;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(String jwtSecret, String encryptionKey, String issuer, String photoDir,
                            int photoRetentionDays, double maxAccuracyMeters,
                            String adminEmail, String adminPassword) {}
