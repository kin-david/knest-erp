package ke.boxofart.erp.config;

import ke.boxofart.erp.entity.AuthAuditLog;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.Developer;
import ke.boxofart.erp.repository.AuthAuditLogRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.repository.DeveloperRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.springframework.lang.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DataInitializerTest {

    @Test
    void requiresConfiguredPasswordWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                mock(DepartmentRepository.class),
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "");

        assertThrows(IllegalStateException.class, initializer::run);
        verify(developers, never()).save(nonNullMatcher(any(Developer.class)));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void requiresMinimumPasswordLengthWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                mock(DepartmentRepository.class),
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "short");

        assertThrows(IllegalStateException.class, initializer::run);
        verify(developers, never()).save(nonNullMatcher(any(Developer.class)));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void usesConfiguredPasswordWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(false);
        Department department = new Department("Seeded department", "SEED", "HOD", "hod@example.com");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.of(department));
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("local-only-strong-secret")).thenReturn("encoded-secret");

        DataInitializer initializer = new DataInitializer(
                departments,
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "local-only-strong-secret");

        initializer.run();

        verify(passwordEncoder).encode("local-only-strong-secret");
        verify(developers).save(nonNullMatcher(argThat(
                (ArgumentMatcher<Developer>) developer -> "encoded-secret".equals(developer.getPasswordHash()))));
    }

    @Test
    void leavesExistingDepartmentsUntouchedOnStartup() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(true);
        Department department = new Department("Seeded department", "SEED", "HOD", "hod@example.com");
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.of(department));
        AuthAuditLogRepository auditLogs = mock(AuthAuditLogRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                departments,
                developers,
                auditLogs,
                passwordEncoder,
                "");

        initializer.run();

        verify(departments, never()).save(nonNullMatcher(any(Department.class)));
        verifyNoInteractions(auditLogs, passwordEncoder);
    }

    @Test
    void provisionsDepartmentsWithoutDefaultPasswords() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("boxofart.developer")).thenReturn(true);
        DepartmentRepository departments = mock(DepartmentRepository.class);
        when(departments.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        AuthAuditLogRepository auditLogs = mock(AuthAuditLogRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                departments,
                developers,
                auditLogs,
                passwordEncoder,
                "");

        initializer.run();

        verify(departments, times(8)).save(nonNullMatcher(any(Department.class)));
        verify(auditLogs, times(8)).save(nonNullMatcher(any(AuthAuditLog.class)));
        verifyNoInteractions(passwordEncoder);
    }

    @NonNull
    @SuppressWarnings("null")
    private static <T> T nonNullMatcher(T matcherResult) {
        return matcherResult;
    }
}
