package com.company.attendance.model;

import jakarta.persistence.*;

@Entity
public class Site {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false) public String name;
    public double latitude;
    public double longitude;
    public int radiusMeters;
    @Column(nullable = false) public String timeZone;
}
