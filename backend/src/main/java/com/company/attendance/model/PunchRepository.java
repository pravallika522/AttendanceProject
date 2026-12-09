package com.company.attendance.model;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PunchRepository extends JpaRepository<Punch, Long> {
    Optional<Punch> findFirstByEmployeeIdOrderByAtDesc(Long employeeId);
    List<Punch> findTop60ByEmployeeIdOrderByAtDesc(Long employeeId);
    List<Punch> findByAtBetweenOrderByAtDesc(Instant from, Instant to);
    List<Punch> findByAtBeforeAndPhotoFileNotNull(Instant cutoff);
}
