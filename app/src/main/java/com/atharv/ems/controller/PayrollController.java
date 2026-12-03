package com.atharv.ems.controller;

import com.atharv.ems.model.Employee;
import com.atharv.ems.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class PayrollController {
    private static final BigDecimal BASIC_RATIO = new BigDecimal("0.40");
    private static final BigDecimal PF_RATE = new BigDecimal("0.12");
    private final EmployeeRepository employees;
    public PayrollController(EmployeeRepository employees) { this.employees = employees; }

    @GetMapping("/api/payroll")
    public List<Map<String, Object>> all() { return employees.findAll().stream().map(this::calculate).toList(); }

    @GetMapping("/api/payroll/me")
    public Map<String, Object> mine(Authentication authentication) {
        Employee employee = employees.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No employee profile is linked to this login."));
        return calculate(employee);
    }

    private Map<String, Object> calculate(Employee e) {
        BigDecimal annual = zero(e.getSalary()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal monthly = annual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal basicAnnual = annual.multiply(BASIC_RATIO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal basicMonthly = basicAnnual.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal pfMonthly = basicMonthly.multiply(PF_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal pfAnnual = pfMonthly.multiply(BigDecimal.valueOf(12)).setScale(2, RoundingMode.HALF_UP);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("employeeId", e.getId()); out.put("employeeName", e.getFirstName() + " " + e.getLastName());
        out.put("email", e.getEmail()); out.put("department", e.getDepartment());
        out.put("annualGross", annual); out.put("monthlyGross", monthly); out.put("basicAnnual", basicAnnual); out.put("basicMonthly", basicMonthly);
        out.put("employeePfMonthly", pfMonthly); out.put("employeePfAnnual", pfAnnual);
        out.put("employerPfMonthly", pfMonthly); out.put("employerPfAnnual", pfAnnual);
        out.put("estimatedTakeHomeMonthly", monthly.subtract(pfMonthly).setScale(2, RoundingMode.HALF_UP));
        return out;
    }
    private BigDecimal zero(BigDecimal n) { return n == null ? BigDecimal.ZERO : n; }
}
