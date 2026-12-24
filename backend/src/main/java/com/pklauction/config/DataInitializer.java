package com.pklauction.config;

import com.pklauction.domain.*;
import com.pklauction.dto.AuctionDtos;
import com.pklauction.repository.*;
import com.pklauction.service.AuctionService;
import com.pklauction.service.MlClientService;
import com.pklauction.service.RatingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Seeds idempotent roles, the 12 PKL franchises, demo credentials,
 * the curated 24-player PKL catalog (matching ml-service/data/pkl_players_curated.csv),
 * and one ready-to-launch live demo auction.
 */
@Component
@Order(10)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final boolean seedEnabled;
    private final RoleRepository roleRepo;
    private final UserRepository userRepo;
    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;
    private final PlayerStatisticsRepository statsRepo;
    private final AuctionRepository auctionRepo;
    private final PasswordEncoder passwordEncoder;
    private final RatingService ratingService;
    private final MlClientService mlClientService;
    private final AuctionService auctionService;

    public DataInitializer(
        @Value("${app.seed.enabled:true}") boolean seedEnabled,
        RoleRepository roleRepo,
        UserRepository userRepo,
        TeamRepository teamRepo,
        PlayerRepository playerRepo,
        PlayerStatisticsRepository statsRepo,
        AuctionRepository auctionRepo,
        PasswordEncoder passwordEncoder,
        RatingService ratingService,
        MlClientService mlClientService,
        AuctionService auctionService
    ) {
        this.seedEnabled = seedEnabled;
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.statsRepo = statsRepo;
        this.auctionRepo = auctionRepo;
        this.passwordEncoder = passwordEncoder;
        this.ratingService = ratingService;
        this.mlClientService = mlClientService;
        this.auctionService = auctionService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) return;

        Role adminRole = roleRepo.findByName("ROLE_ADMIN").orElseGet(() -> roleRepo.save(new Role("ROLE_ADMIN")));
        Role ownerRole = roleRepo.findByName("ROLE_TEAM_OWNER").orElseGet(() -> roleRepo.save(new Role("ROLE_TEAM_OWNER")));
        roleRepo.findByName("ROLE_VIEWER").orElseGet(() -> roleRepo.save(new Role("ROLE_VIEWER")));

        ratingService.getOrCreateDefaultConfig();

        if (teamRepo.count() == 0) {
            seedTeams();
        }

        if (!userRepo.existsByEmailIgnoreCase("admin@pklauction.ai")) {
            User admin = new User();
            admin.setFullName("PKL Auction Commissioner");
            admin.setEmail("admin@pklauction.ai");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
            admin.setRoles(Set.of(adminRole));
            userRepo.save(admin);
        }
        if (!userRepo.existsByEmailIgnoreCase("owner@tamilthalaivas.demo")) {
            Team tt = teamRepo.findByShortCodeIgnoreCase("TT").orElse(null);
            User owner = new User();
            owner.setFullName("Tamil Thalaivas Manager");
            owner.setEmail("owner@tamilthalaivas.demo");
            owner.setPasswordHash(passwordEncoder.encode("Owner@123"));
            owner.setTeam(tt);
            owner.setRoles(Set.of(ownerRole));
            userRepo.save(owner);
        }

        if (playerRepo.count() == 0) {
            seedPlayers();
        }

        if (auctionRepo.count() == 0) {
            List<Long> topIds = playerRepo.findAll().stream()
                .map(Player::getId)
                .toList();
            AuctionDtos.AuctionStateDto created = auctionService.createAuction(
                new AuctionDtos.CreateAuctionRequest(
                    "PKL AI Mega Auction — Demo Room",
                    "Season 12 Demo",
                    BigDecimal.valueOf(5.0),
                    45,
                    false,
                    topIds
                )
            );
            auctionService.startAuction(created.id());
            log.info("Seeded live demo auction id={} with {} players", created.id(), topIds.size());
        }
    }

    private void seedTeams() {
        List<Team> teams = List.of(
            new Team("Tamil Thalaivas", "TT", "Chennai Sports Ventures", "Chennai", "#0F2B66", "#F59E0B", bd(350)),
            new Team("Patna Pirates", "PP", "KVS Energy & Sports", "Patna", "#065F46", "#FACC15", bd(360)),
            new Team("Jaipur Pink Panthers", "JPP", "Abhishek Bachchan Sports", "Jaipur", "#BE185D", "#38BDF8", bd(330)),
            new Team("Puneri Paltan", "PUN", "Insurekot Sports", "Pune", "#C2410C", "#FBBF24", bd(310)),
            new Team("U Mumba", "UM", "Unilazer Sports", "Mumbai", "#EA580C", "#111827", bd(340)),
            new Team("Bengaluru Bulls", "BLR", "Kosmik Global Media", "Bengaluru", "#991B1B", "#F59E0B", bd(345)),
            new Team("Bengal Warriorz", "BW", "Capri Global Sports", "Kolkata", "#1D4ED8", "#F97316", bd(365)),
            new Team("Telugu Titans", "TEL", "Veera Sports", "Hyderabad", "#CA8A04", "#111827", bd(380)),
            new Team("Haryana Steelers", "HAR", "JSW Sports", "Panchkula", "#1E40AF", "#EF4444", bd(325)),
            new Team("Gujarat Giants", "GG", "Adani Sportsline", "Ahmedabad", "#EA580C", "#FFFFFF", bd(408)),
            new Team("Dabang Delhi K.C.", "DEL", "DO IT Sports", "New Delhi", "#991B1B", "#2563EB", bd(335)),
            new Team("UP Yoddhas", "UP", "GMR Sports", "Lucknow", "#0369A1", "#EF4444", bd(355))
        );
        teamRepo.saveAll(teams);
    }

    private void seedPlayers() {
        List<SeedPlayer> seeds = List.of(
            new SeedPlayer("pawan-sehrawat", "Pawan Sehrawat", 28, "India", Enums.Position.ALL_ROUNDER, "A", "Telugu Titans",
                142, 1340, 70, 1045, 420, 58, 42, 6, 71.3, 46.0, 9.44, 0.49, 91.0, 30, 172.5, true,
                "https://commons.wikimedia.org/wiki/Special:FilePath/Pawan_Sherawat_with_Arjuna_Award_(cropped).jpg",
                "Wikimedia Commons (Arjuna Award cropped portrait)", Enums.DataSource.OFFICIALLY_SOURCED,
                "Explosive Hi-Flyer jump raiding, multi-point raid threat, clutch captaincy",
                "Injury history requires workload management",
                "Career raid pts (1340/142) & S11 FBM price Rs 1.725 Cr publicly reported; granular splits estimated"),
            new SeedPlayer("sachin-tanwar", "Sachin Tanwar", 25, "India", Enums.Position.RAIDER, "A", "Patna Pirates",
                128, 952, 36, 760, 340, 30, 28, 2, 69.1, 41.5, 7.44, 0.28, 86.5, 30, 215.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Do-or-die raid specialist, high strike composure under pressure",
                "High auction price expectation creates purse concentration risk",
                "S11 top buy Rs 2.15 Cr (Tamil Thalaivas) publicly reported"),
            new SeedPlayer("mohammadreza-shadloui", "Mohammadreza Shadloui Chiyaneh", 24, "Iran", Enums.Position.ALL_ROUNDER, "A", "Puneri Paltan",
                109, 124, 391, 98, 64, 342, 4, 31, 60.5, 64.2, 1.14, 3.59, 93.5, 30, 207.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Elite left-corner ankle hold, rare high-scoring defensive all-rounder",
                "Occasional aggressive dive yields bonus points in late halves",
                "Career 391 tackle pts/109 matches & S11 price Rs 2.07 Cr publicly reported"),
            new SeedPlayer("arjun-deshwal", "Arjun Deshwal", 25, "India", Enums.Position.RAIDER, "A", "Jaipur Pink Panthers",
                132, 1383, 18, 1080, 415, 15, 38, 1, 72.2, 35.0, 10.48, 0.14, 92.5, 30, 130.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Relentless 10+ avg raid pts/match, peak consistency across seasons",
                "Minimal defensive contribution on mat",
                "Career 1383 raid pts/132 matches publicly reported; valuation estimated"),
            new SeedPlayer("pardeep-narwal", "Pardeep Narwal", 27, "India", Enums.Position.RAIDER, "A", "UP Yoddhas",
                190, 1801, 24, 1390, 610, 18, 79, 1, 69.5, 33.0, 9.48, 0.13, 85.0, 30, 70.0, true,
                "https://commons.wikimedia.org/wiki/Special:FilePath/Pardeep_Narwal.png",
                "Wikimedia Commons (File:Pardeep_Narwal.png, PKL 2017)", Enums.DataSource.OFFICIALLY_SOURCED,
                "All-time PKL raid points record holder, signature Dubki & Super Raid volume",
                "Recent seasons show slower foot speed vs younger corners",
                "Career ~1801 raid pts/190 matches & S11 price Rs 70L publicly reported"),
            new SeedPlayer("naveen-kumar", "Naveen Kumar", 24, "India", Enums.Position.RAIDER, "A", "Dabang Delhi K.C.",
                111, 1120, 16, 895, 350, 13, 34, 1, 71.9, 34.0, 10.09, 0.14, 89.5, 30, 125.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Blistering escape speed, consistent Super 10 machine",
                "Injury interruptions in recent campaign; low tackle output",
                "Career ~1120 raid pts/111 matches publicly reported; valuation estimated"),
            new SeedPlayer("fazel-atrachali", "Fazel Atrachali", 32, "Iran", Enums.Position.DEFENDER, "A", "Gujarat Giants",
                207, 18, 597, 14, 18, 518, 0, 46, 43.8, 63.8, 0.09, 2.88, 91.5, 30, 50.0, false,
                null, "Group photo exists on Wikimedia Commons; no verified individual portrait assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "All-time PKL tackle points leader, unmatched defensive leadership & High-5 IQ",
                "Age 32 places him in late-career horizon for multi-year rebuilds",
                "Career 597 tackle pts/207 matches publicly reported"),
            new SeedPlayer("guman-singh", "Guman Singh", 25, "India", Enums.Position.RAIDER, "A", "U Mumba",
                88, 610, 14, 485, 220, 11, 19, 0, 68.8, 32.0, 6.93, 0.16, 81.0, 30, 197.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Left-side hand-touch reach, agile turning radius",
                "Can drift into empty-raid stretches against disciplined covers",
                "S11 auction price Rs 1.97 Cr (Gujarat Giants) publicly reported"),
            new SeedPlayer("bharat-hooda", "Bharat Hooda", 24, "India", Enums.Position.ALL_ROUNDER, "A", "Bengaluru Bulls",
                76, 568, 48, 448, 205, 39, 17, 3, 68.6, 44.0, 7.47, 0.63, 80.0, 30, 130.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Long frame ideal for bonus lines and tall-reach running hand touches",
                "Form volatility across consecutive matches",
                "S11 auction price Rs 1.30 Cr (UP Yoddhas) publicly reported"),
            new SeedPlayer("maninder-singh", "Maninder Singh", 34, "India", Enums.Position.RAIDER, "A", "Bengal Warriorz",
                152, 1485, 15, 1165, 480, 12, 48, 1, 70.8, 30.0, 9.77, 0.10, 87.5, 30, 115.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Physical power raider breaking chains with sheer upper-body momentum",
                "Age 34 reduces long-term auction horizon; low tackle volume",
                "S11 FBM price Rs 1.15 Cr (Bengal Warriorz) publicly reported"),
            new SeedPlayer("ajinkya-pawar", "Ajinkya Ashok Pawar", 28, "India", Enums.Position.RAIDER, "B", "Tamil Thalaivas",
                94, 540, 28, 430, 210, 22, 15, 1, 67.2, 39.0, 5.74, 0.30, 78.0, 20, 110.75, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Quick secondary raider who thrives in high-tempo counter raids",
                "Less effective as sole marquee lead raider against 7-man defenses",
                "S11 auction price Rs 1.1075 Cr (Bengaluru Bulls) publicly reported"),
            new SeedPlayer("sunil-kumar", "Sunil Kumar", 27, "India", Enums.Position.DEFENDER, "A", "Jaipur Pink Panthers",
                148, 12, 382, 9, 14, 335, 0, 22, 39.1, 59.4, 0.08, 2.58, 86.0, 30, 101.5, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Championship-winning right cover captain, disciplined dash timing",
                "Low offensive contribution; depends on corner synergy",
                "S11 auction price Rs 1.015 Cr (U Mumba) publicly reported"),
            new SeedPlayer("manjeet-dahiya", "Manjeet Dahiya", 26, "India", Enums.Position.RAIDER, "B", "Patna Pirates",
                105, 645, 42, 515, 248, 34, 21, 2, 67.5, 41.0, 6.14, 0.40, 77.5, 20, 80.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Versatile supporting raider who chips in with thigh-hold tackles",
                "Inconsistent finishing in crunch playoffs",
                "S11 auction price Rs 80L (U Mumba) publicly reported"),
            new SeedPlayer("krishan-dhull", "Krishan Dhull", 23, "India", Enums.Position.DEFENDER, "B", "Patna Pirates",
                64, 8, 210, 6, 9, 182, 0, 18, 40.0, 61.2, 0.13, 3.28, 84.0, 20, 70.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "High-ceiling young right corner with strong ankle-hold timing",
                "Still developing composure in close final-minute situations",
                "S11 auction price Rs 70L (Telugu Titans) publicly reported"),
            new SeedPlayer("ajith-v-kumar", "Ajith V Kumar", 25, "India", Enums.Position.RAIDER, "C", "Jaipur Pink Panthers",
                72, 412, 15, 328, 170, 12, 12, 1, 65.9, 34.5, 5.72, 0.21, 75.0, 13, 66.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Explosive low center-of-gravity runner, smart value pick",
                "Smaller frame challenged by top-tier physical dashes",
                "S11 Cat C top buy Rs 66L (Puneri Paltan) publicly reported"),
            new SeedPlayer("jai-bhagwan", "Jai Bhagwan", 23, "India", Enums.Position.RAIDER, "C", "U Mumba",
                48, 218, 19, 174, 98, 15, 7, 1, 64.0, 38.0, 4.54, 0.40, 71.0, 13, 63.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Energetic young prospect with upside in rotational raiding units",
                "Needs higher strike rate consistency against elite corners",
                "S11 auction price Rs 63L (Bengaluru Bulls) publicly reported"),
            new SeedPlayer("gurdeep-sangwan", "Gurdeep Sangwan", 23, "India", Enums.Position.ALL_ROUNDER, "B", "UP Yoddhas",
                54, 48, 142, 38, 32, 120, 2, 11, 54.3, 57.8, 0.89, 2.63, 76.5, 20, 59.0, true,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.OFFICIALLY_SOURCED,
                "Physical defensive all-rounder capable of surprise do-or-die raids",
                "Still building experience as a full-time starter",
                "S11 auction price Rs 59L (Patna Pirates) publicly reported"),
            new SeedPlayer("aslam-inamdar", "Aslam Inamdar", 24, "India", Enums.Position.ALL_ROUNDER, "A", "Puneri Paltan",
                84, 598, 74, 475, 208, 60, 18, 5, 69.5, 50.0, 7.12, 0.88, 88.0, 30, 110.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Complete two-way captain, calm tempo controller in finals",
                "Moderate raw volume compared to pure lead raiders",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("mohit-goyat", "Mohit Goyat", 22, "India", Enums.Position.ALL_ROUNDER, "A", "Puneri Paltan",
                78, 512, 68, 412, 185, 54, 14, 4, 69.0, 48.5, 6.56, 0.87, 84.5, 30, 98.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Fearless young all-rounder comfortable in crunch defensive chains",
                "Needs greater consistency on lead-raid days",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("ashu-malik", "Ashu Malik", 22, "India", Enums.Position.RAIDER, "A", "Dabang Delhi K.C.",
                74, 615, 32, 492, 202, 25, 19, 2, 70.9, 40.0, 8.31, 0.43, 87.0, 30, 118.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Sharp bonus pickup, rising lead raider with prime age curve",
                "Smaller career sample size compared to veterans",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("sagar-rathee", "Sagar Rathee", 24, "India", Enums.Position.DEFENDER, "A", "Tamil Thalaivas",
                68, 6, 238, 4, 8, 205, 0, 19, 33.3, 62.4, 0.09, 3.50, 86.0, 30, 92.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Premier young right corner with exceptional tackle avg per match",
                "Pure specialist with negligible raiding output",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("ankush-rathee", "Ankush Rathee", 22, "India", Enums.Position.DEFENDER, "B", "Jaipur Pink Panthers",
                56, 4, 192, 3, 6, 166, 0, 14, 33.3, 61.8, 0.07, 3.43, 83.0, 20, 76.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Tenacious left corner with rapid multi-season growth trajectory",
                "Occasionally concedes early advance tackle points",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("sumit-sangwan", "Sumit Sangwan", 25, "India", Enums.Position.DEFENDER, "A", "UP Yoddhas",
                98, 9, 312, 7, 11, 270, 0, 24, 38.9, 60.5, 0.09, 3.18, 84.5, 30, 85.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "Durable left corner offering consistent 3+ tackle pts/match output",
                "Can be targeted by rapid dubki specialists on high lines",
                "Estimated/illustrative demonstration statistics"),
            new SeedPlayer("rahul-sethpal", "Rahul Sethpal", 25, "India", Enums.Position.DEFENDER, "B", "Haryana Steelers",
                66, 5, 214, 4, 7, 185, 0, 16, 36.4, 60.9, 0.08, 3.24, 82.5, 20, 72.0, false,
                null, "No verified individual free-license portrait URL assigned", Enums.DataSource.DEMONSTRATION_DATA,
                "High super-tackle instinct and calm corner awareness",
                "Limited raiding versatility",
                "Estimated/illustrative demonstration statistics")
        );

        for (SeedPlayer sp : seeds) {
            Player p = new Player();
            p.setPlayerKey(sp.key);
            p.setPlayerName(sp.name);
            p.setAge(sp.age);
            p.setNationality(sp.nationality);
            p.setPosition(sp.pos);
            p.setCategory(sp.category);
            p.setPreviousTeam(sp.prevTeam);
            p.setBasePrice(bd(sp.basePrice));
            p.setHistoricalAuctionPrice(bd(sp.histPrice));
            p.setHasVerifiedAuctionPrice(sp.verifiedPrice);
            p.setProfileImageUrl(sp.imgUrl);
            p.setImageSourceNote(sp.imgNote);
            p.setDataSource(sp.source);
            p.setStrengths(sp.strengths);
            p.setWeaknesses(sp.weaknesses);
            p.setNotes(sp.notes);
            p.setStatus(Enums.PlayerStatus.AVAILABLE);
            p = playerRepo.save(p);

            PlayerStatistics s = new PlayerStatistics();
            s.setPlayer(p);
            s.setSeason("Season 11");
            s.setMatchesPlayed(sp.matches);
            s.setTotalRaidPoints(sp.raidPts);
            s.setTotalTacklePoints(sp.tacklePts);
            s.setSuccessfulRaids(sp.succRaids);
            s.setUnsuccessfulRaids(sp.unsuccRaids);
            s.setSuccessfulTackles(sp.succTackles);
            s.setSuperRaids(sp.superRaids);
            s.setSuperTackles(sp.superTackles);
            s.setRaidSuccessRate(bd(sp.raidSr));
            s.setTackleSuccessRate(bd(sp.tackleSr));
            s.setAverageRaidPoints(bd(sp.avgRaid));
            s.setAverageTacklePoints(bd(sp.avgTackle));
            s.setConsistencyInput(bd(sp.consistency));
            s.setDataSource(sp.source);
            s = statsRepo.save(s);

            PlayerRating r = ratingService.calculateAndSave(p, s);
            mlClientService.refreshAndSavePrediction(p, s, r);
        }
        log.info("Seeded {} PKL players with calculated ratings and initial predictions", seeds.size());
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    private record SeedPlayer(
        String key, String name, int age, String nationality, Enums.Position pos, String category, String prevTeam,
        int matches, int raidPts, int tacklePts, int succRaids, int unsuccRaids, int succTackles,
        int superRaids, int superTackles, double raidSr, double tackleSr, double avgRaid, double avgTackle,
        double consistency, double basePrice, double histPrice, boolean verifiedPrice,
        String imgUrl, String imgNote, Enums.DataSource source, String strengths, String weaknesses, String notes
    ) {}
}

