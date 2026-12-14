package ke.boxofart.erp.service;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Provides real interactive module records, creation, and status workflows
 * for ICT, HR, Research, Supply Chain, Marketing, Legal, and Fund Management dashboards.
 */
@Service
public class DepartmentModuleService {

    public record RecordItem(
            String id,
            String title,
            String owner,
            String category,
            String date,
            String metric,
            String status
    ) {
        public RecordItem withStatus(String nextStatus) {
            return new RecordItem(id, title, owner, category, date, metric, nextStatus);
        }
    }

    public record ModuleDefinition(
            String key,
            String label,
            String subtitle,
            String ownerLabel,
            String metricLabel,
            String nextActionLabel,
            String nextActionStatus
    ) {
    }

    private static final Map<String, List<ModuleDefinition>> DEPT_MODULES = Map.of(
            "ICT", List.of(
                    new ModuleDefinition("tickets", "Support Tickets", "Log, assign, and resolve departmental IT incidents.", "Requester / Dept", "Priority", "Resolve", "Resolved"),
                    new ModuleDefinition("projects", "Projects", "Track infrastructure rollouts, upgrades, and milestones.", "Project Lead", "Progress", "Complete", "Completed"),
                    new ModuleDefinition("assets", "Asset Register", "Manage hardware inventory, software licences, and assignments.", "Assigned To", "Asset Tag / Qty", "Verify", "Active"),
                    new ModuleDefinition("systems", "Network & Systems", "Monitor servers, backups, connectivity, and SLA uptime.", "System Owner", "Uptime / SLA", "Mark Healthy", "Healthy"),
                    new ModuleDefinition("reports", "ICT Reports", "Review SLA compliance, incident trends, and audit summaries.", "Prepared By", "Period", "Approve", "Approved")
            ),
            "HRD", List.of(
                    new ModuleDefinition("staff", "Staff Records", "Maintain staff directory, contracts, and departmental assignments.", "Department", "Grade / Role", "Verify", "Active"),
                    new ModuleDefinition("leave", "Leave Requests", "Review and approve employee annual, sick, and study leave.", "Applicant", "Duration", "Approve", "Approved"),
                    new ModuleDefinition("payroll", "HR Payroll Input", "Coordinate attendance, allowances, and monthly payroll sign-off.", "Unit", "Headcount", "Submit", "Submitted"),
                    new ModuleDefinition("recruitment", "Recruitment", "Track open requisitions, shortlisting, and onboarding pipelines.", "Hiring Lead", "Candidates", "Shortlist", "In Review")
            ),
            "RSD", List.of(
                    new ModuleDefinition("projects", "Research Projects", "Monitor institutional studies, policy briefs, and timelines.", "Lead Researcher", "Milestone", "Publish", "Published"),
                    new ModuleDefinition("publications", "Publications", "Manage working papers, journals, and institutional reports.", "Author", "Reference", "Approve", "Published"),
                    new ModuleDefinition("strategy", "Strategic Initiatives", "Track corporate strategic plan KPIs and quarterly reviews.", "Initiative Owner", "Target KPI", "Mark On Track", "On Track"),
                    new ModuleDefinition("grants", "Grants & Partnerships", "Administer external research grants and donor deliverables.", "Partner", "Grant Value", "Approve", "Active")
            ),
            "SCD", List.of(
                    new ModuleDefinition("requisitions", "Requisitions", "Review departmental purchase requisitions and approvals.", "Requesting Dept", "Est. Value", "Approve", "Approved"),
                    new ModuleDefinition("orders", "Purchase Orders", "Issue and track supplier purchase orders and deliveries.", "Supplier", "Order Total", "Mark Delivered", "Delivered"),
                    new ModuleDefinition("suppliers", "Suppliers", "Manage pre-qualified vendors, contracts, and compliance status.", "Contact", "Category", "Verify", "Approved"),
                    new ModuleDefinition("inventory", "Inventory & Stores", "Track stock levels, reorder thresholds, and stock issues.", "Store Keeper", "Quantity", "Restock", "In Stock")
            ),
            "MKT", List.of(
                    new ModuleDefinition("campaigns", "Campaigns", "Plan and monitor multi-channel brand and outreach campaigns.", "Campaign Lead", "Reach / Target", "Launch", "Active"),
                    new ModuleDefinition("events", "Events & Exhibitions", "Coordinate institutional showcases, launches, and bookings.", "Coordinator", "Venue / Date", "Confirm", "Confirmed"),
                    new ModuleDefinition("assets", "Brand Assets", "Maintain approved BA. BOX OF ART creative kits and templates.", "Designer", "Format", "Approve", "Approved"),
                    new ModuleDefinition("analytics", "Marketing Analytics", "Track engagement conversion rates and inquiry pipeline.", "Analyst", "Metric", "Publish", "Published"),
                    new ModuleDefinition("social", "Social Media", "Schedule, review, and report on approved social content.", "Channel Owner", "Platform / Reach", "Publish", "Published"),
                    new ModuleDefinition("leads", "Leads & Enquiries", "Record prospects and manage enquiry follow-up.", "Lead Owner", "Source / Value", "Qualify", "Qualified")
            ),
            "CSL", List.of(
                    new ModuleDefinition("contracts", "Contracts Register", "Draft, review, and track vendor and partner agreements.", "Counterparty", "Term / Value", "Execute", "Executed"),
                    new ModuleDefinition("board", "Board Papers", "Prepare board packs, minutes, and governance resolutions.", "Secretary", "Session", "Approve", "Approved"),
                    new ModuleDefinition("compliance", "Regulatory Compliance", "Track statutory filings, licences, and audit obligations.", "Regulator", "Due Date", "Mark Filed", "Compliant"),
                    new ModuleDefinition("correspondence", "Legal Correspondence", "Log formal notices, advisory opinions, and legal briefs.", "Counsel", "Priority", "Close", "Closed")
            ),
            "FMD", List.of(
                    new ModuleDefinition("portfolio", "Portfolio Holdings", "Monitor treasury bills, bonds, equities, and cash allocations.", "Custodian", "Allocation", "Rebalance", "Active"),
                    new ModuleDefinition("investments", "Investment Mandates", "Evaluate fixed-income and capital deployment instruments.", "Fund Manager", "Yield / Value", "Approve", "Approved"),
                    new ModuleDefinition("appraisals", "Financial Appraisals", "Review ROI projections, risk profiles, and feasibility memos.", "Analyst", "IRR / Score", "Recommend", "Recommended"),
                    new ModuleDefinition("approvals", "Committee Approvals", "Track investment committee sign-offs and mandate limits.", "Committee", "Limit", "Authorize", "Authorized"),
                    new ModuleDefinition("reports", "Fund Reports", "Generate quarterly NAV, yield performance, and compliance statements.", "Reporting Officer", "Period", "Publish", "Published")
            )
    );

    private final Map<String, List<RecordItem>> store = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> sequences = new ConcurrentHashMap<>();

    public DepartmentModuleService() {
        seedDefaults();
    }

    public String normalizeDeptCode(String code) {
        if (code == null) {
            return "";
        }
        String upper = code.trim().toUpperCase(Locale.ROOT);
        if ("HR".equals(upper)) {
            return "HRD";
        }
        if ("INV".equals(upper)) {
            return "FMD";
        }
        return upper;
    }

    public Optional<ModuleDefinition> getDefinition(String deptCode, String moduleKey) {
        String code = normalizeDeptCode(deptCode);
        String key = normalizeKey(moduleKey);
        List<ModuleDefinition> defs = DEPT_MODULES.get(code);
        if (defs == null) {
            return Optional.empty();
        }
        return defs.stream().filter(d -> d.key().equals(key)).findFirst();
    }

    public List<ModuleDefinition> getModulesForDepartment(String deptCode) {
        return DEPT_MODULES.getOrDefault(normalizeDeptCode(deptCode), List.of());
    }

    public Map<String, Object> getSnapshot(String deptCode, String moduleKey) {
        String code = normalizeDeptCode(deptCode);
        String key = normalizeKey(moduleKey);
        ModuleDefinition def = getDefinition(code, key)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported module: " + moduleKey));
        List<RecordItem> items = listItems(code, key);

        long pendingCount = items.stream()
                .filter(i -> isPendingStatus(i.status()))
                .count();

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("departmentCode", code);
        snapshot.put("module", key);
        snapshot.put("definition", def);
        snapshot.put("items", items);
        snapshot.put("count", items.size());
        snapshot.put("pendingCount", pendingCount);
        snapshot.put("completedCount", items.size() - pendingCount);
        return snapshot;
    }

    public RecordItem createItem(String deptCode,
                                 String moduleKey,
                                 String title,
                                 String owner,
                                 String category,
                                 String date,
                                 String metric) {
        String code = normalizeDeptCode(deptCode);
        String key = normalizeKey(moduleKey);
        if (getDefinition(code, key).isEmpty()) {
            throw new IllegalArgumentException("Unsupported module: " + moduleKey);
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title or description is required.");
        }
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("Owner or counterparty is required.");
        }

        String storeKey = code + ":" + key;
        int next = sequences.computeIfAbsent(storeKey, ignored -> new AtomicInteger(100)).incrementAndGet();
        String prefix = code + "-" + key.substring(0, Math.min(3, key.length())).toUpperCase(Locale.ROOT) + "-";
        String effectiveDate = (date == null || date.isBlank()) ? LocalDate.now().toString() : date.trim();
        String effectiveCategory = (category == null || category.isBlank()) ? "General" : category.trim();
        String effectiveMetric = (metric == null || metric.isBlank()) ? "Standard" : metric.trim();

        RecordItem created = new RecordItem(
                prefix + next,
                title.trim(),
                owner.trim(),
                effectiveCategory,
                effectiveDate,
                effectiveMetric,
                "Pending"
        );

        List<RecordItem> list = store.computeIfAbsent(storeKey, ignored -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (list) {
            list.add(0, created);
        }
        return created;
    }

    public Optional<RecordItem> updateStatus(String deptCode, String moduleKey, String id, String nextStatus) {
        String storeKey = normalizeDeptCode(deptCode) + ":" + normalizeKey(moduleKey);
        if (id == null || nextStatus == null || nextStatus.isBlank()) {
            return Optional.empty();
        }
        List<RecordItem> list = store.get(storeKey);
        if (list == null) {
            return Optional.empty();
        }
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                RecordItem current = list.get(i);
                if (current.id().equals(id)) {
                    RecordItem updated = current.withStatus(nextStatus.trim());
                    list.set(i, updated);
                    return Optional.of(updated);
                }
            }
        }
        return Optional.empty();
    }

    private List<RecordItem> listItems(String deptCode, String moduleKey) {
        List<RecordItem> list = store.get(deptCode + ":" + moduleKey);
        if (list == null) {
            return List.of();
        }
        synchronized (list) {
            return List.copyOf(list);
        }
    }

    private static boolean isPendingStatus(String status) {
        String s = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        return "pending".equals(s) || "in progress".equals(s) || "assigned".equals(s) || "escalated".equals(s) || "in review".equals(s);
    }

    private static String normalizeKey(String key) {
        return key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
    }

    private void seedDefaults() {
        putSeed("ICT", "tickets", List.of(
                new RecordItem("TKT-4821", "Email access issue", "Finance Department", "Messaging", "2026-04-08", "High", "In progress"),
                new RecordItem("TKT-4820", "Printer not responding", "Human Resource", "Hardware", "2026-04-08", "Low", "Resolved"),
                new RecordItem("TKT-4819", "New staff onboarding workstation", "Marketing Department", "Onboarding", "2026-04-07", "Medium", "Assigned"),
                new RecordItem("TKT-4818", "Core Wi-Fi intermittent drops", "Supply Chain", "Network", "2026-04-07", "High", "Escalated")
        ));
        putSeed("ICT", "projects", List.of(
                new RecordItem("ICT-PRJ-104", "Campus fiber redundancy Phase 2", "Eng. Jane Mwende", "Infrastructure", "2026-04-08", "85%", "In progress"),
                new RecordItem("ICT-PRJ-103", "ERP unified department SSO rollout", "Systems Team", "Security", "2026-04-05", "100%", "Completed")
        ));
        putSeed("ICT", "assets", List.of(
                new RecordItem("AST-0912", "Dell Latitude 5550 Workstation", "Marketing Department", "Laptop", "2026-04-07", "Active", "Active"),
                new RecordItem("AST-0911", "Cisco Catalyst 9300 Core Switch", "Server Room B", "Networking", "2026-04-02", "Warranty 2029", "Active")
        ));
        putSeed("ICT", "systems", List.of(
                new RecordItem("SYS-201", "BOX OF ART ERP Production Cluster", "Platform Ops", "Application", "2026-04-08", "99.98%", "Healthy"),
                new RecordItem("SYS-202", "MySQL Primary & Replica Backup", "Database Ops", "Database", "2026-04-08", "99.95%", "Healthy")
        ));
        putSeed("ICT", "reports", List.of(
                new RecordItem("ICT-RPT-14", "Q1 Service Desk SLA & Uptime Report", "Eng. Jane Mwende", "Governance", "2026-04-04", "Q1 2026", "Pending")
        ));

        putSeed("HRD", "staff", List.of(
                new RecordItem("HR-STF-108", "Dr. Peter Kamau", "Finance Department", "Executive", "2026-04-01", "HOD", "Active"),
                new RecordItem("HR-STF-109", "Ms. Caroline Achieng", "Marketing Department", "Management", "2026-04-01", "HOD", "Active")
        ));
        putSeed("HRD", "leave", List.of(
                new RecordItem("HR-LVE-312", "Annual Leave Request", "Grace Wambui (Finance)", "Annual", "2026-04-12", "5 Days", "Pending"),
                new RecordItem("HR-LVE-311", "Study Leave Request", "Brian Omondi (ICT)", "Study", "2026-04-06", "3 Days", "Approved")
        ));
        putSeed("HRD", "payroll", List.of(
                new RecordItem("HR-PRL-04", "April Attendance & Allowance Schedule", "HR Payroll Desk", "Monthly", "2026-04-08", "142 Staff", "Pending")
        ));
        putSeed("HRD", "recruitment", List.of(
                new RecordItem("HR-REC-19", "Senior Financial Analyst", "Finance Department", "Full-Time", "2026-04-07", "12 Applicants", "In review")
        ));

        putSeed("RSD", "projects", List.of(
                new RecordItem("RSD-PRJ-21", "East Africa Creative Economy Index 2026", "Dr. Samuel Otieno", "Market Research", "2026-04-08", "Phase 3", "In progress"),
                new RecordItem("RSD-PRJ-20", "Enterprise Digital Transformation Benchmark", "Strategy Unit", "Strategy", "2026-04-02", "Final", "Published")
        ));
        putSeed("RSD", "publications", List.of(
                new RecordItem("RSD-PUB-09", "Q1 Institutional Growth Policy Brief", "Research Desk", "Policy Brief", "2026-04-05", "Vol. 4", "Pending")
        ));
        putSeed("RSD", "strategy", List.of(
                new RecordItem("RSD-STR-04", "2026–2028 Strategic Pillar Execution", "Executive Board", "Balanced Scorecard", "2026-04-06", "88% Target", "On Track")
        ));
        putSeed("RSD", "grants", List.of(
                new RecordItem("RSD-GRT-07", "Arts Innovation & Heritage Fund Grant", "Cultural Partner", "Grant", "2026-04-03", "KES 6.2M", "Pending")
        ));

        putSeed("SCD", "requisitions", List.of(
                new RecordItem("REQ-804", "Studio Exhibition Lighting Rig", "Marketing Department", "Equipment", "2026-04-08", "KES 280,000", "Pending"),
                new RecordItem("REQ-803", "Archival Framing Materials", "Operations", "Supplies", "2026-04-06", "KES 94,000", "Approved")
        ));
        putSeed("SCD", "orders", List.of(
                new RecordItem("PO-3312", "Enterprise Workstations Batch #2", "TechHub Kenya Ltd", "Hardware", "2026-04-07", "KES 740,000", "Pending"),
                new RecordItem("PO-3310", "Reference & Library Volumes", "Nairobi Book House", "Supplies", "2026-04-04", "KES 120,000", "Delivered")
        ));
        putSeed("SCD", "suppliers", List.of(
                new RecordItem("SUP-041", "Kenya Cloud Systems Ltd", "Account Desk", "ICT Infrastructure", "2026-04-01", "Tier 1", "Approved")
        ));
        putSeed("SCD", "inventory", List.of(
                new RecordItem("INV-219", "Fine-Art Archival Paper Rolls (A0)", "Central Store", "Consumables", "2026-04-08", "48 Units", "Pending")
        ));

        putSeed("MKT", "campaigns", List.of(
                new RecordItem("MKT-CMP-15", "Q2 Collector Showcase Campaign", "Ms. Caroline Achieng", "Digital & Print", "2026-04-08", "42K Reach", "Pending"),
                new RecordItem("MKT-CMP-14", "Spring Institutional Brand Refresh", "Brand Team", "Brand", "2026-04-02", "98% Complete", "Active")
        ));
        putSeed("MKT", "events", List.of(
                new RecordItem("MKT-EVT-08", "Nairobi Collectors Evening", "Events Desk", "Exhibition", "2026-04-18", "120 Guests", "Pending")
        ));
        putSeed("MKT", "assets", List.of(
                new RecordItem("MKT-AST-03", "BA. BOX OF ART Official Brand Guidelines", "Creative Studio", "PDF / SVG", "2026-04-01", "v2.4", "Approved")
        ));
        putSeed("MKT", "analytics", List.of(
                new RecordItem("MKT-ANA-11", "March Lead Conversion & Traffic Digest", "Growth Desk", "Monthly", "2026-04-05", "+18.4%", "Pending")
        ));
        putSeed("MKT", "social", List.of(
                new RecordItem("MKT-SOC-08", "Collector showcase launch series", "Social Desk", "Instagram", "2026-04-18", "12K reach", "Pending")
        ));
        putSeed("MKT", "leads", List.of(
                new RecordItem("MKT-LED-24", "East Africa gallery partnership enquiry", "Partnerships Desk", "Referral", "2026-04-12", "KES 450K", "Pending")
        ));

        putSeed("CSL", "contracts", List.of(
                new RecordItem("LEG-CNT-62", "Master Cloud Services Agreement", "Kenya Cloud Systems Ltd", "Technology", "2026-04-08", "24 Months", "Pending"),
                new RecordItem("LEG-CNT-61", "Gallery Lease Renewal Addendum", "Westlands Holdings", "Property", "2026-04-03", "36 Months", "Executed")
        ));
        putSeed("CSL", "board", List.of(
                new RecordItem("LEG-BRD-19", "Q2 Board Audit & Risk Pack", "Mr. Joseph Mutua", "Board Meeting", "2026-04-14", "18 Items", "Pending")
        ));
        putSeed("CSL", "compliance", List.of(
                new RecordItem("LEG-CMP-33", "Annual Company Registry Filing", "Registrar of Companies", "Statutory", "2026-04-30", "Due Apr 30", "Pending")
        ));
        putSeed("CSL", "correspondence", List.of(
                new RecordItem("LEG-COR-08", "IP Trademark Renewal Notice", "KIPI Registry", "Intellectual Property", "2026-04-06", "Normal", "Pending")
        ));

        putSeed("FMD", "portfolio", List.of(
                new RecordItem("FMD-PRT-01", "Kenya Treasury Bond FXD1/2025/10", "CBK Custody", "Fixed Income", "2026-04-08", "KES 48.0M", "Active"),
                new RecordItem("FMD-PRT-02", "91-Day Treasury Bill Allocation", "Money Market", "Short Term", "2026-04-05", "KES 22.5M", "Active")
        ));
        putSeed("FMD", "investments", List.of(
                new RecordItem("FMD-INV-18", "Infrastructure Bond Tranche B", "Dr. Alice Njoroge", "Fixed Income", "2026-04-09", "14.2% p.a.", "Pending")
        ));
        putSeed("FMD", "appraisals", List.of(
                new RecordItem("FMD-APR-07", "Regional Art Logistics Expansion Appraisal", "Advisory Team", "CapEx", "2026-04-07", "17.8% IRR", "Pending")
        ));
        putSeed("FMD", "approvals", List.of(
                new RecordItem("FMD-APV-12", "Q2 Liquidity Buffer Mandate Adjustment", "Investment Committee", "Mandate", "2026-04-08", "KES 15.0M", "Pending")
        ));
        putSeed("FMD", "reports", List.of(
                new RecordItem("FMD-RPT-04", "March Portfolio Yield & NAV Statement", "Fund Reporting", "Monthly", "2026-04-03", "+1.4% MoM", "Pending")
        ));
    }

    private void putSeed(String deptCode, String moduleKey, List<RecordItem> items) {
        String storeKey = deptCode + ":" + moduleKey;
        store.put(storeKey, Collections.synchronizedList(new ArrayList<>(items)));
        sequences.put(storeKey, new AtomicInteger(500));
    }
}
