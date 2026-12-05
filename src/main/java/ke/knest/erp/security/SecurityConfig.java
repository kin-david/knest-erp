package ke.knest.erp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final DepartmentOtpSessionFilter departmentOtpSessionFilter;

    public SecurityConfig(DepartmentOtpSessionFilter departmentOtpSessionFilter) {
        this.departmentOtpSessionFilter = departmentOtpSessionFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Static resources & ERP Landing Page
                .requestMatchers(
                    "/",
                    "/landing-page.*",
                    "/landing-page.html",
                    "/landing-page.css",
                    "/landing-page.js",
                    "/js/**",
                    "/css/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()

                // Public Authentication Endpoints
                .requestMatchers(
                    "/auth/login",
                    "/auth/verify-otp",
                    "/auth/resend-otp",
                    "/auth/logout",
                    "/developer/login",
                    "/developer/logout",
                    "/h2-console/**"
                ).permitAll()

                // Protected Developer Routes
                .requestMatchers(
                    "/developer/**"
                ).hasRole("DEVELOPER")

                // Protected Department Routes (Filter also validates OTP verification)
                .requestMatchers(
                    "/departments/**"
                ).hasRole("DEPARTMENT")

                // Any other request
                .anyRequest().authenticated()
            )


            // Inject OTP filter before Spring Security authorization filter
            .addFilterBefore(departmentOtpSessionFilter, AuthorizationFilter.class)

            // Session configuration
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .maximumSessions(2)
            )

            // Logout configuration
            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessUrl("/auth/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
            )

            // Frame options for H2 console if active
            .headers(headers -> headers
                .frameOptions(frame -> frame.sameOrigin())
            )

            // CSRF protection enabled (ignoring H2 console only)
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**")
            );

        return http.build();
    }

    @Override
    public String toString() {
        return "SecurityConfig [departmentOtpSessionFilter=" + departmentOtpSessionFilter + ", passwordEncoder()="
                + passwordEncoder() + ", getClass()=" + getClass() + ", hashCode()=" + hashCode() + ", toString()="
                + super.toString() + "]";
    }
}
