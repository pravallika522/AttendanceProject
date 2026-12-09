package com.company.attendance.web;

import com.company.attendance.model.Employee;
import com.company.attendance.model.Punch;
import com.company.attendance.model.Site;

import java.time.Instant;
import java.util.List;

/** What the API returns. Entities are never serialised directly (they hold secrets). */
final class Views {
    private Views() {}

    record SiteView(Long id, String name, double latitude, double longitude, int radiusMeters, String timeZone) {
        static SiteView of(Site s) {
            return new SiteView(s.id, s.name, s.latitude, s.longitude, s.radiusMeters, s.timeZone);
        }
    }

    record PunchView(Long id, Long employeeId, String employee, String type, Instant at, String site,
                     long distanceMeters, long accuracyMeters, boolean hasPhoto) {
        static PunchView of(Punch p) {
            return new PunchView(p.id, p.employee.id, p.employee.name, p.type.name(), p.at, p.site.name,
                    Math.round(p.distanceMeters), Math.round(p.accuracyMeters), p.photoFile != null);
        }
    }

    record EmployeeView(Long id, String name, String email, String role, boolean active,
                        boolean authenticatorSetUp, List<Long> siteIds) {
        static EmployeeView of(Employee e) {
            return new EmployeeView(e.id, e.name, e.email, e.role.name(), e.active, e.totpEnabled,
                    e.sites.stream().map(s -> s.id).toList());
        }
    }
}
