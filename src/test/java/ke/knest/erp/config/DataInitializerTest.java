package ke.knest.erp.config;

import ke.knest.erp.entity.Department;
import ke.knest.erp.repository.AuthAuditLogRepository;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.repository.DeveloperRepository;
import org.junit.jupiter.api.Test;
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
        when(developers.existsByUsernameIgnoreCase("knest.developer")).thenReturn(false);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

        DataInitializer initializer = new DataInitializer(
                mock(DepartmentRepository.class),
                developers,
                mock(AuthAuditLogRepository.class),
                passwordEncoder,
                "");

        assertThrows(IllegalStateException.class, initializer::run);
        verify(developers, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void usesConfiguredPasswordWhenCreatingDeveloperAccount() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("knest.developer")).thenReturn(false);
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
        verify(developers).save(argThat(developer -> "encoded-secret".equals(developer.getPasswordHash())));
    }

    @Test
    void leavesExistingDepartmentsUntouchedOnStartup() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("knest.developer")).thenReturn(true);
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

        verify(departments, never()).save(any());
        verifyNoInteractions(auditLogs, passwordEncoder);
    }

    @Test
    void provisionsDepartmentsWithoutDefaultPasswords() {
        DeveloperRepository developers = mock(DeveloperRepository.class);
        when(developers.existsByUsernameIgnoreCase("knest.developer")).thenReturn(true);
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

        verify(departments, times(8)).save(any(Department.class));
        verify(auditLogs, times(8)).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
