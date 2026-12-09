package com.company.attendance.web;

import com.company.attendance.core.PunchRules;
import com.company.attendance.model.*;
import com.company.attendance.service.PunchService;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/me")
public class PunchController {
    record Status(boolean clockedIn, List<Views.SiteView> sites, List<Views.PunchView> history) {}

    private final PunchService service;
    private final PunchRepository punches;
    private final EmployeeRepository employees;

    public PunchController(PunchService service, PunchRepository punches, EmployeeRepository employees) {
        this.service = service;
        this.punches = punches;
        this.employees = employees;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Status status(@AuthenticationPrincipal Jwt jwt) {
        Long id = Long.valueOf(jwt.getSubject());
        List<Punch> history = punches.findTop60ByEmployeeIdOrderByAtDesc(id);
        boolean in = !history.isEmpty() && PunchRules.isClockedIn(
                history.get(0).type == Punch.Type.IN, history.get(0).at, Instant.now());
        return new Status(in,
                employees.findById(id).orElseThrow().sites.stream().map(Views.SiteView::of).toList(),
                history.stream().map(Views.PunchView::of).toList());
    }

    @PostMapping(value = "/punches", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Views.PunchView punch(@AuthenticationPrincipal Jwt jwt,
                                 @RequestParam("type") Punch.Type type,
                                 @RequestParam("latitude") double latitude,
                                 @RequestParam("longitude") double longitude,
                                 @RequestParam("accuracy") double accuracy,
                                 @RequestParam(value = "mocked", defaultValue = "false") boolean mocked,
                                 @RequestPart("photo") MultipartFile photo) {
        return Views.PunchView.of(service.punch(Long.valueOf(jwt.getSubject()), type,
                latitude, longitude, accuracy, mocked, photo));
    }
}
