package com.company.attendance.web;

import com.company.attendance.core.Csv;
import com.company.attendance.core.Geo;
import com.company.attendance.model.*;
import com.company.attendance.service.ApiException;
import com.company.attendance.service.AuthService;
import com.company.attendance.service.PhotoStore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@Transactional
public class AdminController {
    record SiteRequest(@NotBlank String name, double latitude, double longitude,
                       @Min(20) @Max(5000) int radiusMeters, @NotBlank String timeZone) {}
    record EmployeeRequest(@NotBlank String name, @NotBlank @Email String email,
                           @NotBlank String temporaryPassword, @NotEmpty List<Long> siteIds) {}
    record ResetRequest(@NotBlank String temporaryPassword) {}

    private final SiteRepository sites;
    private final EmployeeRepository employees;
    private final PunchRepository punches;
    private final PasswordEncoder passwords;
    private final PhotoStore photos;

    public AdminController(SiteRepository sites, EmployeeRepository employees, PunchRepository punches,
                           PasswordEncoder passwords, PhotoStore photos) {
        this.sites = sites;
        this.employees = employees;
        this.punches = punches;
        this.passwords = passwords;
        this.photos = photos;
    }

    @GetMapping("/sites")
    public List<Views.SiteView> sites() {
        return sites.findAll().stream().map(Views.SiteView::of).toList();
    }

    @PostMapping("/sites")
    public Views.SiteView addSite(@Valid @RequestBody SiteRequest r) {
        if (!Geo.validCoordinates(r.latitude(), r.longitude())) throw bad("Invalid coordinates");
        try {
            ZoneId.of(r.timeZone());
        } catch (DateTimeException e) {
            throw bad("Unknown time zone. Example: America/Chicago or Asia/Kolkata");
        }
        Site s = new Site();
        s.name = r.name().trim();
        s.latitude = r.latitude();
        s.longitude = r.longitude();
        s.radiusMeters = r.radiusMeters();
        s.timeZone = r.timeZone();
        return Views.SiteView.of(sites.save(s));
    }

    @GetMapping("/employees")
    public List<Views.EmployeeView> employees() {
        return employees.findAll().stream().map(Views.EmployeeView::of).toList();
    }

    @PostMapping("/employees")
    public Views.EmployeeView addEmployee(@Valid @RequestBody EmployeeRequest r) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (employees.existsByEmail(email)) throw bad("That email is already registered");
        AuthService.checkPassword(r.temporaryPassword());
        Employee e = new Employee();
        e.name = r.name().trim();
        e.email = email;
        e.passwordHash = passwords.encode(r.temporaryPassword());
        e.sites = new HashSet<>(sites.findAllById(r.siteIds()));
        if (e.sites.isEmpty()) throw bad("Choose at least one site");
        return Views.EmployeeView.of(employees.save(e));
    }

    @PutMapping("/employees/{id}/sites")
    public Views.EmployeeView setSites(@PathVariable("id") Long id, @RequestBody List<Long> siteIds) {
        Employee e = find(id);
        e.sites = new HashSet<>(sites.findAllById(siteIds));
        return Views.EmployeeView.of(e);
    }

    /** Lost phone: new temporary password, new authenticator setup, all sessions ended. */
    @PostMapping("/employees/{id}/reset")
    public Views.EmployeeView reset(@PathVariable("id") Long id, @Valid @RequestBody ResetRequest r) {
        AuthService.checkPassword(r.temporaryPassword());
        Employee e = find(id);
        e.passwordHash = passwords.encode(r.temporaryPassword());
        e.totpEnabled = false;
        e.totpSecret = null;
        e.lockedUntil = null;
        e.failedLogins = 0;
        e.tokenVersion++;
        return Views.EmployeeView.of(e);
    }

    @PostMapping("/employees/{id}/active")
    public Views.EmployeeView setActive(@PathVariable("id") Long id, @RequestParam("value") boolean value) {
        Employee e = find(id);
        e.active = value;
        e.tokenVersion++;
        return Views.EmployeeView.of(e);
    }

    @GetMapping("/punches")
    public List<Views.PunchView> punches(@RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return range(from, to).stream().map(Views.PunchView::of).toList();
    }

    @GetMapping("/punches.csv")
    public ResponseEntity<String> csv(@RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        StringBuilder out = new StringBuilder("Employee,Email,Type,Local time,Time zone,Site,Distance (m)\r\n");
        for (Punch p : range(from, to)) {
            out.append(String.join(",",
                    Csv.cell(p.employee.name), Csv.cell(p.employee.email), p.type.name(),
                    format.format(p.at.atZone(ZoneId.of(p.site.timeZone))), p.site.timeZone,
                    Csv.cell(p.site.name), String.valueOf(Math.round(p.distanceMeters)))).append("\r\n");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=attendance.csv")
                .body(out.toString());
    }

    @GetMapping("/punches/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable("id") Long id) {
        byte[] bytes = photos.read(punches.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found")).photoFile);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes);
    }

    /** Dates mean the local day at each site. The query is padded so no time zone is cut off. */
    private List<Punch> range(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || from.plusDays(93).isBefore(to)) throw bad("Choose a range of up to 93 days");
        return punches.findByAtBetweenOrderByAtDesc(
                        from.minusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                        to.plusDays(2).atStartOfDay(ZoneOffset.UTC).toInstant())
                .stream()
                .filter(p -> {
                    LocalDate local = p.at.atZone(ZoneId.of(p.site.timeZone)).toLocalDate();
                    return !local.isBefore(from) && !local.isAfter(to);
                })
                .toList();
    }

    private Employee find(Long id) {
        return employees.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
