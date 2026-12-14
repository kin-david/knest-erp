package ke.boxofart.erp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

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
                    "/auth/csrf",
                    "/auth/logout",
                    "/developer/login",
                    "/developer/logout",
                    "/h2-console/**"
                ).permitAll()

                // Protected Developer Routes
                .requestMatchers(
                    "/developer/**"
                ).hasRole("DEVELOPER")

                // Protected Department Routes
                .requestMatchers(
                    "/departments/**"
                ).hasRole("DEPARTMENT")

                // Any other request
                .anyRequest().authenticated()
            )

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
}
