package com.company.attendance.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "employee_id,punched_at"))
public class Punch {
    public enum Type { IN, OUT }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(optional = false) public Employee employee;
    @ManyToOne(optional = false) public Site site;
    @Enumerated(EnumType.STRING) @Column(nullable = false) public Type type;
    @Column(name = "punched_at", nullable = false) public Instant at;   // always the server clock
    public double latitude;
    public double longitude;
    public double accuracyMeters;
    public double distanceMeters;
    public String photoFile;                                    // null once purged
}
