package ke.boxofart.erp.util;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves department names and URL slugs consistently across authentication,
 * security redirects, and department dashboard routes.
 */
public final class DepartmentSlugResolver {

    private static final Pattern DEPARTMENT_PATH_PATTERN =
            Pattern.compile("^/departments/([^/]+)(?:/.*)?$");

    private static final Map<String, String> SLUG_ALIASES = Map.ofEntries(
            Map.entry("ict", "ICT Department"),
            Map.entry("ict-department", "ICT Department"),
            Map.entry("finance", "Finance Department"),
            Map.entry("finance-department", "Finance Department"),
            Map.entry("research-planning-business-development", "Research and Strategy Department"),
            Map.entry("research-and-strategy-department", "Research and Strategy Department"),
            Map.entry("supply-chain", "Supply Chain Department"),
            Map.entry("supply-chain-department", "Supply Chain Department"),
            Map.entry("procurement", "Supply Chain Department"),
            Map.entry("hr", "Human Resource Department"),
            Map.entry("human-resource-department", "Human Resource Department"),
            Map.entry("marketing", "Marketing Department"),
            Map.entry("marketing-department", "Marketing Department"),
            Map.entry("legal-corporation-secretary", "Corporation Secretary and Legal Department"),
            Map.entry("corporation-secretary-and-legal-department", "Corporation Secretary and Legal Department"),
            Map.entry("fund-management", "Fund Management Department"),
            Map.entry("fund-management-department", "Fund Management Department")
    );

    private DepartmentSlugResolver() {
    }

    /**
     * Converts a department name into a canonical URL slug (e.g. "Finance Department" -> "finance-department").
     */
    public static String toSlug(String departmentName) {
        if (departmentName == null) {
            return "";
        }
        return departmentName.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }

    /**
     * Returns the dashboard path for a department name.
     */
    public static String dashboardPath(String departmentName) {
        return "/departments/" + toSlug(departmentName) + "/dashboard";
    }

    /**
     * Resolves a department name from an exact name, URL slug, or known alias.
     */
    public static Optional<String> resolveDepartmentName(String nameOrSlug, DepartmentRepository repository) {
        if (nameOrSlug == null || nameOrSlug.isBlank()) {
            return Optional.empty();
        }

        String trimmed = nameOrSlug.trim();
        if (repository != null) {
            Optional<Department> exact = repository.findByNameIgnoreCase(trimmed);
            if (exact.isPresent()) {
                return Optional.of(exact.get().getName());
            }
        }

        String normalizedSlug = toSlug(trimmed);
        if (repository != null && !normalizedSlug.isEmpty()) {
            for (Department department : repository.findAll()) {
                if (normalizedSlug.equals(toSlug(department.getName()))) {
                    return Optional.of(department.getName());
                }
            }
        }

        return Optional.ofNullable(SLUG_ALIASES.get(normalizedSlug));
    }

    /**
     * Builds the login redirect URL for an unauthenticated /departments/... request,
     * prefilling ?dept= when the path slug maps to a known department.
     */
    public static String buildLoginRedirectUrl(String requestPath, DepartmentRepository repository) {
        String base = "/auth/login?error=AuthenticationRequired";
        if (requestPath == null) {
            return base;
        }
        Matcher matcher = DEPARTMENT_PATH_PATTERN.matcher(requestPath);
        if (!matcher.matches()) {
            return base;
        }
        String slug = matcher.group(1);
        Optional<String> departmentName = resolveDepartmentName(slug, repository);
        return departmentName
                .map(name -> base + "&dept=" + URLEncoder.encode(name, StandardCharsets.UTF_8))
                .orElse(base);
    }
}
