package com.atharv.ems.repository;

import com.atharv.ems.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmailIgnoreCase(String email);

    java.util.Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
           SELECT e FROM Employee e
           WHERE (:department IS NULL OR :department = '' OR e.department = :department)
             AND (:q IS NULL OR :q = ''
                  OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                  OR LOWER(e.lastName)  LIKE LOWER(CONCAT('%', :q, '%'))
                  OR LOWER(e.email)     LIKE LOWER(CONCAT('%', :q, '%'))
                  OR LOWER(e.jobTitle)  LIKE LOWER(CONCAT('%', :q, '%')))
           ORDER BY e.firstName, e.lastName
           """)
    List<Employee> search(@Param("q") String q, @Param("department") String department);
}
