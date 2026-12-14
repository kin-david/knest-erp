package ke.boxofart.erp.security;

import jakarta.servlet.http.HttpServletRequest;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.util.DepartmentSlugResolver;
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
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DepartmentRepository departmentRepository) throws Exception {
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
                    "/assets/**",
                    "/favicon.ico"
                ).permitAll()

                // Public Authentication Endpoints
                .requestMatchers(
                    "/auth/login",
                    "/auth/csrf",
                    "/auth/session",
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

            // Redirect unauthenticated/unauthorized portal requests to the appropriate login page
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) ->
                    response.sendRedirect(buildRedirectTarget(request, departmentRepository)))
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    response.sendRedirect(buildRedirectTarget(request, departmentRepository)))
            )

            // Logout configuration
            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessUrl("/?logout")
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

    private static String buildRedirectTarget(HttpServletRequest request,
                                              DepartmentRepository departmentRepository) {
        String contextPath = request.getContextPath() != null ? request.getContextPath() : "";
        String uri = request.getRequestURI();
        String path = (!contextPath.isEmpty() && uri.startsWith(contextPath))
                ? uri.substring(contextPath.length())
                : uri;

        if (path.startsWith("/developer")) {
            return contextPath + "/developer/login";
        }
        return contextPath + DepartmentSlugResolver.buildLoginRedirectUrl(path, departmentRepository);
    }
}
