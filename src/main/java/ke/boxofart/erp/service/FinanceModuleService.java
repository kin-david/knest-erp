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
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages operational records for the Finance Department's functional dashboard modules
 * (Imprest, PSV, Invoices, Payroll, and Budget).
 */
@Service
public class FinanceModuleService {

    public static final Set<String> SUPPORTED_MODULES = Set.of(
            "imprest", "psv", "invoices", "payroll", "budget"
    );

    public record ModuleItem(
            String id,
            String title,
            String party,
            String category,
            String date,
            long amountKes,
            long secondaryAmountKes,
            String status
    ) {
        public ModuleItem withStatus(String nextStatus) {
            return new ModuleItem(id, title, party, category, date, amountKes, secondaryAmountKes, nextStatus);
        }
    }

    private final Map<String, List<ModuleItem>> store = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> sequences = new ConcurrentHashMap<>();

    public FinanceModuleService() {
        seedDefaults();
    }

    public boolean isSupportedModule(String module) {
        return module != null && SUPPORTED_MODULES.contains(normalize(module));
    }

    public List<ModuleItem> listItems(String module) {
        String key = normalize(module);
        List<ModuleItem> items = store.get(key);
        if (items == null) {
            return List.of();
        }
        synchronized (items) {
            return List.copyOf(items);
        }
    }

    public Map<String, Object> getModuleSnapshot(String module) {
        String key = normalize(module);
        List<ModuleItem> items = listItems(key);

        long totalPrimary = 0;
        long totalSecondary = 0;
        long pendingCount = 0;
        long completedCount = 0;

        for (ModuleItem item : items) {
            totalPrimary += item.amountKes();
            totalSecondary += item.secondaryAmountKes();
            String st = item.status().toLowerCase(Locale.ROOT);
            if ("pending".equals(st) || "draft".equals(st) || "active".equals(st)) {
                pendingCount++;
            } else if ("approved".equals(st) || "paid".equals(st) || "retired".equals(st)
                    || "processed".equals(st) || "on track".equals(st)) {
                completedCount++;
            }
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("module", key);
        snapshot.put("items", items);
        snapshot.put("count", items.size());
        snapshot.put("totalPrimaryKes", totalPrimary);
        snapshot.put("totalSecondaryKes", totalSecondary);
        snapshot.put("pendingCount", pendingCount);
        snapshot.put("completedCount", completedCount);
        return snapshot;
    }

    public ModuleItem createItem(String module,
                                 String title,
                                 String party,
                                 String category,
                                 String date,
                                 long amountKes,
                                 long secondaryAmountKes) {
        String key = normalize(module);
        if (!isSupportedModule(key)) {
            throw new IllegalArgumentException("Unsupported finance module: " + module);
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Description or title is required.");
        }
        if (party == null || party.isBlank()) {
            throw new IllegalArgumentException("Payee, staff member, or category owner is required.");
        }
        if (amountKes <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (secondaryAmountKes < 0) {
            throw new IllegalArgumentException("Secondary amount cannot be negative.");
        }
        if ("payroll".equals(key) && secondaryAmountKes > amountKes) {
            throw new IllegalArgumentException("Deductions cannot exceed gross pay.");
        }

        String prefix = switch (key) {
            case "imprest" -> "IMP-";
            case "psv" -> "PSV-";
            case "invoices" -> "INV-";
            case "payroll" -> "PRL-";
            case "budget" -> "BDG-";
            default -> "FIN-";
        };
        int nextSeq = sequences.computeIfAbsent(key, ignored -> new AtomicInteger(100)).incrementAndGet();
        String id = prefix + nextSeq;
        String effectiveDate = (date == null || date.isBlank()) ? LocalDate.now().toString() : date.trim();
        String effectiveCategory = (category == null || category.isBlank()) ? "General" : category.trim();
        String initialStatus = switch (key) {
            case "budget" -> secondaryAmountKes > amountKes ? "Over Budget" : "On Track";
            default -> "Pending";
        };

        ModuleItem created = new ModuleItem(
                id,
                title.trim(),
                party.trim(),
                effectiveCategory,
                effectiveDate,
                amountKes,
                secondaryAmountKes,
                initialStatus
        );

        List<ModuleItem> items = store.computeIfAbsent(key, ignored -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (items) {
            items.add(0, created);
        }
        return created;
    }

    public Optional<ModuleItem> updateStatus(String module, String id, String nextStatus) {
        String key = normalize(module);
        if (!isSupportedModule(key) || id == null || nextStatus == null || nextStatus.isBlank()) {
            return Optional.empty();
        }
        List<ModuleItem> items = store.get(key);
        if (items == null) {
            return Optional.empty();
        }
        synchronized (items) {
            for (int i = 0; i < items.size(); i++) {
                ModuleItem current = items.get(i);
                if (current.id().equals(id)) {
                    ModuleItem updated = current.withStatus(nextStatus.trim());
                    items.set(i, updated);
                    return Optional.of(updated);
                }
            }
        }
        return Optional.empty();
    }

    private static String normalize(String module) {
        return module == null ? "" : module.trim().toLowerCase(Locale.ROOT);
    }

    private void seedDefaults() {
        store.put("imprest", Collections.synchronizedList(new ArrayList<>(List.of(
                new ModuleItem("IMP-204", "Regional audit travel allowance", "Dr. Peter Kamau", "Field Audit", "2026-04-08", 85_000, 0, "Pending"),
                new ModuleItem("IMP-203", "ICT hardware procurement logistics", "Eng. Jane Mwende", "Operations", "2026-04-06", 42_500, 0, "Approved"),
                new ModuleItem("IMP-202", "Procurement committee workshop", "Mr. David Kimani", "Training", "2026-04-03", 64_000, 0, "Retired")
        ))));
        sequences.put("imprest", new AtomicInteger(204));

        store.put("psv", Collections.synchronizedList(new ArrayList<>(List.of(
                new ModuleItem("PSV-512", "Annual ERP cloud & backup renewal", "Kenya Cloud Systems Ltd", "Infrastructure", "2026-04-08", 480_000, 0, "Pending"),
                new ModuleItem("PSV-511", "Campus generator servicing", "PowerGrid Engineering", "Maintenance", "2026-04-05", 85_000, 0, "Approved"),
                new ModuleItem("PSV-510", "Quarterly stationery & print supply", "Nairobi Office Mart", "Supplies", "2026-04-02", 45_000, 0, "Paid")
        ))));
        sequences.put("psv", new AtomicInteger(512));

        store.put("invoices", Collections.synchronizedList(new ArrayList<>(List.of(
                new ModuleItem("INV-1044", "Enterprise fiber link Q2", "Safaricom Business", "Utilities", "2026-04-15", 135_000, 0, "Pending"),
                new ModuleItem("INV-1043", "Electricity tariff settlement", "Kenya Power", "Utilities", "2026-04-10", 18_500, 0, "Pending"),
                new ModuleItem("INV-1042", "Office supplies batch #4", "Nairobi Office Mart", "Operations", "2026-04-08", 45_000, 0, "Paid")
        ))));
        sequences.put("invoices", new AtomicInteger(1044));

        store.put("payroll", Collections.synchronizedList(new ArrayList<>(List.of(
                new ModuleItem("PRL-401", "April 2026 Executive & HOD Payroll", "Finance & Admin Unit (14 staff)", "Monthly Run", "2026-04-05", 1_450_000, 312_000, "Approved"),
                new ModuleItem("PRL-402", "April 2026 ICT & Technical Payroll", "ICT Department (11 staff)", "Monthly Run", "2026-04-05", 1_120_000, 240_000, "Processed"),
                new ModuleItem("PRL-403", "April 2026 Operations & Support Payroll", "Supply Chain & HR (16 staff)", "Monthly Run", "2026-04-08", 880_000, 175_000, "Pending")
        ))));
        sequences.put("payroll", new AtomicInteger(403));

        store.put("budget", Collections.synchronizedList(new ArrayList<>(List.of(
                new ModuleItem("BDG-01", "Staff Salaries & Allowances", "Finance & HR", "Q2 2026", "2026-04-01", 4_500_000, 3_450_000, "On Track"),
                new ModuleItem("BDG-02", "Operations & Office Supplies", "Supply Chain", "Q2 2026", "2026-04-01", 2_500_000, 1_850_000, "On Track"),
                new ModuleItem("BDG-03", "Utilities & Facilities Maintenance", "Facilities Unit", "Q2 2026", "2026-04-01", 1_500_000, 1_120_000, "On Track"),
                new ModuleItem("BDG-04", "Capital & ICT Modernization", "ICT Department", "Q2 2026", "2026-04-01", 1_500_000, 580_000, "On Track")
        ))));
        sequences.put("budget", new AtomicInteger(4));
    }
}
