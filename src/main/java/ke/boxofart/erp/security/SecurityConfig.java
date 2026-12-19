package ke.boxofart.erp.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.util.DepartmentSlugResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    /**
     * The public website and the admin workspace may be opened from file:// or from another origin.
     * The portal API uses session cookies, so credentials and wildcard origin patterns are enabled.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Set-Cookie"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DepartmentRepository departmentRepository) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeHttpRequests(auth -> auth
                // Dashboard filenames now handled by the backend (session-gated)
                .requestMatchers(
                    "/finance-dashboard.html",
                    "/ict-dashboard.html",
                    "/ICT-dashboard.html",
                    "/investment-dashboard.html"
                ).hasRole("DEPARTMENT")

                // Static portal files, ERP landing page and assets
                .requestMatchers(
                    "/",
                    "/*.html",
                    "/*.js",
                    "/*.css",
                    "/index.html",
                    "/admin.html",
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

                // Public shared portal API - customer-facing reads/writes
                .requestMatchers("/api/public/**").permitAll()

                // Portal admin login and session probe must be reachable without a Spring Security context
                .requestMatchers(HttpMethod.POST, "/api/admin/login").permitAll()
                .requestMatchers("/api/admin/session").permitAll()

                // Every other admin API call requires the session established by /api/admin/login
                .requestMatchers("/api/admin/**").authenticated()

                // Existing ERP public authentication endpoints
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
                .requestMatchers("/developer/**").hasRole("DEVELOPER")

                // Protected Department Routes
                .requestMatchers("/departments/**").hasRole("DEPARTMENT")

                // Any other request
                .anyRequest().authenticated()
            )

            // Session configuration
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .maximumSessions(2)
            )

            // REST clients receive JSON status codes; pages keep their existing login redirects
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    if (isApiRequest(request)) {
                        writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED,
                                "UNAUTHORIZED", "Authentication required.");
                        return;
                    }
                    response.sendRedirect(buildRedirectTarget(request, departmentRepository));
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    if (isApiRequest(request)) {
                        writeJsonError(response, HttpServletResponse.SC_FORBIDDEN,
                                "FORBIDDEN", "You do not have permission for this action.");
                        return;
                    }
                    response.sendRedirect(buildRedirectTarget(request, departmentRepository));
                })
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

            // CSRF is not used by the JSON portal API; existing form posts keep standard protection
            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**", "/api/**")
            );

        return http.build();
    }

    private static boolean isApiRequest(HttpServletRequest request) {
        String contextPath = request.getContextPath() != null ? request.getContextPath() : "";
        return request.getRequestURI().startsWith(contextPath + "/api/");
    }

    private static void writeJsonError(HttpServletResponse response, int status, String code, String message)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"ok\":false,\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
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
