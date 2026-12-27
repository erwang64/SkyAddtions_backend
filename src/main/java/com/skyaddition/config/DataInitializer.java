package com.skyaddition.config;

import com.skyaddition.model.*;
import com.skyaddition.repository.AdminUserRepository;
import com.skyaddition.repository.DevUpdateRepository;
import com.skyaddition.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AdminUserRepository adminUserRepository;
    private final ProductRepository productRepository;
    private final DevUpdateRepository devUpdateRepository;
    private final PasswordEncoder passwordEncoder;
    private final String defaultUsername;
    private final String defaultPassword;
    private final boolean seedDemoData;

    public DataInitializer(
            AdminUserRepository adminUserRepository,
            ProductRepository productRepository,
            DevUpdateRepository devUpdateRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.username}") String defaultUsername,
            @Value("${app.admin.password}") String defaultPassword,
            @Value("${app.seed-demo-data:false}") boolean seedDemoData
    ) {
        this.adminUserRepository = adminUserRepository;
        this.productRepository = productRepository;
        this.devUpdateRepository = devUpdateRepository;
        this.passwordEncoder = passwordEncoder;
        this.defaultUsername = defaultUsername;
        this.defaultPassword = defaultPassword;
        this.seedDemoData = seedDemoData;
    }

    @Override
    public void run(String... args) {
        if (adminUserRepository.count() == 0) {
            AdminUser admin = new AdminUser(defaultUsername, passwordEncoder.encode(defaultPassword));
            adminUserRepository.save(admin);
            log.info("Initial admin account created: username='{}'", defaultUsername);
        }

        if (seedDemoData && productRepository.count() == 0 && devUpdateRepository.count() == 0) {
            seedShowcaseDemoData();
        }
    }

    private void seedShowcaseDemoData() {
        Product lfbz = new Product();
        lfbz.setSlug("lfbz-biarritz-pays-basque");
        lfbz.setIcao("LFBZ");
        lfbz.setTitle("Biarritz Pays Basque Airport");
        lfbz.setRegion("France · Basque Country");
        lfbz.setCoordinates("43°28'06\"N 001°31'52\"W");
        lfbz.setSimulator("MSFS 2024");
        lfbz.setVersion("v1.0.0");
        lfbz.setPrice(new BigDecimal("14.90"));
        lfbz.setFreeware(false);
        lfbz.setStatus(ProductStatus.RELEASED);
        lfbz.setFeatured(true);
        lfbz.setReleaseDate(LocalDate.now().minusDays(18));
        lfbz.setShortDescription("High-fidelity rendition of Biarritz Pays Basque Airport, crafted natively for the Microsoft Flight Simulator 2024 terrain and lighting engine.");
        lfbz.setDescription("""
                Nestled between the Atlantic coast and the Pyrenees foothills, Biarritz Pays Basque Airport (LFBZ) offers rewarding coastal approaches onto Runway 09/27.

                Built from the ground up with the native Microsoft Flight Simulator 2024 SDK, this scenery features calibrated 4K PBR materials based on on-site photography, hand-weathered apron markings, a detailed main terminal interior designed for smooth performance, and a custom GSX Pro profile.
                """.trim());
        lfbz.setFeatures(List.of(
                "Native MSFS 2024 SDK build & optimized LOD hierarchy",
                "High-precision 4K PBR textures and custom ground markings",
                "Detailed passenger terminal interior and business aviation apron",
                "Realistic night lighting tuned for the MSFS 2024 optical model",
                "Official custom GSX Pro profile included"
        ));
        lfbz.setStoreLinks(List.of(
                new StoreLink("SimMarket", "https://secure.simmarket.com", "€14.90"),
                new StoreLink("Contrail", "https://contrail.shop", "€14.90")
        ));
        Product savedLfbz = productRepository.save(lfbz);

        Product lfbp = new Product();
        lfbp.setSlug("lfbp-pau-pyrenees");
        lfbp.setIcao("LFBP");
        lfbp.setTitle("Pau Pyrénées Airport");
        lfbp.setRegion("France · Béarn");
        lfbp.setCoordinates("43°22'48\"N 000°25'07\"W");
        lfbp.setSimulator("MSFS 2024");
        lfbp.setVersion("WIP");
        lfbp.setFreeware(false);
        lfbp.setStatus(ProductStatus.IN_DEVELOPMENT);
        lfbp.setFeatured(false);
        lfbp.setShortDescription("Signature timber-frame passenger terminal and 5th RHC helicopter facilities currently in native MSFS 2024 development.");
        lfbp.setDescription("""
                Facing the Pyrenees mountain range, Pau Pyrénées (LFBP) combines modern glass-and-timber terminal architecture with extensive civil and rotary-wing aprons.

                Currently in PBR texturing and southern hangar integration. Follow our Dev Updates for regular work-in-progress previews.
                """.trim());
        lfbp.setFeatures(List.of(
                "Accurate passenger terminal and glass boarding bridges",
                "5th RHC rotary-wing sector and dedicated helipads",
                "Refined terrain elevation profile around Runway 31 threshold"
        ));
        Product savedLfbp = productRepository.save(lfbp);

        DevUpdate update1 = new DevUpdate();
        update1.setSlug("dev-update-01-lfbp-ground-poly-terminal");
        update1.setTag("DEV UPDATE #01");
        update1.setTitle("LFBP Pau Pyrénées — Main Terminal & Runway 13/31 Ground Work");
        update1.setSummary("Progress report on the signature timber-and-steel terminal roof, civil apron surfaces, and native MSFS 2024 ground materials.");
        update1.setContent("""
                Development on LFBP Pau Pyrénées is moving forward steadily. Over the past few weeks, work has focused on the main terminal's curved timber-and-steel structure alongside a complete pass over the Alpha and Bravo apron concrete layers.

                Leveraging the native MSFS 2024 surface shaders allows subtle wet-surface reflections and rubber touchdown wear along Runway 13/31 while keeping VRAM usage lean.

                Next milestones include the northeastern hangars, approach lighting calibration, and performance testing across hardware tiers. You can edit or delete this sample post anytime from the Studio Admin dashboard.
                """.trim());
        update1.setRelatedIcao("LFBP");
        update1.setRelatedProductId(savedLfbp.getId());
        update1.setPublished(true);
        update1.setPublishedAt(Instant.now().minus(2, ChronoUnit.DAYS));
        devUpdateRepository.save(update1);

        DevUpdate update0 = new DevUpdate();
        update0.setSlug("welcome-to-skyaddition-msfs2024");
        update0.setTag("STUDIO");
        update0.setTitle("Introducing SkyAddition for Microsoft Flight Simulator 2024");
        update0.setSummary("A look at our philosophy: authentic, carefully optimized airport sceneries built natively for MSFS 2024.");
        update0.setContent("""
                Welcome to the official SkyAddition website.

                This hub brings together all of our creations for Microsoft Flight Simulator 2024, detailed scenery overviews, external store links, and development logs (Dev Updates).

                Every project follows a clear philosophy: accurate architecture, believable atmosphere day and night, and smooth performance all the way down to touchdown.
                """.trim());
        update0.setRelatedIcao("LFBZ");
        update0.setRelatedProductId(savedLfbz.getId());
        update0.setPublished(true);
        update0.setPublishedAt(Instant.now().minus(14, ChronoUnit.DAYS));
        devUpdateRepository.save(update0);

        log.info("SkyAddition sample showcase data initialized (editable from /admin).");
    }
}
