package lk.syntaurix.classkit.config;

import lk.syntaurix.classkit.entity.AttributeDefinition;
import lk.syntaurix.classkit.entity.BooklistRequest;
import lk.syntaurix.classkit.entity.Brand;
import lk.syntaurix.classkit.entity.Category;
import lk.syntaurix.classkit.entity.CmsContent;
import lk.syntaurix.classkit.entity.CourierPartner;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.CustomerAddress;
import lk.syntaurix.classkit.entity.DeliveryZone;
import lk.syntaurix.classkit.entity.Kit;
import lk.syntaurix.classkit.entity.KitAlternativeOption;
import lk.syntaurix.classkit.entity.KitItem;
import lk.syntaurix.classkit.entity.Order;
import lk.syntaurix.classkit.entity.OrderItem;
import lk.syntaurix.classkit.entity.OrderPayment;
import lk.syntaurix.classkit.entity.Parcel;
import lk.syntaurix.classkit.entity.ParcelItem;
import lk.syntaurix.classkit.entity.Product;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.entity.StaffUser;
import lk.syntaurix.classkit.entity.TrackingEvent;
import lk.syntaurix.classkit.enums.AttributeValueType;
import lk.syntaurix.classkit.enums.BooklistStatus;
import lk.syntaurix.classkit.enums.CmsContentType;
import lk.syntaurix.classkit.enums.ContentPublishStatus;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.enums.ParcelStatus;
import lk.syntaurix.classkit.enums.PaymentMethod;
import lk.syntaurix.classkit.enums.PaymentStatus;
import lk.syntaurix.classkit.enums.StaffRole;
import lk.syntaurix.classkit.enums.TrackingEventSource;
import lk.syntaurix.classkit.repo.AttributeDefinitionRepository;
import lk.syntaurix.classkit.repo.BooklistRequestRepository;
import lk.syntaurix.classkit.repo.BrandRepository;
import lk.syntaurix.classkit.repo.CategoryRepository;
import lk.syntaurix.classkit.repo.CmsContentRepository;
import lk.syntaurix.classkit.repo.CourierPartnerRepository;
import lk.syntaurix.classkit.repo.CustomerAddressRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.DeliveryZoneRepository;
import lk.syntaurix.classkit.repo.KitRepository;
import lk.syntaurix.classkit.repo.OrderPaymentRepository;
import lk.syntaurix.classkit.repo.OrderRepository;
import lk.syntaurix.classkit.repo.ProductRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.StaffUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapAndDemoSeeder implements CommandLineRunner {

    private final AppProperties appProperties;
    private final StaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final ProductRepository productRepository;
    private final ProductSkuRepository skuRepository;
    private final KitRepository kitRepository;
    private final DeliveryZoneRepository deliveryZoneRepository;
    private final CourierPartnerRepository courierPartnerRepository;
    private final CmsContentRepository cmsContentRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final BooklistRequestRepository booklistRequestRepository;

    @Override
    @Transactional
    public void run(String... args) {
        bootstrapOwner();
        if (appProperties.getSeed().isDemoData() && categoryRepository.count() == 0) {
            seedDemoData();
        }
        if (appProperties.getSeed().isDemoData()) {
            ensureSpecCatalogData();
        }
    }

    private void ensureSpecCatalogData() {
        // Ensure all 10 brands + logos
        ensureBrand("atlas", "Atlas", "Sri Lanka", "/images/brands/atlas.jpg");
        ensureBrand("weerodara", "Weerodara", "Sri Lanka", null);
        ensureBrand("richard", "Richard", "Sri Lanka", "/images/brands/richard.png");
        ensureBrand("school-mate", "School Mate", "Sri Lanka", "/images/brands/school-mate.png");
        ensureBrand("promate", "ProMate", "Sri Lanka", "/images/brands/promate.png");
        ensureBrand("leed", "LeEd", "Sri Lanka", "/images/brands/leed.png");
        ensureBrand("faber-castell", "Faber-Castell", "Germany", "/images/brands/faber-castell.png");
        ensureBrand("nataraj", "Nataraj", "India", "/images/brands/nataraj.png");
        ensureBrand("maped", "Maped", "France", "/images/brands/maped.png");
        ensureBrand("homerun", "Homerun", "Sri Lanka", "/images/brands/homerun.png");
        ensureBrand("ten", "TEN", "Sri Lanka", "/images/brands/ten.png");

        // Ensure 4 spec categories
        categoryRepository.findBySlug("writing-supplies").orElseGet(() ->
                categoryRepository.save(Category.builder()
                        .slug("writing-supplies").nameEn("Writing Supplies").nameSi("ලිවීමේ උපකරණ")
                        .descriptionEn("Pens, pencils, erasers, sharpeners, and rulers.")
                        .descriptionSi("පෑන්, පැන්සල්, මකන, කටර් සහ අඩිරූල්.")
                        .imageUrl("/images/classkit/classroom-stationery.jpg").displayOrder(2).active(true).build()));
        categoryRepository.findBySlug("art-and-craft").orElseGet(() ->
                categoryRepository.save(Category.builder()
                        .slug("art-and-craft").nameEn("Art & Craft").nameSi("චිත්‍ර හා අත්කම්")
                        .descriptionEn("Crayons, pastels, drawing materials, and craft supplies.")
                        .descriptionSi("පාට කූරු, පැස්ටල්, චිත්‍ර කඩදාසි සහ අත්කම් ද්‍රව්‍ය.")
                        .imageUrl("/images/classkit/crayons-art.jpg").displayOrder(3).active(true).build()));
        categoryRepository.findBySlug("activity-books").orElseGet(() ->
                categoryRepository.save(Category.builder()
                        .slug("activity-books").nameEn("Activity Books").nameSi("ක්‍රියාකාරකම් පොත්")
                        .descriptionEn("Colouring, early learning, and letter-writing books.")
                        .descriptionSi("වර්ණ ගැන්වීමේ, මුල් ඉගෙනුම් සහ අකුරු ලිවීමේ පොත්.")
                        .imageUrl("/images/classkit/preschool.jpg").displayOrder(4).active(true).build()));

        // Ensure Grade 3, Grade 4, Grade 5 packs exist if only Preschool..Grade 2 were seeded
        var allSkus = skuRepository.findAll();
        if (!allSkus.isEmpty()) {
            ProductSku fallbackSku = allSkus.get(0);
            ensureKit("grade-3-school-pack", "GRADE_3", "Grade 3 school pack", "3 ශ්‍රේණියේ පාසල් කට්ටලය",
                    "Complete Grade 3 school books and stationery pack.", "3 ශ්‍රේණිය සඳහා අංගසම්පූර්ණ පාසල් පොත් සහ ලිපිද්‍රව්‍ය කට්ටලය.",
                    new BigDecimal("3590.00"), "/images/classkit/grade-2.jpg", 4, fallbackSku);
            ensureKit("grade-4-school-pack", "GRADE_4", "Grade 4 school pack", "4 ශ්‍රේණියේ පාසල් කට්ටලය",
                    "Complete Grade 4 school books, ruler set, and stationery pack.", "4 ශ්‍රේණිය සඳහා අංගසම්පූර්ණ පාසල් පොත් සහ ලිපිද්‍රව්‍ය කට්ටලය.",
                    new BigDecimal("3790.00"), "/images/classkit/grade-1.jpg", 5, fallbackSku);
            ensureKit("grade-5-school-pack", "GRADE_5", "Grade 5 school pack", "5 ශ්‍රේණියේ පාසල් කට්ටලය",
                    "Scholarship-ready Grade 5 books, pens, and geometry essentials.", "5 ශ්‍රේණිය සඳහා අංගසම්පූර්ණ පාසල් පොත් සහ ලිපිද්‍රව්‍ය කට්ටලය.",
                    new BigDecimal("3990.00"), "/images/classkit/branded-school-hamper.jpg", 6, fallbackSku);
        }
    }

    private void ensureBrand(String slug, String name, String country, String logoUrl) {
        Brand b = brandRepository.findBySlug(slug).orElseGet(() ->
                Brand.builder().slug(slug).name(name).country(country).active(true).build());
        if (logoUrl != null && (b.getLogoUrl() == null || b.getLogoUrl().isBlank())) {
            b.setLogoUrl(logoUrl);
        }
        brandRepository.save(b);
    }

    private void ensureKit(String slug, String gradeCode, String titleEn, String titleSi,
                           String descEn, String descSi, BigDecimal price, String imageUrl, int order, ProductSku sku) {
        if (kitRepository.findBySlug(slug).isPresent()) return;
        Kit kit = Kit.builder()
                .slug(slug).gradeCode(gradeCode).titleEn(titleEn).titleSi(titleSi)
                .descriptionEn(descEn).descriptionSi(descSi)
                .priceLkr(price).imageUrl(imageUrl).displayOrder(order).published(true).build();
        kit.getItems().add(KitItem.builder()
                .kit(kit).defaultSku(sku).quantity(4)
                .slotLabelEn("Exercise books & classroom stationery").slotLabelSi("අභ්‍යාස පොත් සහ ලිපිද්‍රව්‍ය")
                .displayOrder(1).build());
        kitRepository.save(kit);
    }

    private void bootstrapOwner() {
        if (!appProperties.getAdmin().isBootstrapEnabled()) return;
        String username = appProperties.getAdmin().getBootstrapUsername();
        String password = appProperties.getAdmin().getBootstrapPassword();
        if (username == null || username.isBlank() || password == null || password.isBlank()) return;

        String clean = username.trim().toLowerCase();
        if (staffUserRepository.findByUsername(clean).isEmpty()) {
            staffUserRepository.save(StaffUser.builder()
                    .username(clean)
                    .fullName(appProperties.getAdmin().getBootstrapFullName())
                    .passwordHash(passwordEncoder.encode(password))
                    .roles(Set.of(StaffRole.OWNER, StaffRole.CATALOGUE, StaffRole.FULFILMENT, StaffRole.SUPPORT))
                    .active(true)
                    .build());
            log.info("Bootstrapped initial owner account: {}", clean);
        }
    }

    private void seedDemoData() {
        log.info("Seeding local ClassKit demo catalogue, kits, zones, and sample order...");

        Brand atlas = brandRepository.save(Brand.builder().slug("atlas").name("Atlas").country("Sri Lanka").active(true).build());
        Brand weerodara = brandRepository.save(Brand.builder().slug("weerodara").name("Weerodara").country("Sri Lanka").active(true).build());
        Brand faber = brandRepository.save(Brand.builder().slug("faber-castell").name("Faber-Castell").country("Germany").active(true).build());
        Brand staedtler = brandRepository.save(Brand.builder().slug("staedtler").name("Staedtler").country("Germany").active(true).build());
        Brand dsi = brandRepository.save(Brand.builder().slug("dsi").name("DSI").country("Sri Lanka").active(true).build());

        Category catBooks = categoryRepository.save(Category.builder()
                .slug("exercise-books").nameEn("Exercise Books").nameSi("අභ්‍යාස පොත්")
                .descriptionEn("Single-ruled, square-ruled, and CR exercise books for every grade.")
                .descriptionSi("සෑම ශ්‍රේණියක් සඳහාම තනි රූල්, කොටු රූල් සහ CR අභ්‍යාස පොත්.")
                .imageUrl("/images/classkit/classroom-stationery.jpg").displayOrder(1).active(true).build());
        Category catPencils = categoryRepository.save(Category.builder()
                .slug("pencils").nameEn("Pencils & Writing").nameSi("පැන්සල් සහ ලිවීමේ උපකරණ")
                .descriptionEn("HB and 2B graphite pencils, singles and classroom packs.")
                .descriptionSi("HB සහ 2B පැන්සල්, තනි සහ පැක් වශයෙන්.")
                .imageUrl("/images/classkit/classroom-stationery.jpg").displayOrder(2).active(true).build());
        Category catCrayons = categoryRepository.save(Category.builder()
                .slug("crayons").nameEn("Crayons & Art").nameSi("පාට පැන්සල් සහ චිත්‍ර")
                .descriptionEn("Wax crayons and colouring sets for preschool and primary art.")
                .descriptionSi("පෙර පාසල් සහ ප්‍රාථමික චිත්‍ර සඳහා පාට කූරු.")
                .imageUrl("/images/classkit/preschool.jpg").displayOrder(3).active(true).build());
        Category catBags = categoryRepository.save(Category.builder()
                .slug("school-bags").nameEn("School Bags").nameSi("පාසල් බෑග්")
                .descriptionEn("Durable Sri Lankan school backpacks sized for primary and upper grades.")
                .descriptionSi("ප්‍රාථමික සහ ඉහළ ශ්‍රේණි සඳහා ශක්තිමත් පාසල් බෑග්.")
                .imageUrl("/images/classkit/grade-2.jpg").displayOrder(4).active(true).build());

        // Attribute templates
        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catBooks).code("size").labelEn("Size").labelSi("ප්‍රමාණය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("A5,B5,A4").displayOrder(1).requiredForVariant(true).filterable(true).build());
        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catBooks).code("ruling").labelEn("Ruling").labelSi("රූල් වර්ගය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("Single Ruled,Square Ruled,Blank").displayOrder(2).requiredForVariant(true).filterable(true).build());
        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catBooks).code("pages").labelEn("Pages").labelSi("පිටු ගණන")
                .valueType(AttributeValueType.SELECT).unit("pages").allowedChoicesCsv("40,80,120,160").displayOrder(3).requiredForVariant(true).filterable(true).build());

        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catPencils).code("grade").labelEn("Lead Grade").labelSi("පැන්සල් ශ්‍රේණිය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("HB,2B").displayOrder(1).requiredForVariant(true).filterable(true).build());
        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catPencils).code("pack_size").labelEn("Pack Size").labelSi("පැක් ප්‍රමාණය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("Single,Pack of 12").displayOrder(2).requiredForVariant(true).filterable(true).build());

        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catCrayons).code("colours").labelEn("Colour Count").labelSi("වර්ණ ගණන")
                .valueType(AttributeValueType.SELECT).unit("colours").allowedChoicesCsv("12,24").displayOrder(1).requiredForVariant(true).filterable(true).build());

        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catBags).code("size").labelEn("Bag Size").labelSi("බෑග් ප්‍රමාණය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("Small,Medium,Large").displayOrder(1).requiredForVariant(true).filterable(true).build());
        attributeDefinitionRepository.save(AttributeDefinition.builder()
                .category(catBags).code("colour").labelEn("Colour").labelSi("වර්ණය")
                .valueType(AttributeValueType.SELECT).allowedChoicesCsv("Navy Blue,Forest Green").displayOrder(2).requiredForVariant(true).filterable(true).build());

        // Products & SKUs
        Product exBook = productRepository.save(Product.builder()
                .slug("school-exercise-book").category(catBooks)
                .titleEn("School Exercise Book").titleSi("පාසල් අභ්‍යාස පොත")
                .descriptionEn("70gsm wood-free bright paper exercise books approved for Sri Lankan school syllabi.")
                .descriptionSi("ශ්‍රී ලංකා පාසල් විෂය නිර්දේශයට අනුමත 70gsm උසස් තත්ත්වයේ කඩදාසි අභ්‍යාස පොත්.")
                .specsEn("70gsm bright paper • Durable laminated cover • Stitched spine")
                .specsSi("70gsm කඩදාසි • ශක්තිමත් කවරය")
                .primaryImageUrl("/images/classkit/classroom-stationery.jpg")
                .featured(true).published(true).build());

        ProductSku atlas40 = skuRepository.save(ProductSku.builder()
                .product(exBook).brand(atlas).skuCode("EX-ATL-A5-SR-40")
                .combinationKey(atlas.getId() + ":pages=40|ruling=Single Ruled|size=A5")
                .variantLabel("Atlas • A5 • Single Ruled • 40 Pages")
                .priceLkr(new BigDecimal("140.00")).physicalStock(80).reservedStock(0).lowStockThreshold(10).active(true)
                .options(Map.of("size", "A5", "ruling", "Single Ruled", "pages", "40")).build());
        ProductSku atlas80 = skuRepository.save(ProductSku.builder()
                .product(exBook).brand(atlas).skuCode("EX-ATL-A5-SR-80")
                .combinationKey(atlas.getId() + ":pages=80|ruling=Single Ruled|size=A5")
                .variantLabel("Atlas • A5 • Single Ruled • 80 Pages")
                .priceLkr(new BigDecimal("240.00")).physicalStock(60).reservedStock(0).lowStockThreshold(10).active(true)
                .options(Map.of("size", "A5", "ruling", "Single Ruled", "pages", "80")).build());
        ProductSku weero80 = skuRepository.save(ProductSku.builder()
                .product(exBook).brand(weerodara).skuCode("EX-WEE-A5-SQ-80")
                .combinationKey(weerodara.getId() + ":pages=80|ruling=Square Ruled|size=A5")
                .variantLabel("Weerodara • A5 • Square Ruled • 80 Pages")
                .priceLkr(new BigDecimal("230.00")).physicalStock(45).reservedStock(0).lowStockThreshold(10).active(true)
                .options(Map.of("size", "A5", "ruling", "Square Ruled", "pages", "80")).build());
        skuRepository.save(ProductSku.builder()
                .product(exBook).brand(weerodara).skuCode("EX-WEE-A5-SQ-120")
                .combinationKey(weerodara.getId() + ":pages=120|ruling=Square Ruled|size=A5")
                .variantLabel("Weerodara • A5 • Square Ruled • 120 Pages")
                .priceLkr(new BigDecimal("320.00")).physicalStock(30).reservedStock(0).lowStockThreshold(8).active(true)
                .options(Map.of("size", "A5", "ruling", "Square Ruled", "pages", "120")).build());

        Product pencils = productRepository.save(Product.builder()
                .slug("graphite-school-pencil").category(catPencils)
                .titleEn("Graphite School Pencil").titleSi("පාසල් පැන්සල්")
                .descriptionEn("Break-resistant hexagonal wooden pencils for neat handwriting and drawing.")
                .descriptionSi("පැහැදිලි අත්අකුරු සහ චිත්‍ර ඇඳීම සඳහා ශක්තිමත් පැන්සල්.")
                .specsEn("Easy-sharpen cedar wood • Non-toxic lacquer")
                .specsSi("ලෙහෙසියෙන් උල් කළ හැකි ලී • ආරක්ෂිත වර්ණ")
                .primaryImageUrl("/images/classkit/grade-1.jpg")
                .featured(true).published(true).build());

        ProductSku atlasHbSingle = skuRepository.save(ProductSku.builder()
                .product(pencils).brand(atlas).skuCode("PEN-ATL-HB-1")
                .combinationKey(atlas.getId() + ":grade=HB|pack_size=Single")
                .variantLabel("Atlas • HB • Single")
                .priceLkr(new BigDecimal("60.00")).physicalStock(120).reservedStock(0).lowStockThreshold(15).active(true)
                .options(Map.of("grade", "HB", "pack_size", "Single")).build());
        skuRepository.save(ProductSku.builder()
                .product(pencils).brand(atlas).skuCode("PEN-ATL-HB-12")
                .combinationKey(atlas.getId() + ":grade=HB|pack_size=Pack of 12")
                .variantLabel("Atlas • HB • Pack of 12")
                .priceLkr(new BigDecimal("680.00")).physicalStock(40).reservedStock(0).lowStockThreshold(5).active(true)
                .options(Map.of("grade", "HB", "pack_size", "Pack of 12")).build());
        skuRepository.save(ProductSku.builder()
                .product(pencils).brand(staedtler).skuCode("PEN-STA-2B-1")
                .combinationKey(staedtler.getId() + ":grade=2B|pack_size=Single")
                .variantLabel("Staedtler • 2B • Single")
                .priceLkr(new BigDecimal("110.00")).physicalStock(50).reservedStock(0).lowStockThreshold(10).active(true)
                .options(Map.of("grade", "2B", "pack_size", "Single")).build());
        skuRepository.save(ProductSku.builder()
                .product(pencils).brand(staedtler).skuCode("PEN-STA-2B-12")
                .combinationKey(staedtler.getId() + ":grade=2B|pack_size=Pack of 12")
                .variantLabel("Staedtler • 2B • Pack of 12")
                .priceLkr(new BigDecimal("1250.00")).physicalStock(0).reservedStock(0).lowStockThreshold(5).active(true)
                .options(Map.of("grade", "2B", "pack_size", "Pack of 12")).build());

        Product crayons = productRepository.save(Product.builder()
                .slug("wax-crayons-set").category(catCrayons)
                .titleEn("Wax Crayons Set").titleSi("පාට කූරු කට්ටලය")
                .descriptionEn("Smooth, vibrant non-toxic wax crayons for preschool and primary classrooms.")
                .descriptionSi("පෙර පාසල් සහ ප්‍රාථමික ශ්‍රේණි සඳහා විෂ රහිත පාට කූරු.")
                .primaryImageUrl("/images/classkit/preschool.jpg")
                .featured(true).published(true).build());

        ProductSku atlasCrayon12 = skuRepository.save(ProductSku.builder()
                .product(crayons).brand(atlas).skuCode("CRY-ATL-12")
                .combinationKey(atlas.getId() + ":colours=12")
                .variantLabel("Atlas • 12 Colours")
                .priceLkr(new BigDecimal("380.00")).physicalStock(40).reservedStock(0).lowStockThreshold(6).active(true)
                .options(Map.of("colours", "12")).build());
        skuRepository.save(ProductSku.builder()
                .product(crayons).brand(faber).skuCode("CRY-FAB-24")
                .combinationKey(faber.getId() + ":colours=24")
                .variantLabel("Faber-Castell • 24 Colours")
                .priceLkr(new BigDecimal("950.00")).physicalStock(25).reservedStock(0).lowStockThreshold(5).active(true)
                .options(Map.of("colours", "24")).build());

        Product bags = productRepository.save(Product.builder()
                .slug("dsi-school-backpack").category(catBags)
                .titleEn("DSI School Backpack").titleSi("DSI පාසල් බෑගය")
                .descriptionEn("Water-resistant padded school backpack with bottle pockets and reinforced stitching.")
                .descriptionSi("ජල ප්‍රතිරෝධී ශක්තිමත් පාසල් බෑගය.")
                .primaryImageUrl("/images/classkit/grade-2.jpg")
                .featured(true).published(true).build());

        skuRepository.save(ProductSku.builder()
                .product(bags).brand(dsi).skuCode("BAG-DSI-MED-NAVY")
                .combinationKey(dsi.getId() + ":colour=Navy Blue|size=Medium")
                .variantLabel("DSI • Medium • Navy Blue")
                .priceLkr(new BigDecimal("4850.00")).physicalStock(15).reservedStock(0).lowStockThreshold(3).active(true)
                .options(Map.of("size", "Medium", "colour", "Navy Blue")).build());
        skuRepository.save(ProductSku.builder()
                .product(bags).brand(dsi).skuCode("BAG-DSI-LRG-GREEN")
                .combinationKey(dsi.getId() + ":colour=Forest Green|size=Large")
                .variantLabel("DSI • Large • Forest Green")
                .priceLkr(new BigDecimal("5600.00")).physicalStock(10).reservedStock(0).lowStockThreshold(3).active(true)
                .options(Map.of("size", "Large", "colour", "Forest Green")).build());

        Product activityBook = productRepository.save(Product.builder()
                .slug("preschool-activity-book").category(catBooks)
                .titleEn("Preschool Activity Book").titleSi("පෙර පාසල් ක්‍රියාකාරකම් පොත")
                .descriptionEn("Early-learning alphabet, numbers, and shapes workbook.")
                .descriptionSi("අකුරු, ඉලක්කම් සහ හැඩතල පුහුණු පොත.")
                .primaryImageUrl("/images/classkit/preschool.jpg")
                .featured(false).published(true).build());

        ProductSku actSi = skuRepository.save(ProductSku.builder()
                .product(activityBook).brand(weerodara).skuCode("ACT-WEE-SI")
                .combinationKey(weerodara.getId() + ":pages=40|ruling=Blank|size=A4")
                .variantLabel("Weerodara • Sinhala Medium")
                .priceLkr(new BigDecimal("420.00")).physicalStock(35).reservedStock(0).lowStockThreshold(5).active(true)
                .options(Map.of("size", "A4", "ruling", "Blank", "pages", "40")).build());
        ProductSku actEn = skuRepository.save(ProductSku.builder()
                .product(activityBook).brand(atlas).skuCode("ACT-ATL-EN")
                .combinationKey(atlas.getId() + ":pages=40|ruling=Blank|size=A4")
                .variantLabel("Atlas • English Medium")
                .priceLkr(new BigDecimal("450.00")).physicalStock(30).reservedStock(0).lowStockThreshold(5).active(true)
                .options(Map.of("size", "A4", "ruling", "Blank", "pages", "40")).build());

        // School Kits (Preschool, Grade 1, Grade 2)
        Kit preschoolKit = Kit.builder()
                .slug("preschool-starter-kit").gradeCode("PRESCHOOL")
                .titleEn("Preschool Starter Kit").titleSi("පෙර පාසල් ආරම්භක කට්ටලය")
                .descriptionEn("Chunky crayons, blank drawing books, HB pencil, and your choice of activity book medium.")
                .descriptionSi("පාට කූරු, චිත්‍ර පොත් සහ ඔබ තෝරන මාධ්‍යයෙන් ක්‍රියාකාරකම් පොත.")
                .priceLkr(new BigDecimal("1250.00")).imageUrl("/images/classkit/preschool.jpg")
                .displayOrder(1).published(true).build();
        KitItem preAct = KitItem.builder()
                .kit(preschoolKit).defaultSku(actSi).quantity(1)
                .slotLabelEn("Preschool Activity Book").slotLabelSi("ක්‍රියාකාරකම් පොත")
                .configurable(true).displayOrder(1).build();
        preAct.getAlternatives().add(KitAlternativeOption.builder()
                .kitItem(preAct).sku(actSi).optionLabelEn("Sinhala Medium").optionLabelSi("සිංහල මාධ්‍යය").build());
        preAct.getAlternatives().add(KitAlternativeOption.builder()
                .kitItem(preAct).sku(actEn).optionLabelEn("English Medium").optionLabelSi("ඉංග්‍රීසි මාධ්‍යය").build());
        preschoolKit.getItems().add(preAct);
        preschoolKit.getItems().add(KitItem.builder()
                .kit(preschoolKit).defaultSku(atlasCrayon12).quantity(1)
                .slotLabelEn("12-Colour Wax Crayons").slotLabelSi("වර්ණ 12 පාට කූරු").configurable(false).displayOrder(2).build());
        preschoolKit.getItems().add(KitItem.builder()
                .kit(preschoolKit).defaultSku(atlasHbSingle).quantity(2)
                .slotLabelEn("HB Pencils").slotLabelSi("HB පැන්සල්").configurable(false).displayOrder(3).build());
        kitRepository.save(preschoolKit);

        Kit grade1Kit = Kit.builder()
                .slug("grade-1-essential-kit").gradeCode("GRADE_1")
                .titleEn("Grade 1 Essential Kit").titleSi("1 ශ්‍රේණියේ අත්‍යවශ්‍ය කට්ටලය")
                .descriptionEn("Complete Grade 1 pack with 40-page single-ruled books, square-ruled books, HB pencils, and crayons.")
                .descriptionSi("1 ශ්‍රේණිය සඳහා තනි රූල්, කොටු රූල් පොත්, HB පැන්සල් සහ පාට කූරු.")
                .priceLkr(new BigDecimal("1490.00")).imageUrl("/images/classkit/grade-1.jpg")
                .displayOrder(2).published(true).build();
        grade1Kit.getItems().add(KitItem.builder().kit(grade1Kit).defaultSku(atlas40).quantity(4)
                .slotLabelEn("40-Page Single Ruled Books").slotLabelSi("පිටු 40 තනි රූල් පොත්").displayOrder(1).build());
        grade1Kit.getItems().add(KitItem.builder().kit(grade1Kit).defaultSku(weero80).quantity(2)
                .slotLabelEn("80-Page Square Ruled Books").slotLabelSi("පිටු 80 කොටු රූල් පොත්").displayOrder(2).build());
        grade1Kit.getItems().add(KitItem.builder().kit(grade1Kit).defaultSku(atlasHbSingle).quantity(4)
                .slotLabelEn("HB Pencils").slotLabelSi("HB පැන්සල්").displayOrder(3).build());
        grade1Kit.getItems().add(KitItem.builder().kit(grade1Kit).defaultSku(atlasCrayon12).quantity(1)
                .slotLabelEn("12-Colour Crayons").slotLabelSi("වර්ණ 12 පාට කූරු").displayOrder(4).build());
        kitRepository.save(grade1Kit);

        Kit grade2Kit = Kit.builder()
                .slug("grade-2-complete-kit").gradeCode("GRADE_2")
                .titleEn("Grade 2 Complete Kit").titleSi("2 ශ්‍රේණියේ සම්පූර්ණ කට්ටලය")
                .descriptionEn("80-page single-ruled and square-ruled books, HB pencils, and crayons for Grade 2.")
                .descriptionSi("2 ශ්‍රේණිය සඳහා පිටු 80 පොත්, පැන්සල් සහ පාට කූරු.")
                .priceLkr(new BigDecimal("1980.00")).imageUrl("/images/classkit/grade-2.jpg")
                .displayOrder(3).published(true).build();
        grade2Kit.getItems().add(KitItem.builder().kit(grade2Kit).defaultSku(atlas80).quantity(4)
                .slotLabelEn("80-Page Single Ruled Books").slotLabelSi("පිටු 80 තනි රූල් පොත්").displayOrder(1).build());
        grade2Kit.getItems().add(KitItem.builder().kit(grade2Kit).defaultSku(weero80).quantity(2)
                .slotLabelEn("80-Page Square Ruled Books").slotLabelSi("පිටු 80 කොටු රූල් පොත්").displayOrder(2).build());
        grade2Kit.getItems().add(KitItem.builder().kit(grade2Kit).defaultSku(atlasHbSingle).quantity(4)
                .slotLabelEn("HB Pencils").slotLabelSi("HB පැන්සල්").displayOrder(3).build());
        kitRepository.save(grade2Kit);

        // Delivery zones & couriers
        deliveryZoneRepository.save(DeliveryZone.builder()
                .code("COLOMBO").nameEn("Colombo & Suburbs").nameSi("කොළඹ සහ තදාසන්න ප්‍රදේශ")
                .districtsCsv("Colombo").feeLkr(new BigDecimal("350.00"))
                .freeShippingThresholdLkr(new BigDecimal("5000.00")).estimatedDaysMin(1).estimatedDaysMax(2).active(true).build());
        deliveryZoneRepository.save(DeliveryZone.builder()
                .code("WESTERN").nameEn("Western Province").nameSi("බස්නාහිර පළාත")
                .districtsCsv("Gampaha,Kalutara").feeLkr(new BigDecimal("450.00"))
                .freeShippingThresholdLkr(new BigDecimal("6500.00")).estimatedDaysMin(1).estimatedDaysMax(3).active(true).build());
        deliveryZoneRepository.save(DeliveryZone.builder()
                .code("ISLANDWIDE").nameEn("Islandwide Sri Lanka").nameSi("දිවයින පුරා")
                .districtsCsv("Kandy,Galle,Matara,Kurunegala,Gampaha,Kalutara,Colombo,Jaffna,Anuradhapura,Ratnapura")
                .feeLkr(new BigDecimal("600.00")).freeShippingThresholdLkr(new BigDecimal("8500.00"))
                .estimatedDaysMin(2).estimatedDaysMax(5).active(true).build());

        courierPartnerRepository.save(CourierPartner.builder().code("PROMPT_XPRESS").name("Prompt Xpress").supportsCod(true).supportsLabelPrint(false).active(true).build());
        courierPartnerRepository.save(CourierPartner.builder().code("CERTIS").name("Certis Courier").supportsCod(true).supportsLabelPrint(false).active(true).build());
        courierPartnerRepository.save(CourierPartner.builder().code("CLASSKIT_DIRECT").name("ClassKit Direct").supportsCod(true).supportsLabelPrint(true).active(true).build());

        // CMS content
        cmsContentRepository.save(CmsContent.builder()
                .contentKey("hero-kits").contentType(CmsContentType.HERO_SLIDE).publishStatus(ContentPublishStatus.PUBLISHED)
                .eyebrowEn("Back to school").eyebrowSi("පාසල් වාරයට සූදානම්ද?")
                .titleEn("A bright start to school.").titleSi("පාසලට දීප්තිමත් ආරම්භයක්.")
                .bodyEn("Exercise books, pencils and classroom essentials packed together for their first day.")
                .bodySi("පළමු දිනයට අවශ්‍ය අභ්‍යාස පොත්, පැන්සල් සහ පන්ති කාමර උපකරණ එකම කට්ටලයකින්.")
                .ctaLabelEn("Find your school kit").ctaLabelSi("පාසල් කට්ටලය තෝරන්න").ctaHref("/school-kits")
                .secondaryCtaLabelEn("Shop stationery").secondaryCtaLabelSi("ලිපිද්‍රව්‍ය මිලදී ගන්න").secondaryCtaHref("/shop")
                .imageUrl("/images/classkit/branded-school-hamper.jpg").displayOrder(1).build());

        cmsContentRepository.save(CmsContent.builder()
                .contentKey("hero-stationery").contentType(CmsContentType.HERO_SLIDE).publishStatus(ContentPublishStatus.PUBLISHED)
                .eyebrowEn("Everyday stationery").eyebrowSi("දිනපතා ලිපිද්‍රව්‍ය")
                .titleEn("Trusted Sri Lankan brands.").titleSi("විශ්වාසනීය ශ්‍රී ලාංකික වෙළඳ නාම.")
                .bodyEn("Choose exact page counts, rulings, pencil grades, and packs from Atlas, Weerodara, and Staedtler.")
                .bodySi("Atlas, Weerodara සහ Staedtler වෙතින් නිවැරදි පිටු ගණන සහ රූල් වර්ග තෝරන්න.")
                .ctaLabelEn("Browse catalogue").ctaLabelSi("නාමාවලිය බලන්න").ctaHref("/shop")
                .secondaryCtaLabelEn("School kits").secondaryCtaLabelSi("පාසල් කට්ටල").secondaryCtaHref("/school-kits")
                .imageUrl("/images/classkit/classroom-stationery.jpg").displayOrder(2).build());

        cmsContentRepository.save(CmsContent.builder()
                .contentKey("hero-booklists").contentType(CmsContentType.HERO_SLIDE).publishStatus(ContentPublishStatus.PUBLISHED)
                .eyebrowEn("Custom school booklists").eyebrowSi("පාසල් පොත් ලැයිස්තු")
                .titleEn("Send your list, we pack it.").titleSi("ලැයිස්තුව එවන්න, අපි ඇසුරුම් කරන්නම්.")
                .bodyEn("Upload a photo or PDF of your school booklist and receive an itemised LKR quote to review.")
                .bodySi("පාසල් පොත් ලැයිස්තුවේ ඡායාරූපයක් හෝ PDF එකක් එවා සවිස්තර මිල ගණනක් ලබාගන්න.")
                .ctaLabelEn("Upload booklist").ctaLabelSi("ලැයිස්තුව යොමු කරන්න").ctaHref("/booklists")
                .secondaryCtaLabelEn("How it works").secondaryCtaLabelSi("ක්‍රියා පටිපාටිය").secondaryCtaHref("/shop")
                .imageUrl("/images/classkit/grade-1.jpg").displayOrder(3).build());

        cmsContentRepository.save(CmsContent.builder()
                .contentKey("faq-delivery").contentType(CmsContentType.FAQ).publishStatus(ContentPublishStatus.PUBLISHED)
                .titleEn("How long does islandwide delivery take?").titleSi("දිවයින පුරා බෙදාහැරීමට කොපමණ කාලයක් ගතවේද?")
                .bodyEn("Colombo & suburbs arrive in 1–2 working days. Western Province takes 1–3 days, and other districts 2–5 working days.")
                .bodySi("කොළඹ සහ තදාසන්න ප්‍රදේශවලට වැඩ කරන දින 1–2 කින් ද, දිවයින පුරා දින 2–5 කින් ද ලැබේ.")
                .displayOrder(1).build());

        cmsContentRepository.save(CmsContent.builder()
                .contentKey("faq-booklist").contentType(CmsContentType.FAQ).publishStatus(ContentPublishStatus.PUBLISHED)
                .titleEn("Can I approve substitutes on a custom booklist quote?").titleSi("පොත් ලැයිස්තු මිල ගණනේ විකල්ප අයිතම අනුමත කළ හැකිද?")
                .bodyEn("Yes. Any substitute brand or ruling is clearly marked on the quote so you can approve or request a revision.")
                .bodySi("ඔව්. ඕනෑම විකල්ප අයිතමයක් පැහැදිලිව සටහන් කර ඇති අතර ඔබට එය අනුමත කිරීමට හෝ සංශෝධනයක් ඉල්ලීමට හැකිය.")
                .displayOrder(2).build());

        // Sample Customer + 2-Parcel Order + Sample Booklist
        Customer demoCustomer = customerRepository.save(Customer.builder()
                .mobileNumber("+94771234567").fullName("Nimali Perera")
                .email("nimali@example.lk").preferredLanguage("en").active(true).build());

        addressRepository.save(CustomerAddress.builder()
                .customer(demoCustomer).label("Home").recipientName("Nimali Perera").contactMobile("+94771234567")
                .addressLine1("42 Nawala Road").city("Nugegoda").district("Colombo").postalCode("10250")
                .deliveryNotes("Call on arrival at gate").isDefault(true).build());

        Instant now = Instant.now();
        Order demoOrder = Order.builder()
                .orderNumber("CK-20261129-DEMO01").customer(demoCustomer)
                .status(OrderStatus.PARTIALLY_DELIVERED)
                .paymentStatus(PaymentStatus.COD_PENDING).paymentMethod(PaymentMethod.COD)
                .currency("LKR")
                .subtotalLkr(new BigDecimal("1970.00")).shippingFeeLkr(new BigDecimal("350.00"))
                .discountLkr(BigDecimal.ZERO).totalLkr(new BigDecimal("2320.00"))
                .deliveryRecipientName("Nimali Perera").deliveryContactMobile("+94771234567")
                .deliveryAddressLine1("42 Nawala Road").deliveryCity("Nugegoda").deliveryDistrict("Colombo")
                .deliveryPostalCode("10250").deliveryZoneName("Colombo & Suburbs")
                .estimatedDeliveryDate(LocalDate.now().plusDays(1)).placedAt(now.minusSeconds(86400)).confirmedAt(now.minusSeconds(82800))
                .build();

        OrderItem oi1 = OrderItem.builder()
                .order(demoOrder).itemType("SKU").skuId(grade1Kit.getItems().get(0).getDefaultSku().getId())
                .skuCode("EX-ATL-A5-SR-40").productTitle("School Exercise Book").brandName("Atlas")
                .variantLabel("Atlas • A5 • Single Ruled • 40 Pages")
                .unitPriceLkr(new BigDecimal("140.00")).quantity(5).lineTotalLkr(new BigDecimal("700.00")).allocatedQuantity(5).build();
        OrderItem oi2 = OrderItem.builder()
                .order(demoOrder).itemType("SKU").skuId(atlasCrayon12.getId())
                .skuCode("CRY-ATL-12").productTitle("Wax Crayons Set").brandName("Atlas")
                .variantLabel("Atlas • 12 Colours")
                .unitPriceLkr(new BigDecimal("380.00")).quantity(2).lineTotalLkr(new BigDecimal("760.00")).allocatedQuantity(2).build();
        OrderItem oi3 = OrderItem.builder()
                .order(demoOrder).itemType("SKU").skuId(atlas80.getId())
                .skuCode("EX-ATL-A5-SR-80").productTitle("School Exercise Book").brandName("Atlas")
                .variantLabel("Atlas • A5 • Single Ruled • 80 Pages")
                .unitPriceLkr(new BigDecimal("240.00")).quantity(2).lineTotalLkr(new BigDecimal("480.00")).allocatedQuantity(2).build();
        demoOrder.getItems().add(oi1);
        demoOrder.getItems().add(oi2);
        demoOrder.getItems().add(oi3);

        Parcel p1 = Parcel.builder()
                .parcelNumber("CK-20261129-DEMO01-P1").order(demoOrder).status(ParcelStatus.DELIVERED)
                .courierName("ClassKit Direct").trackingReference("CKD-99012")
                .packedBy("ClassKit Store Owner").packedAt(now.minusSeconds(72000))
                .handedOverAt(now.minusSeconds(60000)).deliveredAt(now.minusSeconds(18000))
                .proofSummary("Signed by Nimali at gate").stockDeducted(true).build();
        p1.getItems().add(ParcelItem.builder().parcel(p1).orderItem(oi1).quantity(5).build());
        p1.getEvents().add(TrackingEvent.builder().parcel(p1).status(ParcelStatus.PACKED)
                .eventTime(now.minusSeconds(72000)).receivedAt(now.minusSeconds(72000)).source(TrackingEventSource.STAFF)
                .summaryEn("Parcel packed and sealed.").summarySi("පාර්සලය ඇසුරුම් කරන ලදී.").build());
        p1.getEvents().add(TrackingEvent.builder().parcel(p1).status(ParcelStatus.HANDED_TO_COURIER)
                .eventTime(now.minusSeconds(60000)).receivedAt(now.minusSeconds(60000)).source(TrackingEventSource.STAFF)
                .summaryEn("Handed over to ClassKit Direct (Ref: CKD-99012).").summarySi("කුරියර් සේවාවට භාර දෙන ලදී.").build());
        p1.getEvents().add(TrackingEvent.builder().parcel(p1).status(ParcelStatus.DELIVERED)
                .eventTime(now.minusSeconds(18000)).receivedAt(now.minusSeconds(18000)).source(TrackingEventSource.STAFF)
                .summaryEn("Delivered to recipient (Signed by Nimali at gate).").summarySi("පාර්සලය ලබාදෙන ලදී.").build());

        Parcel p2 = Parcel.builder()
                .parcelNumber("CK-20261129-DEMO01-P2").order(demoOrder).status(ParcelStatus.IN_TRANSIT)
                .courierName("Prompt Xpress").trackingReference("PX-44210")
                .packedBy("ClassKit Store Owner").packedAt(now.minusSeconds(36000))
                .handedOverAt(now.minusSeconds(24000)).stockDeducted(true).build();
        p2.getItems().add(ParcelItem.builder().parcel(p2).orderItem(oi2).quantity(2).build());
        p2.getItems().add(ParcelItem.builder().parcel(p2).orderItem(oi3).quantity(2).build());
        p2.getEvents().add(TrackingEvent.builder().parcel(p2).status(ParcelStatus.PACKED)
                .eventTime(now.minusSeconds(36000)).receivedAt(now.minusSeconds(36000)).source(TrackingEventSource.STAFF)
                .summaryEn("Parcel packed and sealed.").summarySi("පාර්සලය ඇසුරුම් කරන ලදී.").build());
        p2.getEvents().add(TrackingEvent.builder().parcel(p2).status(ParcelStatus.IN_TRANSIT)
                .eventTime(now.minusSeconds(14000)).receivedAt(now.minusSeconds(14000)).source(TrackingEventSource.STAFF)
                .summaryEn("In transit with Prompt Xpress (Ref: PX-44210).").summarySi("පාර්සලය ප්‍රවාහනය වෙමින් පවතී.").build());

        demoOrder.getParcels().add(p1);
        demoOrder.getParcels().add(p2);
        Order savedDemoOrder = orderRepository.save(demoOrder);
        paymentRepository.save(OrderPayment.builder()
                .order(savedDemoOrder).method(PaymentMethod.COD).status(PaymentStatus.COD_PENDING)
                .amountLkr(savedDemoOrder.getTotalLkr()).notes("Cash on Delivery pending collection").build());

        booklistRequestRepository.save(BooklistRequest.builder()
                .requestNumber("BL-20261129-DEMO1")
                .customer(demoCustomer)
                .gradeLabel("Grade 3")
                .schoolName("Visakha Vidyalaya")
                .customerNotes("Prefer Atlas 80-page single ruled books where available.")
                .status(BooklistStatus.SUBMITTED)
                .build());
    }
}
