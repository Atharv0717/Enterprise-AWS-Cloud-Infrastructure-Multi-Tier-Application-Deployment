package com.atharv.ems.service;

import com.atharv.ems.exception.DuplicateEmailException;
import com.atharv.ems.exception.EmployeeNotFoundException;
import com.atharv.ems.model.Employee;
import com.atharv.ems.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Employee> search(String q, String department) {
        return repository.search(q, department);
    }

    @Transactional(readOnly = true)
    public Employee get(Long id) {
        return repository.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    public Employee create(Employee e) {
        if (repository.existsByEmailIgnoreCase(e.getEmail())) {
            throw new DuplicateEmailException(e.getEmail());
        }
        e.setId(null);
        return repository.save(e);
    }

    public Employee update(Long id, Employee in) {
        Employee e = get(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(in.getEmail(), id)) {
            throw new DuplicateEmailException(in.getEmail());
        }
        e.setFirstName(in.getFirstName());
        e.setLastName(in.getLastName());
        e.setEmail(in.getEmail());
        e.setDepartment(in.getDepartment());
        e.setJobTitle(in.getJobTitle());
        e.setSalary(in.getSalary());
        e.setJoinDate(in.getJoinDate());
        return repository.save(e);
    }

    public void delete(Long id) {
        repository.delete(get(id));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        List<Employee> all = repository.findAll();
        Map<String, Long> byDept = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Employee e : all) {
            byDept.merge(e.getDepartment(), 1L, Long::sum);
            total = total.add(e.getSalary());
        }
        BigDecimal avg = all.isEmpty() ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(all.size()), 0, RoundingMode.HALF_UP);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalEmployees", all.size());
        out.put("departments", byDept.size());
        out.put("averageSalary", avg);
        out.put("byDepartment", byDept);
        return out;
    }
}
