package ke.knest.erp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import ke.knest.erp.entity.AuthAuditLog;
import ke.knest.erp.entity.Department;
import ke.knest.erp.entity.DepartmentCredential;
import ke.knest.erp.entity.Developer;
import ke.knest.erp.repository.AuthAuditLogRepository;
import ke.knest.erp.repository.DepartmentCredentialRepository;
import ke.knest.erp.repository.DepartmentRepository;
import ke.knest.erp.repository.DeveloperRepository;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DepartmentRepository departmentRepository;
    private final DepartmentCredentialRepository credentialRepository;
    private final DeveloperRepository developerRepository;
    private final AuthAuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(DepartmentRepository departmentRepository,
                           DepartmentCredentialRepository credentialRepository,
                           DeveloperRepository developerRepository,
                           AuthAuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder) {
        this.departmentRepository = departmentRepository;
        this.credentialRepository = credentialRepository;
        this.developerRepository = developerRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initDeveloper();
        initDepartments();
    }

    private void initDeveloper() {
        if (!developerRepository.existsByUsernameIgnoreCase("knest.developer")) {
            Developer developer = new Developer(
                    "knest.developer",
                    passwordEncoder.encode("DevKNEST#2026!"),
                    "Authorized Lead Developer",
                    "lead.developer@knest.ac.ke"
            );
            developerRepository.save(developer);
            log.info("Initialized default developer account: knest.developer");
        }
    }

    private void initDepartments() {
        createDeptIfNotExists(
                "ICT Department",
                "ICT",
                "Eng. Jane Mwende",
                "hod.ict@knest.ac.ke",
                "ICT#KNEST2026"
        );

        createDeptIfNotExists(
                "Finance Department",
                "FIN",
                "Dr. Peter Kamau",
                "hod.finance@knest.ac.ke",
                "Finance#KNEST2026"
        );

        createDeptIfNotExists(
                "Research and Strategy Department",
                "RSD",
                "Dr. Samuel Otieno",
                "hod.research@knest.ac.ke",
                "Research#KNEST2026"
        );

        createDeptIfNotExists(
                "Supply Chain Department",
                "SCD",
                "Mr. David Kimani",
                "hod.supplychain@knest.ac.ke",
                "SupplyChain#KNEST2026"
        );

        createDeptIfNotExists(
                "Human Resource Department",
                "HRD",
                "Dr. Sarah Wanjiku",
                "hod.hr@knest.ac.ke",
                "HR#KNEST2026"
        );

        createDeptIfNotExists(
                "Marketing Department",
                "MKT",
                "Ms. Caroline Achieng",
                "hod.marketing@knest.ac.ke",
                "Marketing#KNEST2026"
        );

        createDeptIfNotExists(
                "Corporation Secretary and Legal Department",
                "CSL",
                "Mr. Joseph Mutua",
                "hod.legal@knest.ac.ke",
                "Legal#KNEST2026"
        );

        createDeptIfNotExists(
                "Fund Management Department",
                "FMD",
                "Dr. Alice Njoroge",
                "hod.fundmanagement@knest.ac.ke",
                "FundMgmt#KNEST2026"
        );
    }

    private void createDeptIfNotExists(String name, String code, String hodName, String hodEmail, String defaultPassword) {
        if (!departmentRepository.existsByNameIgnoreCase(name)) {
            Department department = new Department(name, code, hodName, hodEmail);
            departmentRepository.save(department);

            DepartmentCredential credential = new DepartmentCredential(
                    department,
                    passwordEncoder.encode(defaultPassword)
            );
            // Initially set lastOtpVerifiedAt to null so first login triggers weekly OTP verification
            credential.setLastOtpVerifiedAt(null);
            credentialRepository.save(credential);

            auditLogRepository.save(new AuthAuditLog(
                    name,
                    "SYSTEM_INIT",
                    "DEPARTMENT_PROVISIONED",
                    "SUCCESS",
                    "127.0.0.1",
                    "System Boot",
                    "Department provisioned with developer-controlled initial credentials."
            ));

            log.info("Provisioned department '{}' with HOD <{}>", name, hodEmail);
        }
    }
}

