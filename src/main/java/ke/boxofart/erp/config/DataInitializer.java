package ke.boxofart.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import ke.boxofart.erp.entity.AuthAuditLog;
import ke.boxofart.erp.entity.Department;
import ke.boxofart.erp.entity.Developer;
import ke.boxofart.erp.repository.AuthAuditLogRepository;
import ke.boxofart.erp.repository.DepartmentRepository;
import ke.boxofart.erp.repository.DeveloperRepository;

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
                           @Value("${BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD:}") String initialDeveloperPassword) {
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
        if (!developerRepository.existsByUsernameIgnoreCase("boxofart.developer")) {
            if (initialDeveloperPassword == null || initialDeveloperPassword.isBlank()) {
                throw new IllegalStateException(
                        "BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD must be configured to provision the initial developer account.");
            }
            if (initialDeveloperPassword.length() < 8) {
                throw new IllegalStateException(
                        "BOX_OF_ART_DEVELOPER_INITIAL_PASSWORD must be at least 8 characters long.");
            }

            Developer developer = new Developer(
                    "boxofart.developer",
                    passwordEncoder.encode(initialDeveloperPassword),
                    "Authorized Lead Developer",
                    "lead.developer@boxofart.ac.ke"
            );
            developerRepository.save(developer);
            log.info("Initialized developer account: boxofart.developer");
        }
    }

    private void initDepartments() {
        createDeptIfNotExists(
                "ICT Department",
                "ICT",
                "Eng. Jane Mwende",
                "hod.ict@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Finance Department",
                "FIN",
                "Dr. Peter Kamau",
                "hod.finance@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Research and Strategy Department",
                "RSD",
                "Dr. Samuel Otieno",
                "hod.research@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Supply Chain Department",
                "SCD",
                "Mr. David Kimani",
                "hod.supplychain@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Human Resource Department",
                "HRD",
                "Dr. Sarah Wanjiku",
                "hod.hr@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Marketing Department",
                "MKT",
                "Ms. Caroline Achieng",
                "hod.marketing@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Corporation Secretary and Legal Department",
                "CSL",
                "Mr. Joseph Mutua",
                "hod.legal@boxofart.ac.ke"
        );

        createDeptIfNotExists(
                "Fund Management Department",
                "FMD",
                "Dr. Alice Njoroge",
                "hod.fundmanagement@boxofart.ac.ke"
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
