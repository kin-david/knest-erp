package ke.boxofart.erp.util;

import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DepartmentSlugResolverTest {

    @Test
    void buildsCanonicalSlugAndDashboardPath() {
        assertEquals("ict-department", DepartmentSlugResolver.toSlug("ICT Department"));
        assertEquals("/departments/finance-department/dashboard",
                DepartmentSlugResolver.dashboardPath("Finance Department"));
        assertEquals("/departments/corporation-secretary-and-legal-department/dashboard",
                DepartmentSlugResolver.dashboardPath("Corporation Secretary and Legal Department"));
    }

    @Test
    void resolvesDepartmentNameFromExactNameSlugOrAlias() {
        Department finance = new Department("Finance Department", "FIN", "Dr. Peter Kamau", "hod.finance@boxofart.ac.ke");
        Department custom = new Department("Library Services", "LIB", "HOD", "hod.lib@boxofart.ac.ke");
        DepartmentRepository repository = mock(DepartmentRepository.class);
        when(repository.findByNameIgnoreCase("Finance Department")).thenReturn(Optional.of(finance));
        when(repository.findByNameIgnoreCase("library-services")).thenReturn(Optional.empty());
        when(repository.findAll()).thenReturn(List.of(finance, custom));

        assertEquals(Optional.of("Finance Department"),
                DepartmentSlugResolver.resolveDepartmentName("Finance Department", repository));
        assertEquals(Optional.of("Library Services"),
                DepartmentSlugResolver.resolveDepartmentName("library-services", repository));
        assertEquals(Optional.of("Human Resource Department"),
                DepartmentSlugResolver.resolveDepartmentName("hr", repository));
        assertTrue(DepartmentSlugResolver.resolveDepartmentName("unknown-dept", repository).isEmpty());
    }

    @Test
    void buildsLoginRedirectWithPrefilledDepartmentForKnownSlug() {
        DepartmentRepository repository = mock(DepartmentRepository.class);
        when(repository.findAll()).thenReturn(List.of());

        assertEquals("/auth/login?error=AuthenticationRequired&dept=Finance+Department",
                DepartmentSlugResolver.buildLoginRedirectUrl("/departments/finance-department/dashboard", repository));
        assertEquals("/auth/login?error=AuthenticationRequired",
                DepartmentSlugResolver.buildLoginRedirectUrl("/departments/unknown-department/dashboard", repository));
    }
}
