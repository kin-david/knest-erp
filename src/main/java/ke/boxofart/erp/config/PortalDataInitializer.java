package ke.boxofart.erp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import ke.boxofart.erp.entity.PortalAdminUser;
import ke.boxofart.erp.entity.PortalContent;
import ke.boxofart.erp.repository.PortalAdminUserRepository;
import ke.boxofart.erp.repository.PortalContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Configuration
public class PortalDataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(PortalDataInitializer.class);

    private final PortalAdminUserRepository adminRepository;
    private final PortalContentRepository contentRepository;
    private final ObjectMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final String initialAdminPassword;

    public PortalDataInitializer(PortalAdminUserRepository adminRepository,
                                 PortalContentRepository contentRepository,
                                 ObjectMapper mapper,
                                 PasswordEncoder passwordEncoder,
                                 @Value("${BOX_OF_ART_PORTAL_ADMIN_INITIAL_PASSWORD:}") String initialAdminPassword) {
        this.adminRepository = adminRepository;
        this.contentRepository = contentRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.initialAdminPassword = initialAdminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initAdmins();
        initContent();
    }

    private void initAdmins() {
        String pwd = initialAdminPassword != null && !initialAdminPassword.isBlank()
                ? initialAdminPassword : "ChangeMe@2026";
        createAdmin("marketing", "Marketing Team", "marketing@boxofart.example.com", "ROLE_MARKETING", true, pwd);
        ensureCeoAdmin("CEO", "CEO's Office", "ceo@boxofart.example.com", "DAVID5969!");
        createAdmin("viewer", "Operations Viewer", "viewer@boxofart.example.com", "ROLE_VIEWER", false, pwd);
        createAdmin("developer", "Lead Developer", "developer@boxofart.example.com", "ROLE_DEVELOPER", false, pwd);
    }

    private void createAdmin(String username, String name, String email, String role, boolean canReply, String password) {
        if (adminRepository.findByUsernameIgnoreCase(username).isEmpty()) {
            adminRepository.save(new PortalAdminUser(username, passwordEncoder.encode(password), name, email, role, canReply));
            log.info("Provisioned portal admin '{}' with role {}", username, role);
        }
    }

    private void ensureCeoAdmin(String username, String name, String email, String password) {
        PortalAdminUser admin = adminRepository.findByUsernameIgnoreCase(username)
                .or(() -> adminRepository.findByUsernameIgnoreCase("ceo"))
                .orElseGet(() -> new PortalAdminUser(username, passwordEncoder.encode(password), name, email, "ROLE_CEO", true));
        admin.setUsername(username);
        admin.setFullName(name);
        admin.setEmail(email);
        admin.setRole("ROLE_CEO");
        admin.setCanReply(true);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setActive(true);
        adminRepository.save(admin);
        log.info("Ensured CEO portal admin '{}' is configured", username);
    }

    private void initContent() {
        // Brands - public website uses these records directly; admin edits publish immediately.
        saveIfMissing("BRAND", "aura-craft", Map.of(
                "id", "aura-craft", "name", "Aura Craft",
                "tagline", "Artisanal Lighting & Sculptural Objects",
                "websiteUrl", "https://auracraft.example.com",
                "status", "Verified Ecosystem Partner", "avatarText", "AC",
                "bannerImg", "https://images.unsplash.com/photo-1513519245088-0e12902e5a38?auto=format&fit=crop&w=700&q=80",
                "description", "Bespoke studio creating handcrafted architectural lamps, terrazzo homeware, and tactile ceramics. Full-stack platform and inventory sync engineered by Box of Art.",
                "techStack", List.of("Spring Boot", "MySQL", "Vue Storefront", "Stripe API")));
        saveIfMissing("BRAND", "nexora-tech", Map.of(
                "id", "nexora-tech", "name", "Nexora Tech",
                "tagline", "Industrial IoT & Ambient Creative Hardware",
                "websiteUrl", "https://nexoratech.example.com",
                "status", "Enterprise Client", "avatarText", "NX",
                "bannerImg", "https://images.unsplash.com/photo-1518770660439-4636190af475?auto=format&fit=crop&w=700&q=80",
                "description", "Hardware manufacturer developing minimalist ambient lighting, smart desktop dials, and wireless telemetry sensors. Powered by Box of Art custom cloud architecture.",
                "techStack", List.of("Java 21", "Spring Cloud", "MQTT", "React Web")));
        saveIfMissing("BRAND", "vanguard-audio", Map.of(
                "id", "vanguard-audio", "name", "Vanguard Audio",
                "tagline", "Precision Acoustic Monitors & Audio Interfaces",
                "websiteUrl", "https://vanguardaudio.example.com",
                "status", "Ecosystem Partner", "avatarText", "VA",
                "bannerImg", "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=700&q=80",
                "description", "Audiophile-grade studio headphones, open-back drivers, and desktop DAC units. System design, brand identity, and worldwide web store developed by Box of Art.",
                "techStack", List.of("Spring Data JPA", "MySQL", "Shopify Headless", "Tailwind")));
        saveIfMissing("BRAND", "velvet-stone", Map.of(
                "id", "velvet-stone", "name", "Velvet & Stone",
                "tagline", "Luxury Sustainable Outerwear & Accessories",
                "websiteUrl", "https://velvetandstone.example.com",
                "status", "Ecosystem Partner", "avatarText", "VS",
                "bannerImg", "https://images.unsplash.com/photo-1490481651871-ab68de25d43d?auto=format&fit=crop&w=700&q=80",
                "description", "Sustainable luxury apparel crafted from recycled wool and organic hemp. End-to-end digital branding, photo direction, and headless e-commerce built by Box of Art.",
                "techStack", List.of("Spring Security", "MySQL", "Next.js", "Algolia Search")));
        saveIfMissing("BRAND", "box-of-art-originals", Map.of(
                "id", "box-of-art-originals", "name", "Box of Art Originals",
                "tagline", "In-House Editions, Developer Merch & Tools",
                "websiteUrl", "#shop", "status", "First-Party In-House", "avatarText", "BOA",
                "bannerImg", "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?auto=format&fit=crop&w=700&q=80",
                "description", "Proprietary toolkits, architectural notebooks, custom mechanical keyboard keycaps, and limited-edition design objects created directly by our internal studio.",
                "techStack", List.of("Spring Boot", "MySQL", "Vanilla JS", "Stripe")));

        // Shop products
        saveProduct(1, "Aura Craft", "Alabaster Eclipse Table Lamp", "Art & Design Goods", 245.00,
                "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=600&q=80",
                "Solid Spanish alabaster sphere with brass dimmer ring. Emits a soft warm glow resembling a lunar eclipse.",
                "https://auracraft.example.com/products/eclipse-lamp");
        saveProduct(2, "Aura Craft", "Terrazzo Geometric Vessel 03", "Art & Design Goods", 85.00,
                "https://images.unsplash.com/photo-1578749556568-bc2c40e68b61?auto=format&fit=crop&w=600&q=80",
                "Cast mineral terrazzo vessel suitable as an architectural vase or desk centerpiece. Hand-sealed satin finish.",
                "https://auracraft.example.com/products/terrazzo-vessel");
        saveProduct(3, "Nexora Tech", "Dial-1 Haptic Creative Controller", "Hardware & Tech", 189.00,
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=600&q=80",
                "Machined aluminum rotary dial with customizable magnetic tactile notches. Integrates directly with Box of Art Suite.",
                "https://nexoratech.example.com/dial-1");
        saveProduct(4, "Nexora Tech", "PulseDesk Telemetry Bar", "Hardware & Tech", 120.00,
                "https://images.unsplash.com/photo-1526738549149-8e07eca6c147?auto=format&fit=crop&w=600&q=80",
                "Low-profile e-ink and micro-LED ambient desk monitor displaying server status, commit pipelines, and daily analytics.",
                "https://nexoratech.example.com/pulsedesk");
        saveProduct(5, "Vanguard Audio", "Ref-90 Open-Back Reference Headphones", "Audio Equipment", 380.00,
                "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=600&q=80",
                "Beryllium planar magnetic drivers delivering ultra-linear frequency response for mixing engineers and discerning audiophiles.",
                "https://vanguardaudio.example.com/ref-90");
        saveProduct(6, "Vanguard Audio", "Acoustic Stage Wood Desktop DAC", "Audio Equipment", 260.00,
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=600&q=80",
                "32-bit/768kHz high-resolution DAC cased in solid walnut hardwood. Dual balanced output channels.",
                "https://vanguardaudio.example.com/stage-dac");
        saveProduct(7, "Velvet & Stone", "Organic Wool Studio Overshirt", "Apparel & Lifestyle", 195.00,
                "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?auto=format&fit=crop&w=600&q=80",
                "Heavyweight undyed recycled wool overshirt with structured silhouette, reinforced elbows, and horn buttons.",
                "https://velvetandstone.example.com/overshirt");
        saveProduct(8, "Velvet & Stone", "Waxed Canvas Field Tote", "Apparel & Lifestyle", 140.00,
                "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=600&q=80",
                "Weather-resistant 18oz Scottish waxed canvas with vegetable-tanned bridle leather handles and brass rivets.",
                "https://velvetandstone.example.com/field-tote");
        saveProduct(9, "Box of Art Originals", "Box of Art Studio Edition License (Perpetual)", "Software & Licenses", 99.00,
                "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?auto=format&fit=crop&w=600&q=80",
                "Perpetual offline license for the Box of Art desktop creative suite. Includes priority cloud sync and 1 year of engine updates.",
                "#downloads");
        saveProduct(10, "Box of Art Originals", "Architectural Grid Heavy Sketchbook", "Art & Design Goods", 38.00,
                "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&w=600&q=80",
                "Lay-flat Swiss binding, 180gsm fountain-pen friendly cotton paper with subtle isometric and dot-matrix guidelines.",
                "#shop");

        // Applications and downloads
        saveIfMissing("APPLICATION", "box-of-art", Map.of(
                "id", "box-of-art", "name", "Box of Art Suite", "version", "v3.2.0",
                "tagline", "Creative Studio, Digital Asset Hub & Brand Sync", "isFlagship", true,
                "platforms", List.of("Windows x64", "macOS Universal", "Linux .AppImage", "Web App"),
                "description", "Our premier flagship application engineered for digital designers, full-stack engineers, and brand strategists.",
                "features", List.of("Real-time visual asset pipeline & export automation",
                        "Direct API synchronization with client web stores",
                        "Integrated token manager for typography, palettes & components",
                        "Local-first architecture with optional encrypted cloud backup")));
        saveIfMissing("APPLICATION", "brandsync-engine", Map.of(
                "id", "brandsync-engine", "name", "BrandSync Commerce Engine", "version", "v2.1.4",
                "tagline", "Omnichannel Catalog & Inventory Synchronization", "isFlagship", false,
                "platforms", List.of("Windows Service", "Linux Daemon", "Docker Container"),
                "description", "Automated middleware connecting client inventory databases with multiple sales channels and POS devices.",
                "features", List.of("Bi-directional stock reconciliation", "Webhook-driven order event streaming",
                        "Automated price consistency checks", "Native Java Spring Boot microservice runtime")));
        saveIfMissing("APPLICATION", "artisan-pos", Map.of(
                "id", "artisan-pos", "name", "Artisan POS & Checkout", "version", "v1.8.2",
                "tagline", "Physical Retail Point of Sale for Brand Showrooms", "isFlagship", false,
                "platforms", List.of("iPad / Android Tablet", "Windows POS", "Web Browser"),
                "description", "Minimalist, touch-first POS software engineered for modern retail popups and brand flagship stores.",
                "features", List.of("Offline-ready sales processing", "Integrated contactless payment processing",
                        "Instant digital receipt dispatch", "Live omnichannel inventory adjustments")));
        saveIfMissing("APPLICATION", "creativedesk-companion", Map.of(
                "id", "creativedesk-companion", "name", "CreativeDesk Companion", "version", "v2.0.1",
                "tagline", "Client Account Management & Analytics Hub", "isFlagship", false,
                "platforms", List.of("iOS", "Android", "Web Portal"),
                "description", "The mobile portal where clients track sprints, review campaigns, approve designs, and request support.",
                "features", List.of("Live sprint progress & milestone trackers", "Interactive design approval canvas",
                        "Campaign ROAS and conversion metrics", "Direct communication channel with account leads")));

        // Services
        saveIfMissing("SERVICE", "marketing", Map.of("id", "marketing", "title", "Digital Marketing",
                "description", "High-converting growth campaigns, SEO, paid media strategy, and social audience scaling."));
        saveIfMissing("SERVICE", "development", Map.of("id", "development", "title", "Development",
                "description", "Full-stack websites, high-performance Java & Spring Boot architectures, custom MySQL databases, and native software."));
        saveIfMissing("SERVICE", "design", Map.of("id", "design", "title", "Graphic Design",
                "description", "Iconic logos, complete brand guidelines, luxury packaging, UI/UX systems, and high-fidelity promotional media."));
        saveIfMissing("SERVICE", "account", Map.of("id", "account", "title", "Account Management",
                "description", "Continuous technical oversight, server health management, catalog synchronization, security patches, and growth reviews."));

        // About and contact details
        saveIfMissing("ABOUT", "main", Map.of(
                "title", "About BOX OF ART",
                "body", "BOX OF ART combines a creative agency, brand showcase, marketplace and software ecosystem. The Box represents structure, high-performance Java code and operational precision. The Art represents soul, daring aesthetic design, storytelling and magnetic digital experiences."));
        saveIfMissing("CONTACT", "main", Map.of(
                "company", "BOX OF ART", "tagline", "Create. Market. Grow.",
                "description", "Reach our team through the official channels configured in the admin workspace.",
                "email", "", "phone", "", "location", "", "socials", List.of()));
    }

    private void saveProduct(int id, String brand, String title, String category, double price,
                             String image, String description, String websiteUrl) {
        saveIfMissing("PRODUCT", String.valueOf(id), Map.of(
                "id", id, "brand", brand, "title", title, "category", category,
                "price", price, "image", image, "description", description, "websiteUrl", websiteUrl));
    }
    private void saveIfMissing(String kind, String key, Object payload) {
        if (contentRepository.findByContentKindAndContentKey(kind, key).isPresent()) return;
        try {
            contentRepository.save(new PortalContent(kind, key, mapper.writeValueAsString(payload)));
        } catch (Exception e) {
            log.warn("Could not seed {} content '{}': {}", kind, key, e.getMessage());
        }
    }
}
