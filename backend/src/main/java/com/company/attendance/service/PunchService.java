package com.company.attendance.service;

import com.company.attendance.AppProperties;
import com.company.attendance.core.Geo;
import com.company.attendance.core.PunchRules;
import com.company.attendance.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Comparator;

@Service
public class PunchService {
    private final EmployeeRepository employees;
    private final PunchRepository punches;
    private final PhotoStore photos;
    private final AppProperties props;

    public PunchService(EmployeeRepository employees, PunchRepository punches, PhotoStore photos,
                        AppProperties props) {
        this.employees = employees;
        this.punches = punches;
        this.photos = photos;
        this.props = props;
    }

    @Transactional
    public Punch punch(Long employeeId, Punch.Type type, double lat, double lon, double accuracy,
                       boolean mocked, MultipartFile photo) {
        if (mocked) throw refuse("Mock location detected. Turn it off and try again");
        if (!Geo.validCoordinates(lat, lon)) throw refuse("Invalid location");
        if (!Double.isFinite(accuracy) || accuracy < 0 || accuracy > props.maxAccuracyMeters()) {
            throw refuse("Location is not precise enough. Turn on precise location or move near a window");
        }
        Employee employee = employees.lockById(employeeId).orElseThrow();
        Instant now = Instant.now();
        boolean clockedIn = punches.findFirstByEmployeeIdOrderByAtDesc(employeeId)
                .map(p -> PunchRules.isClockedIn(p.type == Punch.Type.IN, p.at, now))
                .orElse(false);
        if (type == Punch.Type.IN && clockedIn) throw refuse("You are already clocked in");
        if (type == Punch.Type.OUT && !clockedIn) throw refuse("You are not clocked in");

        record Near(Site site, double distance) {}
        Near near = employee.sites.stream()
                .map(s -> new Near(s, Geo.distanceMeters(lat, lon, s.latitude, s.longitude)))
                .filter(n -> n.distance() <= n.site().radiusMeters)
                .min(Comparator.comparingDouble(Near::distance))
                .orElseThrow(() -> refuse("You are not inside any of your approved sites"));

        Punch p = new Punch();
        p.employee = employee;
        p.site = near.site();
        p.type = type;
        p.at = now;
        p.latitude = lat;
        p.longitude = lon;
        p.accuracyMeters = accuracy;
        p.distanceMeters = near.distance();
        p.photoFile = photos.save(photo);
        return punches.save(p);
    }

    private static ApiException refuse(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
