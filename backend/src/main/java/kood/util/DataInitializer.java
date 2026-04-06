package kood.util;

import java.time.Instant;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import kood.eshop.product.entity.Dimensions;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.entity.ProductType;
import kood.eshop.product.entity.Weight;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.eshop.review.entity.Review;
import kood.eshop.review.repository.ReviewRepository;
import kood.security.auth.entity.UserInfo;
import kood.eshop.orders.entity.ShippingAddress;

import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import org.springframework.security.crypto.password.PasswordEncoder;
import kood.security.util.enums.TwoFactorStatus;

@Component
public class DataInitializer {

        private static final int MIN_OUT_OF_STOCK_PRODUCTS = 4;
        private static final int MAX_OUT_OF_STOCK_PRODUCTS = 7;

        private final Random seedRandom = new Random();

        @Autowired
        private ProductCategoryRepository categoryRepository;

        @Autowired
        private ProductTypeRepository typeRepository;

        @Autowired
        private ProductBrandRepository brandRepository;

        @Autowired
        private ProductRepository productRepository;

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private PasswordEncoder passwordEncoder;

        @Autowired
        private EmailHashService emailHashService;

        @Autowired
        private ReviewRepository reviewRepository;

        @PostConstruct
        public void initialize() {
                seedUsers();
                // Only seed if database is empty
                if (categoryRepository.count() == 0 && typeRepository.count() == 0 &&
                                brandRepository.count() == 0 && productRepository.count() == 0) {

                        System.out.println("🏕️ Seeding database with camping/outdoors shop data...");

                        // ============ CATEGORIES (7 categories) ============
                        ProductCategory tentsShelters = categoryRepository
                                        .save(new ProductCategory("Tents & Shelters", "tents-shelters", Instant.now()));
                        ProductCategory sleepingGear = categoryRepository
                                        .save(new ProductCategory("Sleeping Gear", "sleeping-gear", Instant.now()));
                        ProductCategory backpacksBags = categoryRepository
                                        .save(new ProductCategory("Backpacks & Bags", "backpacks-bags", Instant.now()));
                        ProductCategory outdoorClothing = categoryRepository
                                        .save(new ProductCategory("Outdoor Clothing", "outdoor-clothing",
                                                        Instant.now()));
                        ProductCategory footwear = categoryRepository
                                        .save(new ProductCategory("Footwear", "footwear", Instant.now()));
                        ProductCategory campKitchen = categoryRepository
                                        .save(new ProductCategory("Camp Kitchen", "camp-kitchen", Instant.now()));
                        ProductCategory gearAccessories = categoryRepository
                                        .save(new ProductCategory("Gear & Accessories", "gear-accessories",
                                                        Instant.now()));
                        System.out.println("   ✓ 7 Categories created");

                        // ============ PRODUCT TYPES ============
                        // Tents & Shelters types
                        ProductType backpackingTent = typeRepository
                                        .save(new ProductType("Backpacking Tent", Instant.now()));
                        ProductType familyTent = typeRepository.save(new ProductType("Family Tent", Instant.now()));
                        ProductType hammock = typeRepository.save(new ProductType("Hammock", Instant.now()));
                        ProductType tarp = typeRepository.save(new ProductType("Tarp", Instant.now()));

                        // Sleeping Gear types
                        ProductType sleepingBag = typeRepository.save(new ProductType("Sleeping Bag", Instant.now()));
                        ProductType sleepingPad = typeRepository.save(new ProductType("Sleeping Pad", Instant.now()));
                        ProductType campPillow = typeRepository.save(new ProductType("Camp Pillow", Instant.now()));

                        // Backpacks & Bags types
                        ProductType hikingPack = typeRepository.save(new ProductType("Hiking Pack", Instant.now()));
                        ProductType daypack = typeRepository.save(new ProductType("Daypack", Instant.now()));
                        ProductType duffelBag = typeRepository.save(new ProductType("Duffel Bag", Instant.now()));

                        // Outdoor Clothing types
                        ProductType jacket = typeRepository.save(new ProductType("Jacket", Instant.now()));
                        ProductType pants = typeRepository.save(new ProductType("Pants", Instant.now()));
                        ProductType baseLayer = typeRepository.save(new ProductType("Base Layer", Instant.now()));
                        ProductType rainGear = typeRepository.save(new ProductType("Rain Gear", Instant.now()));
                        ProductType insulation = typeRepository.save(new ProductType("Insulation", Instant.now()));

                        // Footwear types
                        ProductType hikingBoots = typeRepository.save(new ProductType("Hiking Boots", Instant.now()));
                        ProductType trailRunners = typeRepository.save(new ProductType("Trail Runners", Instant.now()));
                        ProductType campShoes = typeRepository.save(new ProductType("Camp Shoes", Instant.now()));
                        ProductType sandals = typeRepository.save(new ProductType("Sandals", Instant.now()));

                        // Camp Kitchen types
                        ProductType stove = typeRepository.save(new ProductType("Stove", Instant.now()));
                        ProductType cookware = typeRepository.save(new ProductType("Cookware", Instant.now()));
                        ProductType waterFilter = typeRepository.save(new ProductType("Water Filter", Instant.now()));
                        ProductType cooler = typeRepository.save(new ProductType("Cooler", Instant.now()));
                        ProductType utensils = typeRepository.save(new ProductType("Utensils", Instant.now()));

                        // Gear & Accessories types (combined lighting, tools, navigation)
                        ProductType headlamp = typeRepository.save(new ProductType("Headlamp", Instant.now()));
                        ProductType lantern = typeRepository.save(new ProductType("Lantern", Instant.now()));
                        ProductType powerBank = typeRepository.save(new ProductType("Power Bank", Instant.now()));
                        ProductType knife = typeRepository.save(new ProductType("Knife", Instant.now()));
                        ProductType multitool = typeRepository.save(new ProductType("Multitool", Instant.now()));
                        ProductType compass = typeRepository.save(new ProductType("Compass", Instant.now()));
                        ProductType gps = typeRepository.save(new ProductType("GPS Device", Instant.now()));
                        ProductType firstAid = typeRepository.save(new ProductType("First Aid", Instant.now()));
                        ProductType trekPoles = typeRepository.save(new ProductType("Trekking Poles", Instant.now()));
                        System.out.println("   ✓ 33 Product Types created");

                        // ============ BRANDS (15 brands) ============
                        ProductBrand theNorthFace = brandRepository
                                        .save(new ProductBrand("The North Face", Instant.now()));
                        ProductBrand patagonia = brandRepository.save(new ProductBrand("Patagonia", Instant.now()));
                        ProductBrand rei = brandRepository.save(new ProductBrand("REI Co-op", Instant.now()));
                        ProductBrand osprey = brandRepository.save(new ProductBrand("Osprey", Instant.now()));
                        ProductBrand msr = brandRepository.save(new ProductBrand("MSR", Instant.now()));
                        ProductBrand bigAgnes = brandRepository.save(new ProductBrand("Big Agnes", Instant.now()));
                        ProductBrand blackDiamond = brandRepository
                                        .save(new ProductBrand("Black Diamond", Instant.now()));
                        ProductBrand jetboil = brandRepository.save(new ProductBrand("Jetboil", Instant.now()));
                        ProductBrand salomon = brandRepository.save(new ProductBrand("Salomon", Instant.now()));
                        ProductBrand merrell = brandRepository.save(new ProductBrand("Merrell", Instant.now()));
                        ProductBrand kelty = brandRepository.save(new ProductBrand("Kelty", Instant.now()));
                        ProductBrand thermarest = brandRepository.save(new ProductBrand("Therm-a-Rest", Instant.now()));
                        ProductBrand petzl = brandRepository.save(new ProductBrand("Petzl", Instant.now()));
                        ProductBrand leatherman = brandRepository.save(new ProductBrand("Leatherman", Instant.now()));
                        ProductBrand eno = brandRepository.save(new ProductBrand("ENO", Instant.now()));
                        System.out.println("   ✓ 15 Brands created");

                        // ============ PRODUCTS (120 items)
                        // ============

                        createProduct("Copper Spur HV UL2",
                                        "Ultralight 2-person backpacking tent with innovative hub design. Features dual doors and vestibules for easy access. Perfect for thru-hiking and weekend adventures.",
                                        449.95, 12, getTwoRandomUploadImages(), 4.8, 847,
                                        bigAgnes, tentsShelters,
                                        Set.of(backpackingTent), new Weight(1134, "g"),
                                        new Dimensions(218, 132, 99, "cm"));

                        createProduct("Half Dome SL 2+",
                                        "Spacious 2-person tent with easy setup and great ventilation. Color-coded poles make pitching a breeze even in the dark.",
                                        279.00, 18, getTwoRandomUploadImages(), 4.6, 1256,
                                        rei, tentsShelters,
                                        Set.of(backpackingTent), new Weight(2041, "g"),
                                        new Dimensions(229, 137, 107, "cm"));

                        createProduct("Stormbreak 3",
                                        "Durable 3-person tent for all-weather camping adventures. Sturdy construction handles wind and rain with ease.",
                                        229.00, 15, getTwoRandomUploadImages(), 4.5, 923,
                                        theNorthFace, tentsShelters,
                                        Set.of(backpackingTent, familyTent), new Weight(2948, "g"),
                                        new Dimensions(264, 152, 122, "cm"));

                        createProduct("Kingdom 6",
                                        "Premium 6-person family camping tent with room dividers. Two-room design offers privacy and space for the whole family.",
                                        599.00, 8, getTwoRandomUploadImages(), 4.7, 534,
                                        rei, tentsShelters,
                                        Set.of(familyTent), new Weight(9072, "g"),
                                        new Dimensions(305, 305, 213, "cm"));

                        createProduct("DoubleNest Hammock",
                                        "Versatile 2-person hammock with nautical-grade carabiners. Lightweight and packable, perfect for camping or backyard relaxation.",
                                        69.95, 35, getTwoRandomUploadImages(), 4.7, 3421,
                                        eno, tentsShelters,
                                        Set.of(hammock), new Weight(539, "g"),
                                        new Dimensions(284, 188, 0, "cm"));

                        createProduct("Thru-Hiker 70 Wing Tarp",
                                        "Ultralight trail tarp for minimalist backpackers. Silnylon construction offers excellent weather protection at minimal weight.",
                                        159.00, 10, getTwoRandomUploadImages(), 4.4, 234,
                                        rei, tentsShelters,
                                        Set.of(tarp), new Weight(318, "g"),
                                        new Dimensions(305, 305, 0, "cm"));

                        createProduct("Magma 15 Sleeping Bag",
                                        "850-fill down sleeping bag rated to 15°F (-9°C). Water-resistant down keeps you warm even in damp conditions.",
                                        389.00, 10, getTwoRandomUploadImages(), 4.8, 567,
                                        rei, sleepingGear,
                                        Set.of(sleepingBag), new Weight(907, "g"),
                                        new Dimensions(198, 76, 0, "cm"));

                        createProduct("One Bag",
                                        "Innovative sleeping bag system for all seasons. Removable layers let you adjust from 15°F to 50°F.",
                                        299.95, 12, getTwoRandomUploadImages(), 4.6, 423,
                                        theNorthFace, sleepingGear,
                                        Set.of(sleepingBag), new Weight(1588, "g"),
                                        new Dimensions(198, 81, 0, "cm"));

                        createProduct("Cosmic Down 20",
                                        "Budget-friendly down sleeping bag with excellent warmth-to-weight ratio. Great for beginners and casual campers.",
                                        169.00, 20, getTwoRandomUploadImages(), 4.5, 1892,
                                        kelty, sleepingGear,
                                        Set.of(sleepingBag), new Weight(1270, "g"),
                                        new Dimensions(198, 76, 0, "cm"));

                        createProduct("NeoAir XLite NXT",
                                        "Ultralight inflatable sleeping pad with reflective technology. R-value of 4.5 keeps you warm on cold ground.",
                                        214.95, 15, getTwoRandomUploadImages(), 4.7, 1234,
                                        thermarest, sleepingGear,
                                        Set.of(sleepingPad), new Weight(354, "g"),
                                        new Dimensions(183, 51, 6, "cm"));

                        createProduct("Static V2 Sleeping Pad",
                                        "Affordable yet comfortable inflatable pad with V-chamber design. Prevents air movement for stable sleep.",
                                        49.95, 30, getTwoRandomUploadImages(), 4.4, 2341,
                                        kelty, sleepingGear,
                                        Set.of(sleepingPad), new Weight(454, "g"),
                                        new Dimensions(183, 58, 6, "cm"));

                        createProduct("Compressible Pillow",
                                        "Foam-filled camping pillow that packs down small. Soft brushed polyester cover for comfort.",
                                        34.95, 40, getTwoRandomUploadImages(), 4.3,
                                        1567, thermarest,
                                        sleepingGear, Set.of(campPillow), new Weight(227, "g"),
                                        new Dimensions(41, 30, 10, "cm"));

                        createProduct("Atmos AG 65",
                                        "Award-winning anti-gravity suspension backpack for long trips. Seamless mesh back panel distributes weight evenly.",
                                        320.00, 12, getTwoRandomUploadImages(), 4.9, 2156,
                                        osprey, backpacksBags,
                                        Set.of(hikingPack), new Weight(2041, "g"),
                                        new Dimensions(86, 38, 41, "cm"));

                        createProduct("Aether Plus 70",
                                        "Premium expedition pack with adjustable torso and hipbelt. IsoForm CM hipbelt molds to your body.",
                                        370.00, 8, getTwoRandomUploadImages(), 4.8, 934,
                                        osprey, backpacksBags,
                                        Set.of(hikingPack), new Weight(2495, "g"),
                                        new Dimensions(91, 38, 41, "cm"));

                        createProduct("Trail 25",
                                        "Versatile daypack perfect for day hikes and travel. Hydration compatible with dedicated sleeve.",
                                        89.95, 25, getTwoRandomUploadImages(), 4.6, 1456,
                                        rei, backpacksBags,
                                        Set.of(daypack), new Weight(680, "g"),
                                        new Dimensions(51, 30, 25, "cm"));

                        createProduct("Talon 22",
                                        "Lightweight technical daypack with excellent ventilation. AirScape back panel keeps you cool on steep climbs.",
                                        150.00, 18, getTwoRandomUploadImages(), 4.7, 1123,
                                        osprey, backpacksBags,
                                        Set.of(daypack), new Weight(816, "g"),
                                        new Dimensions(51, 30, 25, "cm"));

                        createProduct("Borealis",
                                        "Iconic everyday backpack that's great for trails too. FlexVent suspension provides comfort with any load.",
                                        99.00, 30, getTwoRandomUploadImages(), 4.5, 4532,
                                        theNorthFace, backpacksBags,
                                        Set.of(daypack), new Weight(1247, "g"),
                                        new Dimensions(48, 33, 18, "cm"));

                        createProduct("Black Hole Duffel 55L",
                                        "Burly, water-resistant duffel for any adventure. Made from 100% recycled materials.",
                                        169.00, 15, getTwoRandomUploadImages(), 4.8,
                                        2341, patagonia, backpacksBags,
                                        Set.of(duffelBag), new Weight(1134, "g"),
                                        new Dimensions(61, 33, 25, "cm"));

                        createProduct("Torrentshell 3L Jacket",
                                        "Recycled waterproof rain jacket with H2No Performance Standard. Packable design fits in its own pocket.",
                                        149.00, 25, getTwoRandomUploadImages(), 4.7,
                                        2456, patagonia, outdoorClothing,
                                        Set.of(jacket, rainGear), new Weight(394, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Venture 2 Jacket",
                                        "Reliable waterproof/breathable jacket for everyday use. DryVent fabric keeps you dry in light rain.",
                                        99.00, 35, getTwoRandomUploadImages(), 4.5, 3421,
                                        theNorthFace, outdoorClothing,
                                        Set.of(jacket, rainGear), new Weight(454, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Nano Puff Jacket",
                                        "Lightweight insulated jacket with PrimaLoft Gold Eco. Windproof and water-resistant for variable conditions.",
                                        199.00, 20, getTwoRandomUploadImages(), 4.8, 5672,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(337, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("ThermoBall Eco Jacket",
                                        "Synthetic insulated jacket that stays warm when wet. ThermoBall Eco insulation mimics down.",
                                        220.00, 18, getTwoRandomUploadImages(), 4.6, 1892,
                                        theNorthFace, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(363, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Quandary Pants",
                                        "Versatile stretch hiking pants for any terrain. Lightweight, quick-dry fabric with UPF 50+ sun protection.",
                                        89.00, 28, getTwoRandomUploadImages(), 4.6, 2134,
                                        patagonia, outdoorClothing,
                                        Set.of(pants), new Weight(340, "g"),
                                        new Dimensions(102, 76, 3, "cm"));

                        createProduct("Paramount Trail Pants",
                                        "Durable convertible pants with zip-off legs. Transform from pants to shorts in seconds.",
                                        69.00, 35, getTwoRandomUploadImages(), 4.4, 1567,
                                        theNorthFace, outdoorClothing,
                                        Set.of(pants), new Weight(397, "g"),
                                        new Dimensions(102, 76, 3, "cm"));

                        createProduct("Capilene Cool Daily Shirt",
                                        "Quick-dry base layer with Polygiene odor control. UPF 50 sun protection for all-day wear.",
                                        45.00, 45, getTwoRandomUploadImages(), 4.5, 2345,
                                        patagonia, outdoorClothing,
                                        Set.of(baseLayer), new Weight(119, "g"),
                                        new Dimensions(76, 51, 3, "cm"));

                        // --- FOOTWEAR (5 products) ---
                        createProduct("Moab 3 Mid Waterproof",
                                        "Classic hiking boot with out-of-box comfort. Vibram TC5+ outsole provides excellent traction.",
                                        145.00, 20, getTwoRandomUploadImages(), 4.6, 5678,
                                        merrell, footwear,
                                        Set.of(hikingBoots), new Weight(964, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("X Ultra 4 GTX",
                                        "Lightweight hiking shoes with advanced chassis. Contagrip MA outsole grips wet and dry surfaces.",
                                        169.00, 18, getTwoRandomUploadImages(), 4.8, 2341,
                                        salomon, footwear,
                                        Set.of(hikingBoots, trailRunners), new Weight(850, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Speedcross 6",
                                        "Aggressive trail runners for technical terrain. Deep lugs bite into soft ground for confident descents.",
                                        145.00, 16, getTwoRandomUploadImages(), 4.7, 4532,
                                        salomon, footwear,
                                        Set.of(trailRunners), new Weight(680, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Trail Glove 7",
                                        "Minimalist trail runners for natural feel. Barefoot construction lets you feel the trail.",
                                        120.00, 14, getTwoRandomUploadImages(), 4.4, 1234,
                                        merrell, footwear,
                                        Set.of(trailRunners), new Weight(476, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Hut Moc",
                                        "Cozy camp shoes for relaxing after the hike. ThermoBall insulation keeps feet warm at camp.",
                                        85.00, 22, getTwoRandomUploadImages(), 4.5, 892,
                                        theNorthFace, footwear,
                                        Set.of(campShoes), new Weight(340, "g"),
                                        new Dimensions(30, 20, 10, "cm"));

                        createProduct("PocketRocket 2",
                                        "Ultralight and compact canister stove. Boils 1 liter of water in 3.5 minutes.",
                                        49.95, 40, getTwoRandomUploadImages(), 4.8,
                                        4567, msr, campKitchen,
                                        Set.of(stove), new Weight(73, "g"),
                                        new Dimensions(10, 5, 5, "cm"));

                        createProduct("Flash Cooking System",
                                        "All-in-one fast boil stove system. FluxRing technology boils water twice as fast as conventional stoves.",
                                        124.95, 20, getTwoRandomUploadImages(), 4.7,
                                        3421, jetboil, campKitchen,
                                        Set.of(stove, cookware), new Weight(371, "g"),
                                        new Dimensions(18, 10, 10, "cm"));

                        createProduct("Trail Lite Duo Cook Set",
                                        "Compact 2-person cookset with non-stick coating. Nested design packs efficiently in your pack.",
                                        49.95, 25, getTwoRandomUploadImages(), 4.5, 1234,
                                        msr, campKitchen,
                                        Set.of(cookware), new Weight(680, "g"),
                                        new Dimensions(20, 15, 15, "cm"));

                        createProduct("Sawyer Squeeze",
                                        "Lightweight inline water filter system. Filters up to 100,000 gallons of water.",
                                        37.95, 50, getTwoRandomUploadImages(), 4.8,
                                        8923, rei, campKitchen,
                                        Set.of(waterFilter), new Weight(85, "g"),
                                        new Dimensions(15, 5, 5, "cm"));

                        createProduct("BeFree 1L",
                                        "Collapsible water filter bottle for fast filtration. Soft flask rolls up when empty.",
                                        44.95, 30, getTwoRandomUploadImages(), 4.6, 2341, rei,
                                        campKitchen,
                                        Set.of(waterFilter), new Weight(63, "g"),
                                        new Dimensions(25, 8, 8, "cm"));

                        createProduct("Actik Core",
                                        "Rechargeable 600-lumen headlamp with red light mode. Hybrid power accepts rechargeable or standard batteries.",
                                        79.95, 30, getTwoRandomUploadImages(), 4.7, 2341,
                                        petzl, gearAccessories,
                                        Set.of(headlamp), new Weight(88, "g"),
                                        new Dimensions(6, 5, 4, "cm"));

                        createProduct("Storm 500-R",
                                        "Powerful 500-lumen waterproof headlamp. IP67 rated for submersion up to 1 meter.",
                                        49.95, 35, getTwoRandomUploadImages(), 4.6, 1892,
                                        blackDiamond, gearAccessories,
                                        Set.of(headlamp), new Weight(100, "g"),
                                        new Dimensions(6, 5, 4, "cm"));

                        createProduct("Wave+ Multitool",
                                        "Full-size 18-tool multitool with replaceable wire cutters. One-hand opening blades for quick access.",
                                        99.95, 25, getTwoRandomUploadImages(), 4.9, 6789,
                                        leatherman, gearAccessories,
                                        Set.of(multitool, knife), new Weight(241, "g"),
                                        new Dimensions(10, 3, 2, "cm"));

                        createProduct("Signal Multitool",
                                        "Outdoor-focused multitool with fire starter and whistle. 19 tools designed for wilderness survival.",
                                        119.95, 18, getTwoRandomUploadImages(), 4.7, 2341,
                                        leatherman, gearAccessories,
                                        Set.of(multitool, knife), new Weight(213, "g"),
                                        new Dimensions(11, 4, 2, "cm"));

                        createProduct("Mountain Series Medical Kit",
                                        "Comprehensive first aid kit for extended backcountry trips. Includes supplies for 1-4 people for up to 7 days.",
                                        89.95, 20, getTwoRandomUploadImages(), 4.7, 567, rei,
                                        gearAccessories, Set.of(firstAid),
                                        new Weight(680, "g"),
                                        new Dimensions(20, 15, 10, "cm"));

                        createProduct("Tiger Wall UL2",
                                        "Freestanding ultralight tent with semi-freestanding design. mtnGLO LED lighting system built into tent.",
                                        399.95, 10, getTwoRandomUploadImages(), 4.7, 623,
                                        bigAgnes, tentsShelters,
                                        Set.of(backpackingTent), new Weight(992, "g"),
                                        new Dimensions(213, 127, 99, "cm"));

                        createProduct("Passage 2",
                                        "Entry-level 2-person tent with full-coverage fly. Great value for occasional campers.",
                                        159.00, 25, getTwoRandomUploadImages(), 4.3, 2341,
                                        rei, tentsShelters,
                                        Set.of(backpackingTent), new Weight(2495, "g"),
                                        new Dimensions(218, 132, 102, "cm"));

                        createProduct("Tungsten 3P",
                                        "Durable 3-person backpacking tent with DAC poles. Color-coded setup for easy pitching.",
                                        299.00, 14, getTwoRandomUploadImages(), 4.5, 876,
                                        msr, tentsShelters,
                                        Set.of(backpackingTent), new Weight(2722, "g"),
                                        new Dimensions(229, 178, 112, "cm"));

                        createProduct("Wawona 6",
                                        "Drive-in camping tent with huge vestibule. Standing height throughout main cabin.",
                                        500.00, 6, getTwoRandomUploadImages(), 4.6, 445,
                                        theNorthFace, tentsShelters,
                                        Set.of(familyTent), new Weight(9525, "g"),
                                        new Dimensions(305, 274, 198, "cm"));

                        createProduct("Basecamp 4",
                                        "Four-season expedition tent for harsh conditions. Geodesic design handles high winds.",
                                        750.00, 5, getTwoRandomUploadImages(), 4.9, 234,
                                        theNorthFace, tentsShelters,
                                        Set.of(backpackingTent), new Weight(4990, "g"),
                                        new Dimensions(229, 229, 127, "cm"));

                        createProduct("SingleNest Hammock",
                                        "Compact single-person hammock. Perfect for solo adventures or tight spaces.",
                                        54.95, 45, getTwoRandomUploadImages(), 4.6, 2876,
                                        eno, tentsShelters,
                                        Set.of(hammock), new Weight(454, "g"),
                                        new Dimensions(284, 140, 0, "cm"));

                        createProduct("JungleNest Hammock",
                                        "Integrated bug net hammock for tropical adventures. Quick-dry nylon fabric.",
                                        99.95, 20, getTwoRandomUploadImages(), 4.7, 1234,
                                        eno, tentsShelters,
                                        Set.of(hammock), new Weight(652, "g"),
                                        new Dimensions(284, 140, 0, "cm"));

                        createProduct("Sil Tarp Poncho",
                                        "Dual-purpose rain poncho that converts to shelter. Ultralight silnylon construction.",
                                        89.00, 18, getTwoRandomUploadImages(), 4.4, 567,
                                        rei, tentsShelters,
                                        Set.of(tarp, rainGear), new Weight(227, "g"),
                                        new Dimensions(244, 152, 0, "cm"));

                        createProduct("Elixir 4",
                                        "Spacious 4-person tent with generous vestibules. Livable interior for family camping.",
                                        380.00, 11, getTwoRandomUploadImages(), 4.5, 789,
                                        msr, tentsShelters,
                                        Set.of(familyTent), new Weight(4082, "g"),
                                        new Dimensions(274, 213, 122, "cm"));

                        createProduct("Carbon Reflex 2",
                                        "Ultra-minimalist tent using carbon fiber poles. Weighs under 2 pounds packed.",
                                        549.95, 7, getTwoRandomUploadImages(), 4.6, 312,
                                        msr, tentsShelters,
                                        Set.of(backpackingTent), new Weight(862, "g"),
                                        new Dimensions(213, 127, 91, "cm"));

                        createProduct("Grand Hut 4",
                                        "Affordable family tent with room for gear. Steel poles provide durability.",
                                        199.00, 22, getTwoRandomUploadImages(), 4.3, 1567,
                                        rei, tentsShelters,
                                        Set.of(familyTent), new Weight(5443, "g"),
                                        new Dimensions(274, 213, 152, "cm"));

                        createProduct("Hubba Hubba NX 2",
                                        "Iconic ultralight tent with symmetrical design. Dual side entries for convenience.",
                                        479.95, 9, getTwoRandomUploadImages(), 4.8, 1876,
                                        msr, tentsShelters,
                                        Set.of(backpackingTent), new Weight(1544, "g"),
                                        new Dimensions(213, 127, 100, "cm"));

                        createProduct("Sawtooth 15",
                                        "Budget-friendly synthetic sleeping bag. Perfect for wet climates where down fails.",
                                        139.00, 28, getTwoRandomUploadImages(), 4.4, 1432,
                                        kelty, sleepingGear,
                                        Set.of(sleepingBag), new Weight(1814, "g"),
                                        new Dimensions(198, 81, 0, "cm"));

                        createProduct("Hyperion 20",
                                        "Premium 800-fill down bag for ultralight backpacking. Pertex Quantum shell fabric.",
                                        429.00, 8, getTwoRandomUploadImages(), 4.8, 456,
                                        thermarest, sleepingGear,
                                        Set.of(sleepingBag), new Weight(567, "g"),
                                        new Dimensions(198, 76, 0, "cm"));

                        createProduct("Eco Trail Bed 20",
                                        "Comfortable rectangular sleeping bag for car camping. Recycled synthetic insulation.",
                                        149.00, 30, getTwoRandomUploadImages(), 4.5, 987,
                                        theNorthFace, sleepingGear,
                                        Set.of(sleepingBag), new Weight(2041, "g"),
                                        new Dimensions(198, 84, 0, "cm"));

                        createProduct("Trailbreak 30",
                                        "Entry-level synthetic sleeping bag. Great first bag for new campers.",
                                        69.95, 40, getTwoRandomUploadImages(), 4.2, 2341,
                                        kelty, sleepingGear,
                                        Set.of(sleepingBag), new Weight(1588, "g"),
                                        new Dimensions(198, 76, 0, "cm"));

                        createProduct("ProLite Apex",
                                        "Self-inflating sleeping pad with diagonal-cut foam. Compact packed size.",
                                        149.95, 18, getTwoRandomUploadImages(), 4.6, 876,
                                        thermarest, sleepingGear,
                                        Set.of(sleepingPad), new Weight(567, "g"),
                                        new Dimensions(183, 51, 5, "cm"));

                        createProduct("Basecamp Sleeping Pad",
                                        "Extra-thick foam pad for car camping comfort. 2 inches of cushioning.",
                                        59.95, 35, getTwoRandomUploadImages(), 4.4, 1234,
                                        thermarest, sleepingGear,
                                        Set.of(sleepingPad), new Weight(1134, "g"),
                                        new Dimensions(196, 64, 5, "cm"));

                        createProduct("NeoAir Uberlite",
                                        "Featherweight air pad at only 8.8 oz. Spring-like comfort at minimal weight.",
                                        199.95, 12, getTwoRandomUploadImages(), 4.7, 654,
                                        thermarest, sleepingGear,
                                        Set.of(sleepingPad), new Weight(249, "g"),
                                        new Dimensions(183, 51, 6, "cm"));

                        createProduct("Stratus Sleeping Pad",
                                        "Insulated air pad with built-in pump. R-value of 3.2 for 3-season use.",
                                        99.95, 22, getTwoRandomUploadImages(), 4.5, 543,
                                        rei, sleepingGear,
                                        Set.of(sleepingPad), new Weight(510, "g"),
                                        new Dimensions(183, 51, 8, "cm"));

                        createProduct("Air Head Lite Pillow",
                                        "Inflatable camping pillow weighing just 2.5 oz. Soft stretch-knit top.",
                                        39.95, 50, getTwoRandomUploadImages(), 4.5, 1876,
                                        thermarest, sleepingGear,
                                        Set.of(campPillow), new Weight(71, "g"),
                                        new Dimensions(41, 26, 10, "cm"));

                        createProduct("Nemo Fillo",
                                        "Hybrid foam/air pillow with jersey fabric. Luxury comfort for camping.",
                                        44.95, 35, getTwoRandomUploadImages(), 4.7, 2341,
                                        rei, sleepingGear,
                                        Set.of(campPillow), new Weight(255, "g"),
                                        new Dimensions(43, 30, 13, "cm"));

                        createProduct("Trekker Pillow Case",
                                        "Stuff sack pillow case - fill with clothes. Ultralight solution for thru-hikers.",
                                        19.95, 60, getTwoRandomUploadImages(), 4.3,
                                        987,
                                        rei, sleepingGear,
                                        Set.of(campPillow), new Weight(40, "g"),
                                        new Dimensions(41, 25, 0, "cm"));

                        createProduct("Dirtbag 40",
                                        "Synthetic car-camping sleeping bag. Opens flat as a blanket.",
                                        99.00, 25, getTwoRandomUploadImages(), 4.4, 765,
                                        kelty, sleepingGear,
                                        Set.of(sleepingBag), new Weight(1814, "g"),
                                        new Dimensions(198, 84, 0, "cm"));

                        createProduct("Exos 58",
                                        "Ultralight through-hiking pack with AirSpeed suspension. Under 3 lbs total weight.",
                                        280.00, 14, getTwoRandomUploadImages(), 4.8, 1654,
                                        osprey, backpacksBags,
                                        Set.of(hikingPack), new Weight(1134, "g"),
                                        new Dimensions(81, 38, 36, "cm"));

                        createProduct("Granite Gear Crown2 60",
                                        "Value-packed ultralight pack with Re-Fit hipbelt. Removable lid saves weight.",
                                        199.95, 16, getTwoRandomUploadImages(), 4.6, 987,
                                        rei, backpacksBags,
                                        Set.of(hikingPack), new Weight(1077, "g"),
                                        new Dimensions(81, 36, 33, "cm"));

                        createProduct("Eja 58",
                                        "Women's-specific ultralight pack. Seamless anti-gravity mesh back panel.",
                                        280.00, 10, getTwoRandomUploadImages(), 4.8, 543,
                                        osprey, backpacksBags,
                                        Set.of(hikingPack), new Weight(1077, "g"),
                                        new Dimensions(76, 36, 36, "cm"));

                        createProduct("Stratos 36",
                                        "Versatile mid-size pack for day hikes to overnights. AirSpeed ventilated back.",
                                        180.00, 20, getTwoRandomUploadImages(), 4.7, 1234,
                                        osprey, backpacksBags,
                                        Set.of(hikingPack, daypack), new Weight(1361, "g"),
                                        new Dimensions(66, 33, 30, "cm"));

                        createProduct("Flash 22",
                                        "Ultralight stuff-able daypack for summit attempts. Under 1 lb weight.",
                                        54.95, 40, getTwoRandomUploadImages(), 4.5, 2341,
                                        rei, backpacksBags,
                                        Set.of(daypack), new Weight(340, "g"),
                                        new Dimensions(48, 28, 20, "cm"));

                        createProduct("Daylite Plus",
                                        "Versatile 20L daypack with laptop sleeve. Attaches to larger Osprey packs.",
                                        75.00, 35, getTwoRandomUploadImages(), 4.6, 3421,
                                        osprey, backpacksBags,
                                        Set.of(daypack), new Weight(544, "g"),
                                        new Dimensions(46, 26, 24, "cm"));

                        createProduct("Recon",
                                        "Rugged everyday pack with suspension system. Great for commuting and hiking.",
                                        109.00, 28, getTwoRandomUploadImages(), 4.5, 2876,
                                        theNorthFace, backpacksBags,
                                        Set.of(daypack), new Weight(1191, "g"),
                                        new Dimensions(51, 33, 20, "cm"));

                        createProduct("Vault",
                                        "Classic school-to-trail backpack. FlexVent padded shoulder straps.",
                                        69.00, 45, getTwoRandomUploadImages(), 4.4, 5678,
                                        theNorthFace, backpacksBags,
                                        Set.of(daypack), new Weight(737, "g"),
                                        new Dimensions(48, 33, 17, "cm"));

                        createProduct("Black Hole Duffel 40L",
                                        "Weather-resistant duffel for weekend trips. Padded shoulder straps for backpack carry.",
                                        149.00, 20, getTwoRandomUploadImages(), 4.8,
                                        1987,
                                        patagonia, backpacksBags,
                                        Set.of(duffelBag), new Weight(907, "g"),
                                        new Dimensions(53, 28, 25, "cm"));

                        createProduct("Black Hole Duffel 100L",
                                        "Massive duffel for expedition travel. Weather-resistant and incredibly durable.",
                                        189.00, 12, getTwoRandomUploadImages(), 4.7,
                                        876,
                                        patagonia, backpacksBags,
                                        Set.of(duffelBag), new Weight(1474, "g"),
                                        new Dimensions(81, 38, 33, "cm"));

                        createProduct("Base Camp Duffel M",
                                        "Iconic expedition duffel with alpine-cut straps. Water-resistant TPE laminate fabric.",
                                        159.00, 18, getTwoRandomUploadImages(), 4.6,
                                        2341,
                                        theNorthFace, backpacksBags,
                                        Set.of(duffelBag), new Weight(1446, "g"),
                                        new Dimensions(64, 36, 36, "cm"));

                        createProduct("Transporter 65",
                                        "Duffel-to-backpack convertible travel bag. Stowaway harness system.",
                                        180.00, 15, getTwoRandomUploadImages(), 4.7,
                                        654,
                                        osprey, backpacksBags,
                                        Set.of(duffelBag), new Weight(1588, "g"),
                                        new Dimensions(66, 36, 33, "cm"));

                        createProduct("PreCip Eco Jacket",
                                        "Affordable waterproof rain jacket with NanoPro membrane. Pit zips for ventilation.",
                                        119.00, 30, getTwoRandomUploadImages(), 4.5, 3421,
                                        msr, outdoorClothing,
                                        Set.of(jacket, rainGear), new Weight(340, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Beta LT Jacket",
                                        "Lightweight GORE-TEX Pro shell for alpine conditions. Helmet-compatible hood.",
                                        549.00, 8, getTwoRandomUploadImages(), 4.9, 567,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, rainGear), new Weight(350, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Resolve 2 Jacket",
                                        "Versatile waterproof jacket for everyday use. Adjustable hood with hidden drawcords.",
                                        90.00, 40, getTwoRandomUploadImages(), 4.4, 4567,
                                        theNorthFace, outdoorClothing,
                                        Set.of(jacket, rainGear), new Weight(425, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Down Sweater Hoody",
                                        "Iconic 800-fill down jacket with hood. Windproof shell with DWR finish.",
                                        299.00, 16, getTwoRandomUploadImages(), 4.9,
                                        4321,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(428, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Cerium LT Hoody",
                                        "850-fill down jacket with Coreloft insulation in moisture-prone areas.",
                                        379.00, 10, getTwoRandomUploadImages(), 4.8, 765,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(295, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Micro Puff Hoody",
                                        "PlumaFill synthetic insulation mimics down. Packable into internal pocket.",
                                        299.00, 14, getTwoRandomUploadImages(), 4.7, 1234,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(265, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Aconcagua 3 Hoodie",
                                        "Warm fleece hoodie for layering or standalone wear. Recycled polyester construction.",
                                        160.00, 25, getTwoRandomUploadImages(), 4.5, 987,
                                        theNorthFace, outdoorClothing,
                                        Set.of(jacket, insulation), new Weight(454, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("R1 Air Full-Zip Hoody",
                                        "Breathable fleece with open-knit construction. Perfect active insulation layer.",
                                        169.00, 20, getTwoRandomUploadImages(), 4.7, 876,
                                        patagonia, outdoorClothing,
                                        Set.of(jacket, baseLayer), new Weight(340, "g"),
                                        new Dimensions(76, 51, 5, "cm"));

                        createProduct("Ferrosi Pants",
                                        "Stretchy softshell pants for climbing and hiking. Wind-resistant and quick-dry.",
                                        99.00, 25, getTwoRandomUploadImages(), 4.7, 2341,
                                        rei, outdoorClothing,
                                        Set.of(pants), new Weight(368, "g"),
                                        new Dimensions(102, 76, 3, "cm"));

                        createProduct("Zion Stretch Pants",
                                        "Durable stretch pants for trail to town. DWR finish for light rain protection.",
                                        79.00, 30, getTwoRandomUploadImages(), 4.5,
                                        1654,
                                        rei, outdoorClothing,
                                        Set.of(pants), new Weight(397, "g"),
                                        new Dimensions(102, 76, 3, "cm"));

                        createProduct("Gamma LT Pant",
                                        "Technical softshell pant for alpine climbing. Articulated patterning for mobility.",
                                        199.00, 12, getTwoRandomUploadImages(), 4.8, 543,
                                        patagonia, outdoorClothing,
                                        Set.of(pants), new Weight(368, "g"),
                                        new Dimensions(102, 76, 3, "cm"));

                        createProduct("Capilene Midweight Crew",
                                        "Versatile midweight base layer. Fair Trade Certified sewn.",
                                        69.00, 40, getTwoRandomUploadImages(), 4.6, 3210,
                                        patagonia, outdoorClothing,
                                        Set.of(baseLayer), new Weight(175, "g"),
                                        new Dimensions(76, 51, 3, "cm"));

                        createProduct("Essential Base Layer Top",
                                        "Warm base layer with HeatSeeker insulation. Moisture-wicking fabric.",
                                        55.00, 50, getTwoRandomUploadImages(), 4.4,
                                        2341,
                                        theNorthFace, outdoorClothing,
                                        Set.of(baseLayer), new Weight(170, "g"),
                                        new Dimensions(76, 51, 3, "cm"));

                        createProduct("Tropic Comfort Hoody",
                                        "Sun protection hoodie with UPF 50+. Quick-dry fabric for hot weather.",
                                        65.00, 35, getTwoRandomUploadImages(), 4.5,
                                        1876,
                                        rei, outdoorClothing,
                                        Set.of(baseLayer), new Weight(170, "g"),
                                        new Dimensions(76, 51, 3, "cm"));

                        createProduct("Targhee III Mid WP",
                                        "All-terrain hiking boot with waterproof leather. Keen.Dry membrane.",
                                        175.00, 18, getTwoRandomUploadImages(), 4.7, 3421,
                                        merrell, footwear,
                                        Set.of(hikingBoots), new Weight(992, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Quest 4 GTX",
                                        "Burly backpacking boot with 4D Advanced Chassis. GORE-TEX waterproofing.",
                                        230.00, 14, getTwoRandomUploadImages(), 4.8, 1234,
                                        salomon, footwear,
                                        Set.of(hikingBoots), new Weight(1247, "g"),
                                        new Dimensions(30, 20, 15, "cm"));

                        createProduct("Lone Peak 7",
                                        "Zero-drop trail runners with wide toe box. MaxTrac outsole for grip.",
                                        140.00, 22, getTwoRandomUploadImages(), 4.6, 4567,
                                        merrell, footwear,
                                        Set.of(trailRunners), new Weight(595, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Ultra 4T GTX",
                                        "Approach shoes for technical terrain. Waterproof and supportive design.",
                                        195.00, 12, getTwoRandomUploadImages(), 4.7, 765,
                                        salomon, footwear,
                                        Set.of(hikingBoots, trailRunners), new Weight(907, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Sense Ride 5",
                                        "Versatile trail runners for varied terrain. Optivibe foam reduces fatigue.",
                                        140.00, 20, getTwoRandomUploadImages(), 4.6, 2341,
                                        salomon, footwear,
                                        Set.of(trailRunners), new Weight(595, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("MQM 3 Mid GTX",
                                        "Lightweight hiking boot with Vibram Ecostep outsole. Modern athletic fit.",
                                        160.00, 16, getTwoRandomUploadImages(), 4.5, 1543,
                                        merrell, footwear,
                                        Set.of(hikingBoots), new Weight(850, "g"),
                                        new Dimensions(30, 20, 13, "cm"));

                        createProduct("Hydro Moc",
                                        "Water-friendly camp sandal with drainage. Ultra-lightweight EVA construction.",
                                        55.00, 35, getTwoRandomUploadImages(), 4.4, 2134,
                                        merrell, footwear,
                                        Set.of(sandals, campShoes), new Weight(227, "g"),
                                        new Dimensions(30, 15, 8, "cm"));

                        createProduct("Z-Trail EV",
                                        "Minimalist adventure sandal with FeelTrue rubber. Vibram outsole.",
                                        109.95, 18, getTwoRandomUploadImages(), 4.6, 876,
                                        merrell, footwear,
                                        Set.of(sandals), new Weight(340, "g"),
                                        new Dimensions(30, 12, 5, "cm"));

                        createProduct("Nuptse Mule",
                                        "Cozy insulated slip-on for camp. 700-fill down insulation.",
                                        95.00, 20, getTwoRandomUploadImages(), 4.7, 1234,
                                        theNorthFace, footwear,
                                        Set.of(campShoes), new Weight(283, "g"),
                                        new Dimensions(30, 15, 10, "cm"));

                        createProduct("Borealis Slipper",
                                        "Packable camp booties with synthetic fill. Rubber sole for short walks.",
                                        69.00, 25, getTwoRandomUploadImages(), 4.5,
                                        987,
                                        theNorthFace, footwear,
                                        Set.of(campShoes), new Weight(198, "g"),
                                        new Dimensions(30, 15, 10, "cm"));

                        createProduct("WindBurner Duo",
                                        "2-person integrated stove system. Radiant burner works in wind.",
                                        249.95, 10, getTwoRandomUploadImages(), 4.7,
                                        654,
                                        msr, campKitchen,
                                        Set.of(stove, cookware), new Weight(708, "g"),
                                        new Dimensions(20, 12, 12, "cm"));

                        createProduct("MiniMo Cooking System",
                                        "Regulated stove maintains flame in cold. Simmer control for real cooking.",
                                        159.95, 15, getTwoRandomUploadImages(), 4.8, 2341,
                                        jetboil, campKitchen,
                                        Set.of(stove, cookware), new Weight(415, "g"),
                                        new Dimensions(15, 10, 10, "cm"));

                        createProduct("WhisperLite Universal",
                                        "Multi-fuel stove burns canister and liquid fuels. Expedition proven design.",
                                        169.95, 12, getTwoRandomUploadImages(), 4.8,
                                        1876,
                                        msr, campKitchen,
                                        Set.of(stove), new Weight(312, "g"),
                                        new Dimensions(15, 8, 8, "cm"));

                        createProduct("Ceramic 2-Pot Set",
                                        "Non-stick ceramic cookware for 2-3 people. Eco-friendly coating.",
                                        79.95, 20, getTwoRandomUploadImages(), 4.5, 987,
                                        msr, campKitchen,
                                        Set.of(cookware), new Weight(850, "g"),
                                        new Dimensions(20, 18, 10, "cm"));

                        createProduct("Flex 4 Cook System",
                                        "Complete 4-person cookset. Includes pot, pan, mugs, and utensils.",
                                        89.95, 18, getTwoRandomUploadImages(), 4.4, 765,
                                        msr, campKitchen,
                                        Set.of(cookware, utensils), new Weight(1021, "g"),
                                        new Dimensions(22, 20, 15, "cm"));

                        createProduct("Platypus GravityWorks 4L",
                                        "Gravity water filter system for groups. Filters 4 liters hands-free.",
                                        119.95, 15, getTwoRandomUploadImages(), 4.7,
                                        2134,
                                        rei, campKitchen,
                                        Set.of(waterFilter), new Weight(326, "g"),
                                        new Dimensions(30, 15, 8, "cm"));

                        createProduct("SteriPEN Ultra",
                                        "UV water purifier for international travel. Kills 99.9% of harmful organisms.",
                                        99.95, 22, getTwoRandomUploadImages(), 4.5, 1543,
                                        rei, campKitchen,
                                        Set.of(waterFilter), new Weight(130, "g"),
                                        new Dimensions(18, 4, 4, "cm"));

                        createProduct("Flip-Top Table",
                                        "Compact camp table that sets up in seconds. Holds up to 50 lbs.",
                                        89.95, 12, getTwoRandomUploadImages(), 4.6, 654,
                                        rei, campKitchen,
                                        Set.of(utensils), new Weight(2041, "g"),
                                        new Dimensions(60, 45, 50, "cm"));

                        createProduct("Trail Lite Utensil Set",
                                        "Spork, knife, and chopsticks set. Ultralight titanium construction.",
                                        29.95, 45, getTwoRandomUploadImages(), 4.5, 2341,
                                        msr, campKitchen,
                                        Set.of(utensils), new Weight(45, "g"),
                                        new Dimensions(18, 4, 2, "cm"));

                        createProduct("Canyon 55 Cooler",
                                        "Premium rotomolded cooler. Keeps ice for 10+ days.",
                                        349.95, 8, getTwoRandomUploadImages(), 4.8, 432,
                                        rei, campKitchen,
                                        Set.of(cooler), new Weight(12700, "g"),
                                        new Dimensions(71, 46, 43, "cm"));

                        // --- MORE GEAR & ACCESSORIES (15 additional) ---
                        createProduct("Tikka Core",
                                        "Rechargeable 450-lumen headlamp. Simple interface with red light mode.",
                                        59.95, 40, getTwoRandomUploadImages(), 4.6, 3421,
                                        petzl, gearAccessories,
                                        Set.of(headlamp), new Weight(85, "g"),
                                        new Dimensions(5, 4, 3, "cm"));

                        createProduct("Spot 400",
                                        "Bright 400-lumen headlamp with PowerTap dimming. IPX8 waterproof.",
                                        39.95, 50, getTwoRandomUploadImages(), 4.5, 4567,
                                        blackDiamond, gearAccessories,
                                        Set.of(headlamp), new Weight(78, "g"),
                                        new Dimensions(5, 4, 3, "cm"));

                        createProduct("Moji XP Lantern",
                                        "Compact LED lantern with 200 lumens. Collapsible design packs flat.",
                                        44.95, 30, getTwoRandomUploadImages(), 4.5, 1234,
                                        blackDiamond, gearAccessories,
                                        Set.of(lantern), new Weight(113, "g"),
                                        new Dimensions(8, 8, 5, "cm"));

                        createProduct("Luci Solar Light",
                                        "Inflatable solar lantern with USB charging. Waterproof and packable.",
                                        24.95, 60, getTwoRandomUploadImages(), 4.4, 2876,
                                        rei, gearAccessories,
                                        Set.of(lantern), new Weight(113, "g"),
                                        new Dimensions(13, 13, 10, "cm"));

                        createProduct("Goal Zero Flip 24",
                                        "Pocket-sized power bank with 6,700mAh capacity. Built-in charging cable.",
                                        39.95, 45, getTwoRandomUploadImages(), 4.6,
                                        1987,
                                        rei, gearAccessories,
                                        Set.of(powerBank), new Weight(113, "g"),
                                        new Dimensions(10, 4, 2, "cm"));

                        createProduct("Venture 75 Power Bank",
                                        "Rugged 19,200mAh power bank with wireless charging. IPX4 rated.",
                                        129.95, 20, getTwoRandomUploadImages(), 4.7, 765,
                                        rei, gearAccessories,
                                        Set.of(powerBank), new Weight(544, "g"),
                                        new Dimensions(16, 8, 3, "cm"));

                        createProduct("Free P4 Multitool",
                                        "One-hand operable 21-tool multitool. Magnetic locking system.",
                                        139.95, 15, getTwoRandomUploadImages(), 4.8, 876,
                                        leatherman, gearAccessories,
                                        Set.of(multitool, knife), new Weight(244, "g"),
                                        new Dimensions(11, 4, 2, "cm"));

                        createProduct("Skeletool",
                                        "Minimalist 7-tool multitool at only 5 oz. Carabiner clip integration.",
                                        79.95, 30, getTwoRandomUploadImages(), 4.7, 3421,
                                        leatherman, gearAccessories,
                                        Set.of(multitool, knife), new Weight(142, "g"),
                                        new Dimensions(10, 3, 2, "cm"));

                        createProduct("Bugout Knife",
                                        "Ultralight EDC knife with carbon fiber handle. Weighs just 1.85 oz.",
                                        169.00, 18, getTwoRandomUploadImages(), 4.8, 2341,
                                        rei, gearAccessories,
                                        Set.of(knife), new Weight(52, "g"),
                                        new Dimensions(19, 3, 2, "cm"));

                        createProduct("Truarc 3 Compass",
                                        "Global needle compass with declination scale. Sighting mirror for accuracy.",
                                        39.95, 35, getTwoRandomUploadImages(), 4.6, 876,
                                        rei, gearAccessories,
                                        Set.of(compass), new Weight(57, "g"),
                                        new Dimensions(8, 6, 2, "cm"));

                        createProduct("Garmin inReach Mini 2",
                                        "Satellite communicator with GPS tracking. Two-way messaging from anywhere.",
                                        399.99, 10, getTwoRandomUploadImages(), 4.8,
                                        1543,
                                        rei, gearAccessories,
                                        Set.of(gps), new Weight(100, "g"),
                                        new Dimensions(10, 5, 3, "cm"));

                        createProduct("eTrex 22x GPS",
                                        "Rugged handheld GPS with preloaded maps. 25-hour battery life.",
                                        249.99, 14, getTwoRandomUploadImages(), 4.5, 987,
                                        rei, gearAccessories,
                                        Set.of(gps), new Weight(142, "g"),
                                        new Dimensions(10, 5, 3, "cm"));

                        createProduct("Trail Pro Trekking Poles",
                                        "Carbon fiber poles with extended grip. FlickLock Pro adjustments.",
                                        179.95, 20, getTwoRandomUploadImages(), 4.8, 1234,
                                        blackDiamond, gearAccessories,
                                        Set.of(trekPoles), new Weight(475, "g"),
                                        new Dimensions(140, 5, 5, "cm"));

                        createProduct("Distance Carbon Z Poles",
                                        "Ultralight folding poles at 10 oz per pair. Z-fold design packs small.",
                                        189.95, 15, getTwoRandomUploadImages(), 4.7, 765,
                                        blackDiamond, gearAccessories,
                                        Set.of(trekPoles), new Weight(283, "g"),
                                        new Dimensions(40, 10, 10, "cm"));

                        createProduct("Ultralight First Aid Kit",
                                        "Compact first aid kit for 1-2 people. Essential supplies for day hikes.",
                                        29.95, 50, getTwoRandomUploadImages(),
                                        4.5, 2341,
                                        rei, gearAccessories,
                                        Set.of(firstAid), new Weight(142, "g"),
                                        new Dimensions(15, 10, 5, "cm"));

                        System.out.println("   ✓ 120 Products created");

                        markRandomProductsOutOfStock();

                        System.out.println("✅ Camping/outdoors shop database seeded successfully!");
                        seedReviews();
                } else {
                        System.out.println("ℹ️ Database already contains data, skipping seed.");
                }

                // Seed reviews only after products are created

        }

        private void seedReviews() {
                // Only seed if no reviews exist
                if (reviewRepository.count() == 0) {
                        System.out.println("📝 Seeding truthful demo reviews...");

                        UserInfo reviewer1 = ensureSeedReviewer("reviewer1@example.com", "Seed", "Reviewer One");
                        UserInfo reviewer2 = ensureSeedReviewer("reviewer2@example.com", "Seed", "Reviewer Two");
                        UserInfo reviewer3 = ensureSeedReviewer("reviewer3@example.com", "Seed", "Reviewer Three");

                        seedApprovedReviews("Trail 25", new ReviewSeed(reviewer1, 5,
                                        "Lightweight and comfortable for all-day hikes.", false),
                                        new ReviewSeed(reviewer2, 4,
                                                        "Good pack, but the hip belt could be better.", true),
                                        new ReviewSeed(reviewer3, 5,
                                                        "Perfect size for day trips and commuting.", false));

                        seedApprovedReviews("Moab 3 Mid Waterproof", new ReviewSeed(reviewer1, 5,
                                        "Excellent grip and comfort right out of the box.", false),
                                        new ReviewSeed(reviewer2, 4,
                                                        "Very solid boot, a bit stiff at first.", false),
                                        new ReviewSeed(reviewer3, 4,
                                                        "Great waterproofing and good ankle support.", true));

                        seedApprovedReviews("Nano Puff Jacket", new ReviewSeed(reviewer1, 5,
                                        "Warm, packable, and great for layering.", false),
                                        new ReviewSeed(reviewer2, 5,
                                                        "My go-to jacket for cool weather.", true),
                                        new ReviewSeed(reviewer3, 4,
                                                        "Very lightweight and easy to pack.", false));

                        seedApprovedReviews("Cosmic Down 20", new ReviewSeed(reviewer1, 4,
                                        "Keeps me warm on chilly nights.", false),
                                        new ReviewSeed(reviewer2, 4,
                                                        "Good value and compact when packed.", false),
                                        new ReviewSeed(reviewer3, 5,
                                                        "Comfortable, warm, and easy to carry.", true));

                        seedApprovedReviews("Half Dome SL 2+", new ReviewSeed(reviewer1, 5,
                                        "Spacious and simple to pitch.", false),
                                        new ReviewSeed(reviewer2, 4,
                                                        "Great two-person tent for weekend trips.", false),
                                        new ReviewSeed(reviewer3, 4,
                                                        "Ventilation is good and setup is quick.", true));

                        System.out.println("   ✓ Demo reviews created for 5 products, 3 reviews each");
                }
                System.out.println("Skipping default reviews seeding - reviews already exist");

        }

        private void seedApprovedReviews(String productName, ReviewSeed... reviewSeeds) {
                Product product = productRepository.findAll().stream()
                                .filter(p -> p.getName().equals(productName))
                                .findFirst().orElse(null);

                if (product == null) {
                        System.out.println("   ⚠️ Could not seed reviews for " + productName + ": product missing");
                        return;
                }

                for (ReviewSeed seed : reviewSeeds) {
                        Review review = new Review(product, seed.user(), seed.rating(), seed.comment());
                        review.setAnonymous(seed.anonymous());
                        review.approve();
                        reviewRepository.save(review);
                }

                refreshProductReviewStats(product.getId());
        }

        private Product createProduct(String name, String description, Double price, Integer quantity,
                        List<String> imageUrls, Double rating, Integer reviewCount,
                        ProductBrand brand, ProductCategory category, Set<ProductType> types,
                        Weight weight, Dimensions dimensions) {
                Instant now = Instant.now();
                Product product = new Product(name, now);
                product.setDescription(description);
                product.setPrice(BigDecimal.valueOf(price));
                product.setQuantity(quantity);
                product.setReservedQuantity(0);
                product.setRating(0.0);
                product.setReviewCount(0);
                product.setProductBrand(brand);
                product.setProductCategory(category);
                product.setProductTypes(new HashSet<>(types));
                product.setWeight(weight);
                product.setDimensions(dimensions);
                product.setCreatedAt(now);
                product.setSku(generateUniqueSeedSku(name, brand, category));

                // Create and associate images before saving
                List<ProductImage> images = new ArrayList<>();
                for (int i = 0; i < imageUrls.size(); i++) {
                        ProductImage image = new ProductImage(imageUrls.get(i), i, i == 0);
                        image.setProduct(product);
                        images.add(image);
                }
                product.setImages(images);

                return productRepository.save(product);
        }

        private void refreshProductReviewStats(Long productId) {
                Product product = productRepository.findById(productId).orElse(null);
                if (product == null) {
                        return;
                }

                Double avgRating = reviewRepository.calculateAverageRating(productId);
                Long reviewCount = reviewRepository.countApprovedByProductId(productId);

                product.setRating(avgRating != null ? avgRating : 0.0);
                product.setReviewCount(reviewCount != null ? reviewCount.intValue() : 0);
                productRepository.save(product);
        }

        private UserInfo ensureSeedReviewer(String email, String firstName, String lastName) {
                String emailHash = emailHashService.generateEmailHash(email);
                var existing = userRepository.findByEmailHash(emailHash);
                if (existing.isPresent()) {
                        return existing.get();
                }

                UserInfo reviewer = new UserInfo(email, passwordEncoder.encode("User123!"), List.of("USER"));
                reviewer.setName(firstName + " " + lastName);
                reviewer.setFirstName(firstName);
                reviewer.setLastName(lastName);
                reviewer.setEmailVerified(true);
                reviewer.setEnabled(true);
                reviewer.setTwoFactorStatus(TwoFactorStatus.DISABLED);
                reviewer.setRequiresAdminSetup(false);
                reviewer.setEmailHash(emailHash);

                return userRepository.save(reviewer);
        }

        private record ReviewSeed(UserInfo user, int rating, String comment, boolean anonymous) {
        }

        private String generateUniqueSeedSku(String name, ProductBrand brand, ProductCategory category) {
                String categoryPrefix = category != null ? toSkuToken(category.getName()) : "GEN";
                String brandPrefix = brand != null ? toSkuToken(brand.getName()) : "BRAND";
                String nameToken = toSkuToken(name);

                if (categoryPrefix.length() > 4) {
                        categoryPrefix = categoryPrefix.substring(0, 4);
                }
                if (brandPrefix.length() > 4) {
                        brandPrefix = brandPrefix.substring(0, 4);
                }
                if (nameToken.length() > 28) {
                        nameToken = nameToken.substring(0, 28);
                }

                String baseSku = categoryPrefix + "-" + brandPrefix + "-" + nameToken;
                String skuCandidate = baseSku;
                int suffix = 2;

                while (productRepository.findBySkuIgnoreCase(skuCandidate).isPresent()) {
                        skuCandidate = baseSku + "-" + suffix;
                        suffix++;
                }

                return skuCandidate;
        }

        private String toSkuToken(String input) {
                if (input == null || input.isBlank()) {
                        return "ITEM";
                }

                String ascii = Normalizer.normalize(input, Normalizer.Form.NFD)
                                .replaceAll("\\p{M}+", "");

                String cleaned = ascii.toUpperCase(Locale.ROOT)
                                .replaceAll("[^A-Z0-9]+", "-")
                                .replaceAll("^-+|-+$", "")
                                .replaceAll("-+", "-");

                return cleaned.isBlank() ? "ITEM" : cleaned;
        }

        private void markRandomProductsOutOfStock() {
                List<Product> products = new ArrayList<>(productRepository.findAll());
                if (products.isEmpty()) {
                        return;
                }

                int upperBound = Math.min(MAX_OUT_OF_STOCK_PRODUCTS, products.size());
                int lowerBound = Math.min(MIN_OUT_OF_STOCK_PRODUCTS, upperBound);
                int targetCount = lowerBound == upperBound
                                ? lowerBound
                                : lowerBound + seedRandom.nextInt(upperBound - lowerBound + 1);

                Collections.shuffle(products, seedRandom);
                List<Product> outOfStockProducts = products.subList(0, targetCount);

                List<String> names = new ArrayList<>();
                for (Product product : outOfStockProducts) {
                        product.setQuantity(0);
                        names.add(product.getName());
                }

                productRepository.saveAll(outOfStockProducts);
                System.out.println("   ⚠️ Marked " + targetCount + " products as out of stock: "
                                + String.join(", ", names));
        }

        private void seedUsers() {
                System.out.println("👤 Seeding default test users...");

                // Regular test User (SuperAdminInitializer handles SUPER_ADMIN creation)
                String email = "user@example.com";
                String emailHash = emailHashService.generateEmailHash(email);

                var userOpt = userRepository.findByEmailHash(emailHash);
                if (userOpt.isEmpty()) {
                        UserInfo user = new UserInfo(email,
                                        passwordEncoder.encode("User123!"), List.of("USER"));
                        // Basic profile fields useful for checkout autofill
                        user.setName("Demo User");
                        user.setFirstName("Demo");
                        user.setLastName("User");

                        // Example profile picture path (optional)
                        user.setProfilePicture("/api/files/profile-demo.jpg");

                        user.setEmailVerified(true);
                        user.setEnabled(true);
                        user.setTwoFactorStatus(TwoFactorStatus.DISABLED);
                        // Default admin tier for regular user is USER (already set in constructor)
                        user.setRequiresAdminSetup(false);
                        // Set email hash for O(1) lookup
                        user.setEmailHash(emailHash);

                        // Prefill shipping and billing addresses so checkout can autofill
                        ShippingAddress shipping = new ShippingAddress(
                                        "Demo", // firstName
                                        "User", // lastName
                                        "123 Demo Street", // addressLine1
                                        "Apt 4B", // addressLine2
                                        "Helsinki", // city
                                        "Uusimaa", // state
                                        "00100", // postalCode
                                        "FI", // country (ISO alpha-2)
                                        "+358401234567" // phone
                        );

                        ShippingAddress billing = new ShippingAddress(
                                        "Demo",
                                        "User",
                                        "123 Demo Street",
                                        "Apt 4B",
                                        "Helsinki",
                                        "Uusimaa",
                                        "00100",
                                        "FI",
                                        "+358401234567");
                        user.setShippingAddress(shipping);
                        user.setBillingAddress(billing);

                        userRepository.save(user);
                        System.out.println(
                                        "   ✓ Default test user ready (user@example.com as USER) with addresses.");
                } else {
                        System.out.println(
                                        "   ✓ Default test user already exists (user@example.com as USER).");
                }
        }

        private List<String> getTwoRandomUploadImages() {
                List<String> images = List.of(
                                "1-400x400.jpg",
                                "2-400x400.jpg",
                                "82-400x400.jpg",
                                "121-400x400.jpg",
                                "198-400x400.jpg",
                                "367-400x400.jpg",
                                "372-400x400.jpg",
                                "510-400x400.jpg",
                                "521-400x400.jpg",
                                "599-400x400.jpg",
                                "641-400x400.jpg",
                                "645-400x400.jpg",
                                "665-400x400.jpg",
                                "683-400x400.jpg",
                                "701-400x400.jpg",
                                "705-400x400.jpg",
                                "795-400x400.jpg",
                                "803-400x400.jpg",
                                "834-400x400.jpg",
                                "861-400x400.jpg",
                                "867-400x400.jpg",
                                "886-400x400.jpg",
                                "946-400x400.jpg",
                                "1000-400x400.jpg",
                                "1008-400x400.jpg",
                                "1029-400x400.jpg",
                                "1037-400x400.jpg",
                                "1048-400x400.jpg",
                                "1075-400x400.jpg");
                List<String> imageUrls = new ArrayList<>();
                for (String filename : images) {
                        imageUrls.add("/api/files/" + filename);
                }
                Random rand = new Random();
                int first = rand.nextInt(imageUrls.size());
                int second;
                do {
                        second = rand.nextInt(imageUrls.size());
                } while (second == first);
                return List.of(imageUrls.get(first), imageUrls.get(second));
        }
}
