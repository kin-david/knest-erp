package ke.knest.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import ke.knest.erp.entity.AuthAuditLog;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.Developer;
import ke.knest.erp.repository.AuthAuditLogRepository;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.repository.DeveloperRepository;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DepartmentRepository departmentRepository;
    private final DeveloperRepository developerRepository;
    private final AuthAuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialDeveloperPassword;

    public DataInitializer(DepartmentRepository departmentRepository,
                           DeveloperRepository developerRepository,
                           AuthAuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${knest.developer.initial-password:}") String initialDeveloperPassword) {
        this.departmentRepository = departmentRepository;
        this.developerRepository = developerRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialDeveloperPassword = initialDeveloperPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initDeveloper();
        initDepartments();
    }

    private void initDeveloper() {
        if (!developerRepository.existsByUsernameIgnoreCase("knest.developer")) {
            if (initialDeveloperPassword == null || initialDeveloperPassword.isBlank()) {
                throw new IllegalStateException(
                        "KNEST_DEVELOPER_INITIAL_PASSWORD must be configured to provision the initial developer account.");
            }

            Developer developer = new Developer(
                    "knest.developer",
                    passwordEncoder.encode(initialDeveloperPassword),
                    "Authorized Lead Developer",
                    "lead.developer@knest.ac.ke"
            );
            developerRepository.save(developer);
            log.info("Initialized developer account: knest.developer");
        }
    }

    private void initDepartments() {
        createDeptIfNotExists(
                "ICT Department",
                "ICT",
                "Eng. Jane Mwende",
                "hod.ict@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Finance Department",
                "FIN",
                "Dr. Peter Kamau",
                "hod.finance@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Research and Strategy Department",
                "RSD",
                "Dr. Samuel Otieno",
                "hod.research@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Supply Chain Department",
                "SCD",
                "Mr. David Kimani",
                "hod.supplychain@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Human Resource Department",
                "HRD",
                "Dr. Sarah Wanjiku",
                "hod.hr@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Marketing Department",
                "MKT",
                "Ms. Caroline Achieng",
                "hod.marketing@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Corporation Secretary and Legal Department",
                "CSL",
                "Mr. Joseph Mutua",
                "hod.legal@knest.ac.ke"
        );

        createDeptIfNotExists(
                "Fund Management Department",
                "FMD",
                "Dr. Alice Njoroge",
                "hod.fundmanagement@knest.ac.ke"
        );
    }

    private void createDeptIfNotExists(String name, String code, String hodName, String hodEmail) {
        Department department = departmentRepository.findByNameIgnoreCase(name).orElse(null);

        if (department == null) {
            department = new Department(name, code, hodName, hodEmail);
            departmentRepository.save(department);

            auditLogRepository.save(new AuthAuditLog(
                    name,
                    "SYSTEM_INIT",
                    "DEPARTMENT_PROVISIONED",
                    "SUCCESS",
                    "127.0.0.1",
                    "System Boot",
                    "Department provisioned; credentials must be set by an authorized developer."
            ));

            log.info("Provisioned department '{}' with HOD <{}>", name, hodEmail);
        }
    }
}
