package com.company.attendance.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Employee {
    public enum Role { EMPLOYEE, ADMIN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false, unique = true) public String email;
    @Column(nullable = false) public String name;
    @Column(nullable = false) public String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false) public Role role = Role.EMPLOYEE;
    public boolean active = true;

    public String totpSecret;          // encrypted
    public boolean totpEnabled;
    public long lastTotpStep;
    public int failedLogins;
    public Instant lockedUntil;
    public int tokenVersion;           // bump to sign the person out everywhere

    @ManyToMany(fetch = FetchType.EAGER)
    public Set<Site> sites = new HashSet<>();
}
