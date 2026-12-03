package com.atharv.ems.controller;

import com.atharv.ems.model.Employee;
import com.atharv.ems.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CurrentEmployeeController {
    private final EmployeeRepository employees;
    public CurrentEmployeeController(EmployeeRepository employees) { this.employees = employees; }
    @GetMapping("/api/me")
    public Employee me(Authentication authentication) {
        return employees.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No employee profile is linked to this login."));
    }
}
