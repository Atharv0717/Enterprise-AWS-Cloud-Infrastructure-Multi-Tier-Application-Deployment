package com.atharv.ems.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }

    @Bean
    UserDetailsService userDetailsService(PasswordEncoder encoder,
            @Value("${APP_ADMIN_USERNAME:admin@company.example}") String adminUsername,
            @Value("${APP_ADMIN_PASSWORD:ChangeMeAdmin!2026}") String adminPassword,
            @Value("${APP_EMPLOYEE_USERNAME:aarav.kulkarni@example.com}") String employeeUsername,
            @Value("${APP_EMPLOYEE_PASSWORD:ChangeMeEmployee!2026}") String employeePassword) {
        return new InMemoryUserDetailsManager(
            User.withUsername(adminUsername).password(encoder.encode(adminPassword)).roles("ADMIN").build(),
            User.withUsername(employeeUsername).password(encoder.encode(employeePassword)).roles("EMPLOYEE").build()
        );
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        CsrfTokenRequestAttributeHandler csrfRequestHandler = new CsrfTokenRequestAttributeHandler();
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/css/**", "/js/**", "/favicon.ico", "/error", "/actuator/health").permitAll()
                .requestMatchers("/admin.html", "/payroll.html", "/api/employees/**", "/api/payroll").hasRole("ADMIN")
                .requestMatchers("/employee.html", "/api/me", "/api/payroll/me").hasRole("EMPLOYEE")
                .requestMatchers("/api/documents/**", "/documents.html", "/api/session", "/home").authenticated()
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").loginProcessingUrl("/login").defaultSuccessUrl("/home", true).permitAll())
            .logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout").invalidateHttpSession(true).deleteCookies("JSESSIONID"))
            .csrf(csrf -> csrf.csrfTokenRepository(csrfRepository).csrfTokenRequestHandler(csrfRequestHandler));
        return http.build();
    }
}
