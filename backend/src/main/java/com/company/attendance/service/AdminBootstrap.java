package com.company.attendance.service;

import com.company.attendance.AppProperties;
import com.company.attendance.model.Employee;
import com.company.attendance.model.EmployeeRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Creates the first administrator when the database is empty. */
@Component
public class AdminBootstrap implements ApplicationRunner {
    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;
    private final AppProperties props;

    public AdminBootstrap(EmployeeRepository employees, PasswordEncoder passwords, AppProperties props) {
        this.employees = employees;
        this.passwords = passwords;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (employees.count() > 0 || props.adminEmail() == null || props.adminEmail().isBlank()) return;
        AuthService.checkPassword(props.adminPassword());
        Employee admin = new Employee();
        admin.email = props.adminEmail().trim().toLowerCase(Locale.ROOT);
        admin.name = "Administrator";
        admin.passwordHash = passwords.encode(props.adminPassword());
        admin.role = Employee.Role.ADMIN;
        employees.save(admin);
    }
}
