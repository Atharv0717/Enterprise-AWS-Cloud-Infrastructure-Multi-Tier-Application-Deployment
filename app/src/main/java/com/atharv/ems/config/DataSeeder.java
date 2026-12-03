package com.atharv.ems.config;

import com.atharv.ems.model.Employee;
import com.atharv.ems.repository.EmployeeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Adds sample employees on first start so the UI is not empty. */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seed(EmployeeRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.saveAll(List.of(
                new Employee("Aarav", "Kulkarni", "aarav.kulkarni@example.com", "Engineering", "Cloud Engineer", new BigDecimal("850000"), LocalDate.of(2023, 6, 12)),
                new Employee("Isha", "Deshmukh", "isha.deshmukh@example.com", "Engineering", "DevOps Engineer", new BigDecimal("920000"), LocalDate.of(2022, 9, 5)),
                new Employee("Rohan", "Patil", "rohan.patil@example.com", "Human Resources", "HR Manager", new BigDecimal("780000"), LocalDate.of(2021, 1, 18)),
                new Employee("Neha", "Joshi", "neha.joshi@example.com", "Finance", "Accounts Analyst", new BigDecimal("640000"), LocalDate.of(2024, 2, 1)),
                new Employee("Vikram", "More", "vikram.more@example.com", "Sales", "Sales Lead", new BigDecimal("710000"), LocalDate.of(2020, 11, 23)),
                new Employee("Sneha", "Pawar", "sneha.pawar@example.com", "Design", "UI Designer", new BigDecimal("690000"), LocalDate.of(2023, 3, 9)),
                new Employee("Aditya", "Shinde", "aditya.shinde@example.com", "Engineering", "Backend Developer", new BigDecimal("880000"), LocalDate.of(2022, 4, 27)),
                new Employee("Pooja", "Bhosale", "pooja.bhosale@example.com", "Support", "Support Engineer", new BigDecimal("560000"), LocalDate.of(2024, 7, 15))
            ));
        };
    }
}
