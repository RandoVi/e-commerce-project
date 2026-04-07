package kood.eshop.admin.service;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.net.URI;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.stripe.exception.StripeException;

import kood.eshop.admin.dto.*;
import kood.eshop.admin.dto.uploading.BulkProductUploadRequest;
import kood.eshop.admin.dto.uploading.BulkProductUploadRow;
import kood.eshop.admin.dto.uploading.BulkUploadResult;
import kood.eshop.common.dto.PaginatedResponse;
import kood.eshop.orders.dto.OrderDTO;
import kood.eshop.orders.dto.OrderItemDTO;
import kood.eshop.orders.dto.ShippingAddressDTO;
import kood.eshop.orders.entity.Order;
import kood.eshop.orders.entity.OrderItem;
import kood.eshop.orders.entity.OrderStatus;
import kood.eshop.orders.entity.ShippingAddress;
import kood.eshop.orders.repository.OrderItemRepository;
import kood.eshop.orders.repository.OrderRepository;
import kood.eshop.orders.service.OrderService;
import kood.eshop.cart.repository.CartItemRepository;
import kood.eshop.product.entity.Dimensions;
import kood.eshop.product.entity.Product;
import kood.eshop.product.entity.ProductBrand;
import kood.eshop.product.entity.ProductCategory;
import kood.eshop.product.entity.ProductImage;
import kood.eshop.product.entity.ProductSpecifications;
import kood.eshop.product.entity.ProductType;
import kood.eshop.product.entity.Weight;
import kood.eshop.product.repository.ProductBrandRepository;
import kood.eshop.product.repository.ProductCategoryRepository;
import kood.eshop.product.repository.ProductRepository;
import kood.eshop.product.repository.ProductTypeRepository;
import kood.eshop.review.entity.Review;
import kood.eshop.review.repository.ReviewRepository;
import kood.eshop.review.repository.ReviewVoteRepository;
import kood.eshop.upload.service.FileUploadService;
import kood.security.auth.entity.UserInfo;
import kood.security.auth.repository.UserRepository;
import kood.security.encryption.EmailHashService;
import kood.security.util.enums.TwoFactorStatus;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {

        private final OrderRepository orderRepository;
        private final ProductRepository productRepository;
        private final UserRepository userRepository;
        private final ReviewRepository reviewRepository;
        private final ProductCategoryRepository categoryRepository;
        private final ProductBrandRepository brandRepository;
        private final ProductTypeRepository typeRepository;
        private final OrderService orderService;
        private final EmailHashService emailHashService;
        private final FileUploadService fileUploadService;
        private final CartItemRepository cartItemRepository;
        private final OrderItemRepository orderItemRepository;
        private final ReviewVoteRepository reviewVoteRepository;

        private static final int LOW_STOCK_THRESHOLD = 10;

        public AdminDashboardService(OrderRepository orderRepository, ProductRepository productRepository,
                        UserRepository userRepository, ReviewRepository reviewRepository,
                        ProductCategoryRepository categoryRepository,
                        ProductBrandRepository brandRepository,
                        ProductTypeRepository typeRepository,
                        OrderService orderService, EmailHashService emailHashService,
                        FileUploadService fileUploadService,
                        CartItemRepository cartItemRepository,
                        OrderItemRepository orderItemRepository,
                        ReviewVoteRepository reviewVoteRepository) {
                this.orderRepository = orderRepository;
                this.productRepository = productRepository;
                this.userRepository = userRepository;
                this.reviewRepository = reviewRepository;
                this.categoryRepository = categoryRepository;
                this.brandRepository = brandRepository;
                this.typeRepository = typeRepository;
                this.orderService = orderService;
                this.emailHashService = emailHashService;
                this.fileUploadService = fileUploadService;
                this.cartItemRepository = cartItemRepository;
                this.orderItemRepository = orderItemRepository;
                this.reviewVoteRepository = reviewVoteRepository;
        }

        /**
         * Get dashboard overview statistics
         */
        public DashboardStatsDTO getDashboardStats() {
                Instant now = Instant.now();
                Instant todayStart = now.truncatedTo(ChronoUnit.DAYS);
                Instant weekStart = now.minus(7, ChronoUnit.DAYS);
                Instant monthStart = now.minus(30, ChronoUnit.DAYS);
                Instant lastMonthStart = now.minus(60, ChronoUnit.DAYS);

                BigDecimal totalRevenue = calculateRevenue(null, null);
                BigDecimal todayRevenue = calculateRevenue(todayStart, now);
                BigDecimal weekRevenue = calculateRevenue(weekStart, now);
                BigDecimal monthRevenue = calculateRevenue(monthStart, now);
                BigDecimal lastMonthRevenue = calculateRevenue(lastMonthStart, monthStart);

                double revenueGrowth = lastMonthRevenue.compareTo(BigDecimal.ZERO) > 0
                                ? monthRevenue.subtract(lastMonthRevenue)
                                                .divide(lastMonthRevenue, 4, RoundingMode.HALF_UP)
                                                .multiply(BigDecimal.valueOf(100))
                                                .doubleValue()
                                : 0.0;

                long totalOrders = orderRepository.count();
                long processingOrders = orderRepository.countByStatus(OrderStatus.PROCESSING);
                long shippedOrders = orderRepository.countByStatus(OrderStatus.SHIPPED);
                long deliveredOrders = orderRepository.countByStatus(OrderStatus.DELIVERED);
                long failedOrders = orderRepository.countByStatus(OrderStatus.FAILED);
                long cancelledOrders = orderRepository.countByStatus(OrderStatus.CANCELLED);
                long refundedOrders = orderRepository.countByStatus(OrderStatus.REFUNDED);

                long totalProducts = productRepository.count();
                long lowStockProducts = productRepository
                                .countByQuantityLessThanAndQuantityGreaterThan(LOW_STOCK_THRESHOLD, 0);
                long outOfStockProducts = productRepository.countByQuantity(0);

                long totalUsers = userRepository.count();
                long newUsersToday = userRepository.countByCreatedAtAfter(todayStart);
                long activeUsersThisWeek = totalUsers;

                List<RecentOrderDTO> recentOrders = orderRepository
                                .findTop10ByOrderByCreatedAtDesc()
                                .stream()
                                .map(this::toRecentOrderDTO)
                                .collect(Collectors.toList());

                List<RecentActivityDTO> recentActivity = generateRecentActivity();

                return new DashboardStatsDTO(
                                totalRevenue, todayRevenue, weekRevenue, monthRevenue, revenueGrowth,
                                totalOrders, processingOrders, shippedOrders, deliveredOrders,
                                failedOrders, cancelledOrders, refundedOrders,
                                totalProducts, lowStockProducts, outOfStockProducts,
                                totalUsers, newUsersToday, activeUsersThisWeek,
                                recentOrders, recentActivity);
        }

        public SalesAnalyticsDTO getSalesAnalytics(Instant startDate, Instant endDate) {
                List<Order> orders = orderRepository.findByCreatedAtBetweenAndStatusIn(
                                startDate, endDate,
                                List.of(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED));

                BigDecimal totalSales = orders.stream()
                                .map(Order::getTotalAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                long totalOrders = orders.size();

                BigDecimal avgOrderValue = totalOrders > 0
                                ? totalSales.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                                : BigDecimal.ZERO;

                // Daily sales breakdown
                Map<String, List<Order>> ordersByDay = orders.stream()
                                .collect(Collectors.groupingBy(o -> o.getCreatedAt().truncatedTo(ChronoUnit.DAYS)
                                                .toString().substring(0, 10)));

                List<DailySalesDTO> dailySales = ordersByDay.entrySet().stream()
                                .map(e -> new DailySalesDTO(
                                                e.getKey(),
                                                e.getValue().stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO,
                                                                BigDecimal::add),
                                                e.getValue().size()))
                                .sorted(Comparator.comparing(DailySalesDTO::date))
                                .collect(Collectors.toList());

                // Sales by category (simplified)
                Map<String, BigDecimal> salesByCategory = new HashMap<>();
                salesByCategory.put("Electronics", totalSales.multiply(BigDecimal.valueOf(0.4)));
                salesByCategory.put("Clothing", totalSales.multiply(BigDecimal.valueOf(0.3)));
                salesByCategory.put("Home", totalSales.multiply(BigDecimal.valueOf(0.2)));
                salesByCategory.put("Other", totalSales.multiply(BigDecimal.valueOf(0.1)));

                // Orders by status
                Map<String, Long> ordersByStatus = Arrays.stream(OrderStatus.values())
                                .collect(Collectors.toMap(
                                                OrderStatus::name,
                                                s -> orderRepository.countByStatus(s)));

                return new SalesAnalyticsDTO(totalSales, totalOrders, avgOrderValue,
                                dailySales, salesByCategory, ordersByStatus);
        }

        public List<TopProductDTO> getTopSellingProducts(int limit) {
                return productRepository.findAll(PageRequest.of(0, limit, Sort.by("quantity").ascending()))
                                .stream()
                                .map(p -> new TopProductDTO(
                                                p.getId(),
                                                p.getName(),
                                                p.getImages().isEmpty() ? null : p.getImages().get(0).getImageUrl(),
                                                100L - p.getQuantity(),
                                                p.getPrice().multiply(BigDecimal.valueOf(100 - p.getQuantity())),
                                                p.getQuantity()))
                                .collect(Collectors.toList());
        }

        /**
         * Get all orders with pagination and filtering
         */
        public PaginatedResponse<AdminOrderDTO> getAllOrders(int page, int size, OrderStatus status, String search) {
                PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
                Page<Order> orderPage;

                if (status != null) {
                        orderPage = orderRepository.findByStatus(status, pageRequest);
                } else {
                        orderPage = orderRepository.findAll(pageRequest);
                }

                List<AdminOrderDTO> adminOrderDTOs = orderPage.getContent().stream()
                                .map(order -> {
                                        String customerEmail = order.getUser() != null ? order.getUser().getEmail()
                                                        : order.getGuestEmail();
                                        String customerName = order.getUser() != null ? order.getUser().getFullName()
                                                        : (order.getShippingAddress() != null
                                                                        ? order.getShippingAddress().firstName() + " "
                                                                                        + order.getShippingAddress()
                                                                                                        .lastName()
                                                                        : "Guest");
                                        return new AdminOrderDTO(
                                                        order.getId(),
                                                        order.getOrderNumber(),
                                                        order.getUser() != null ? order.getUser().getId() : null,
                                                        customerEmail,
                                                        customerName,
                                                        order.getStatus(),
                                                        order.getItems().stream().map(this::toOrderItemDTO).toList(),
                                                        order.getSubtotal(),
                                                        order.getShippingCost(),
                                                        order.getTaxAmount(),
                                                        order.getTotalAmount(),
                                                        order.getTotalItems(),
                                                        toShippingAddressDTO(order.getShippingAddress()),
                                                        order.getTrackingNumber(),
                                                        order.getShippingCarrier(),
                                                        order.getCreatedAt(),
                                                        order.getPaidAt(),
                                                        order.getShippedAt(),
                                                        order.getDeliveredAt(),
                                                        order.getCustomerNotes(),
                                                        order.getAdminNotes());
                                })
                                .toList();

                return new PaginatedResponse<>(
                                adminOrderDTOs, page, size,
                                orderPage.getTotalElements(),
                                orderPage.getTotalPages(),
                                orderPage.isFirst(),
                                orderPage.isLast());
        }

        // Helper method to map ShippingAddress to ShippingAddressDTO
        private ShippingAddressDTO toShippingAddressDTO(ShippingAddress address) {
                if (address == null)
                        return null;
                return new ShippingAddressDTO(
                                address.firstName(),
                                address.lastName(),
                                address.addressLine1(),
                                "",
                                address.addressLine2(),
                                address.city(),
                                address.state(),
                                address.postalCode(),
                                address.country(),
                                address.phone());
        }

        // Helper method to map OrderItem to OrderItemDTO
        private OrderItemDTO toOrderItemDTO(OrderItem item) {
                String imageUrl = item.getProduct() != null && item.getProduct().getImages() != null
                                && !item.getProduct().getImages().isEmpty()
                                                ? item.getProduct().getImages().get(0).getImageUrl()
                                                : null;
                return new OrderItemDTO(
                                item.getId(),
                                item.getProduct() != null ? item.getProduct().getId() : null,
                                item.getProductName(),
                                imageUrl,
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getLineTotal());
        }

        public OrderDTO getOrderById(Long orderId) {
                return orderService.getOrderById(orderId);
        }

        @Transactional
        public OrderDTO updateOrderStatus(Long orderId, OrderStatus status) {
                return orderService.updateOrderStatus(orderId, status);
        }

        @Transactional
        public OrderDTO addTrackingInfo(Long orderId, String trackingNumber, String carrier) {
                return orderService.addTrackingInfo(orderId, trackingNumber, carrier);
        }

        @Transactional
        public OrderDTO cancelOrder(Long orderId) {
                try {
                        return orderService.cancelOrder(orderId);
                } catch (StripeException e) {
                        throw new RuntimeException("Failed to process refund: " + e.getMessage());
                }
        }

        /**
         * Get all products with pagination
         */
        @Cacheable(value = "admin-products", key = "T(java.lang.String).format('page:%d:size:%d:search:%s:category:%s', #page, #size, #search ?: '', #categoryId ?: '')", unless = "#result == null || #result.content().isEmpty()")
        public PaginatedResponse<AdminProductDTO> getAllProducts(int page, int size, String search, Long categoryId) {
                PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
                Specification<Product> specification = null;

                if (search != null && !search.trim().isEmpty()) {
                        specification = ProductSpecifications.searchByKeyword(search.trim());
                }

                if (categoryId != null) {
                        specification = specification == null
                                        ? ProductSpecifications.hasCategory(categoryId)
                                        : specification.and(ProductSpecifications.hasCategory(categoryId));
                }

                Page<Product> productPage = specification == null
                                ? productRepository.findAll(pageRequest)
                                : productRepository.findAll(specification, pageRequest);

                List<AdminProductDTO> products = productPage.getContent().stream()
                                .map(this::toAdminProductDTO)
                                .collect(Collectors.toList());

                return new PaginatedResponse<>(
                                products, page, size,
                                productPage.getTotalElements(),
                                productPage.getTotalPages(),
                                productPage.isFirst(),
                                productPage.isLast());
        }

        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products", "product-reviews", "pending-reviews" }, allEntries = true)

        public AdminProductDTO createProduct(CreateProductRequest request) {
                String normalizedSku = request.sku().trim();
                if (productRepository.findBySkuIgnoreCase(normalizedSku).isPresent()) {
                        throw new IllegalArgumentException("A product with this SKU already exists");
                }

                Product product = new Product();
                product.setName(request.name());
                product.setDescription(request.description());
                product.setPrice(requireValidPrice(request.price()));
                product.setQuantity(request.quantity());
                product.setSku(normalizedSku);
                product.setCreatedAt(Instant.now());

                // Require and validate dimensions and weight
                if (request.lengthMm() <= 0 || request.widthMm() <= 0 || request.heightMm() <= 0
                                || request.weightGrams() <= 0) {
                        throw new IllegalArgumentException("All dimensions and weight must be positive integers");
                }
                product.setDimensions(new Dimensions(request.lengthMm(), request.widthMm(),
                                request.heightMm()));
                product.setWeight(new Weight(request.weightGrams()));

                ProductCategory category = categoryRepository
                                .findById(Objects.requireNonNull(request.categoryId()))
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Product category not found with id: " + request.categoryId()));
                product.setProductCategory(category);

                product.setProductTypes(resolveProductTypes(request.typeIds()));

                if (request.brand() != null && !request.brand().isBlank()) {
                        String trimmedBrand = request.brand().trim();
                        ProductBrand brand = brandRepository.findByName(trimmedBrand)
                                        .orElseGet(() -> {
                                                ProductBrand newBrand = new ProductBrand();
                                                newBrand.setName(trimmedBrand);
                                                newBrand.setCreatedAt(Instant.now());
                                                return brandRepository.save(newBrand);
                                        });
                        product.setProductBrand(brand);
                }

                if (request.imageUrls() != null && !request.imageUrls().isEmpty()) {
                        replaceProductImages(product, sanitizeImageUrls(request.imageUrls()));
                }

                Product saved = productRepository.save(product);

                return toAdminProductDTO(saved);
        }

        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products", "product-reviews", "pending-reviews" }, allEntries = true)
        public AdminProductDTO updateProduct(Long productId, UpdateProductRequest request) {
                Long nonNullProductId = Objects.requireNonNull(productId, "Product id must not be null");
                Product product = productRepository.findById(nonNullProductId)
                                .orElseThrow(() -> new RuntimeException("Product not found"));

                String normalizedSku = request.sku().trim();
                productRepository.findBySkuIgnoreCase(normalizedSku)
                                .filter(existing -> !existing.getId().equals(nonNullProductId))
                                .ifPresent(existing -> {
                                        throw new IllegalArgumentException("A product with this SKU already exists");
                                });

                product.setName(request.name());
                product.setDescription(request.description());
                product.setPrice(requireValidPrice(request.price()));
                product.setQuantity(request.quantity());
                product.setSku(normalizedSku);

                if (request.lengthMm() != null || request.widthMm() != null || request.heightMm() != null) {
                        Integer currentLength = product.getDimensions() != null ? product.getDimensions().getLengthMm()
                                        : null;
                        Integer currentWidth = product.getDimensions() != null ? product.getDimensions().getWidthMm()
                                        : null;
                        Integer currentHeight = product.getDimensions() != null ? product.getDimensions().getHeightMm()
                                        : null;

                        int resolvedLength = request.lengthMm() != null ? request.lengthMm()
                                        : Objects.requireNonNull(currentLength,
                                                        "Length is required when dimensions are missing");
                        int resolvedWidth = request.widthMm() != null ? request.widthMm()
                                        : Objects.requireNonNull(currentWidth,
                                                        "Width is required when dimensions are missing");
                        int resolvedHeight = request.heightMm() != null ? request.heightMm()
                                        : Objects.requireNonNull(currentHeight,
                                                        "Height is required when dimensions are missing");

                        if (resolvedLength <= 0 || resolvedWidth <= 0 || resolvedHeight <= 0) {
                                throw new IllegalArgumentException("All dimensions must be positive integers");
                        }

                        product.setDimensions(new Dimensions(resolvedLength, resolvedWidth, resolvedHeight));
                }

                if (request.weightGrams() != null) {
                        if (request.weightGrams() <= 0) {
                                throw new IllegalArgumentException("Weight must be a positive integer");
                        }
                        product.setWeight(new Weight(request.weightGrams()));
                }

                product.setProductCategory(categoryRepository.findById(request.categoryId())
                                .orElseThrow(() -> new RuntimeException("Product category not found with id: "
                                                + request.categoryId())));

                product.setProductTypes(resolveProductTypes(request.typeIds()));

                if (request.brand() != null && !request.brand().isBlank()) {
                        String trimmedBrand = request.brand().trim();
                        ProductBrand brand = brandRepository.findByName(trimmedBrand)
                                        .orElseGet(() -> {
                                                ProductBrand newBrand = new ProductBrand();
                                                newBrand.setName(trimmedBrand);
                                                newBrand.setCreatedAt(Instant.now());
                                                return brandRepository.save(newBrand);
                                        });
                        product.setProductBrand(brand);
                }

                if (request.imageUrls() != null) {
                        replaceProductImages(product, sanitizeImageUrls(request.imageUrls()));
                }

                Product saved = productRepository.save(product);
                return toAdminProductDTO(saved);
        }

        public AdminProductDTO getProductById(Long productId) {
                Long nonNullProductId = Objects.requireNonNull(productId, "Product id must not be null");
                Product product = productRepository.findByIdWithAllDetails(nonNullProductId)
                                .orElseThrow(() -> new RuntimeException("Product not found"));
                return toAdminProductDTO(product);
        }

        public List<AdminProductDTO> getProductsByCategory(Long categoryId) {
                Long nonNullCategoryId = Objects.requireNonNull(categoryId, "Category id must not be null");
                if (!categoryRepository.existsById(nonNullCategoryId)) {
                        throw new RuntimeException("Product category not found with id: " + nonNullCategoryId);
                }

                return productRepository.findAll(ProductSpecifications.hasCategory(nonNullCategoryId),
                                Sort.by(Sort.Direction.ASC, "name")).stream()
                                .map(this::toAdminProductDTO)
                                .toList();
        }

        private Set<ProductType> resolveProductTypes(List<Long> typeIds) {
                if (typeIds == null || typeIds.isEmpty()) {
                        throw new IllegalArgumentException("At least one product type is required");
                }

                Set<ProductType> resolvedTypes = new HashSet<>();
                for (Long typeId : typeIds) {
                        ProductType type = typeRepository.findById(Objects.requireNonNull(typeId,
                                        "Product type id must not be null"))
                                        .orElseThrow(() -> new IllegalArgumentException(
                                                        "Product type not found with id: " + typeId));
                        resolvedTypes.add(type);
                }
                return resolvedTypes;
        }

        private void replaceProductImages(Product product, List<String> imageUrls) {
                List<String> previousUrls = product.getImages() != null
                                ? product.getImages().stream()
                                                .map(ProductImage::getImageUrl)
                                                .filter(Objects::nonNull)
                                                .toList()
                                : List.of();

                List<ProductImage> existingImages = product.getImages();
                if (existingImages == null) {
                        existingImages = new ArrayList<>();
                        product.setImages(existingImages);
                } else {
                        existingImages.clear();
                }

                if (imageUrls == null || imageUrls.isEmpty()) {
                        return;
                }

                for (int index = 0; index < imageUrls.size(); index++) {
                        ProductImage image = new ProductImage();
                        image.setImageUrl(imageUrls.get(index));
                        image.setDisplayOrder(index);
                        image.setIsPrimary(index == 0);
                        image.setProduct(product);
                        existingImages.add(image);
                }

                cleanupRemovedUploadFiles(previousUrls, imageUrls);
        }

        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products", "product-reviews", "pending-reviews" }, allEntries = true)
        public void deleteProduct(Long productId) {
                Long nonNullProductId = Objects.requireNonNull(productId, "Product id must not be null");
                Product product = productRepository.findById(nonNullProductId)
                                .orElseThrow(() -> new RuntimeException("Product not found"));

                List<String> imageUrls = product.getImages() == null ? List.of()
                                : product.getImages().stream()
                                                .map(ProductImage::getImageUrl)
                                                .filter(Objects::nonNull)
                                                .toList();

                try {
                        reviewVoteRepository.deleteByReviewProductId(nonNullProductId);
                        reviewRepository.deleteByProductId(nonNullProductId);
                        cartItemRepository.deleteByProductId(nonNullProductId);
                        if (orderItemRepository.existsByProductId(nonNullProductId)) {
                                orderItemRepository.clearProductReferenceByProductId(nonNullProductId);
                        }

                        productRepository.delete(product);
                } catch (RuntimeException e) {
                        throw new IllegalStateException(
                                        "Product cannot be deleted because it is still referenced by other records", e);
                }

                try {
                        cleanupRemovedUploadFiles(imageUrls, List.of());
                } catch (RuntimeException ignored) {
                        // DB transaction remains successful; file cleanup is best effort.
                }
        }

        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products" }, allEntries = true)
        public int bulkUploadProducts(MultipartFile file) throws IOException {
                try (InputStreamReader reader = new InputStreamReader(file.getInputStream());
                                CSVParser parser = CSVFormat.DEFAULT.parse(reader)) {

                        // Build header map from first record
                        Map<String, Integer> headerMap = new HashMap<>();
                        List<Product> products = new ArrayList<>();
                        boolean isFirstRow = true;

                        for (CSVRecord record : parser) {
                                // First record contains headers
                                if (isFirstRow) {
                                        for (int i = 0; i < record.size(); i++) {
                                                headerMap.put(record.get(i), i);
                                        }
                                        isFirstRow = false;
                                        continue;
                                }

                                ProductCategory category = categoryRepository
                                                .findById(Long.parseLong(record.get("category_id")))
                                                .orElse(null);

                                Product product = new Product();
                                product.setName(record.get("name"));
                                product.setDescription(record.get("description"));
                                product.setPrice(new BigDecimal(record.get("price")));
                                product.setQuantity(Integer.parseInt(record.get("quantity")));
                                product.setProductCategory(category);
                                product.setSku(record.get("sku"));
                                product.setCreatedAt(Instant.now());

                                products.add(product);
                        }

                        productRepository.saveAll(products);
                        return products.size();
                }
        }

        /**
         * Bulk upload products via CSV with per-row validation
         * CSV format:
         * name,description,price,quantity,sku,category_id,brand(optional),image_urls(optional
         * as semicolon-separated)
         */
        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products" }, allEntries = true)
        public BulkUploadResult bulkUploadProductsCsv(MultipartFile file) throws IOException {
                CSVFormat format = CSVFormat.DEFAULT.builder()
                                .setHeader()
                                .setSkipHeaderRecord(true)
                                .setIgnoreHeaderCase(true)
                                .setTrim(true)
                                .build();

                try (InputStreamReader reader = new InputStreamReader(file.getInputStream());
                                CSVParser parser = new CSVParser(reader, format)) {

                        List<BulkUploadResult.RowResult> results = new ArrayList<>();
                        List<Product> productsToSave = new ArrayList<>();
                        List<BulkProductUploadRow> validRows = new ArrayList<>();
                        List<Integer> validRowNumbers = new ArrayList<>();
                        int rowNumber = 1;

                        for (CSVRecord record : parser) {
                                try {
                                        // Parse the row
                                        BulkProductUploadRow row = parseCsvRecord(record);

                                        // Validate the row
                                        List<String> errors = BulkProductValidator.validate(row, rowNumber);
                                        if (!errors.isEmpty()) {
                                                results.add(BulkUploadResult.RowResult.failure(rowNumber, row.getName(),
                                                                String.join("; ", errors)));
                                                continue;
                                        }

                                        // Create product from validated row
                                        Product product = createProductFromRow(row);
                                        productsToSave.add(product);
                                        validRows.add(row);
                                        validRowNumbers.add(rowNumber);

                                } catch (NumberFormatException | NullPointerException e) {
                                        results.add(BulkUploadResult.RowResult.failure(rowNumber, "N/A",
                                                        "Error parsing row: " + e.getMessage()));
                                } catch (IllegalArgumentException e) {
                                        results.add(BulkUploadResult.RowResult.failure(rowNumber, "N/A",
                                                        e.getMessage()));
                                }

                                rowNumber++;
                        }

                        // Save all valid products
                        List<Product> savedProducts = new ArrayList<>();
                        if (!productsToSave.isEmpty()) {
                                savedProducts = productRepository.saveAll(productsToSave);
                        }

                        // Collect results
                        List<BulkUploadResult.RowResult> allResults = new ArrayList<>(results);
                        for (int i = 0; i < savedProducts.size(); i++) {
                                Product saved = savedProducts.get(i);
                                BulkProductUploadRow row = validRows.get(i);
                                allResults.add(BulkUploadResult.RowResult.success(validRowNumbers.get(i),
                                                Objects.requireNonNull(saved.getId(), "Product id must not be null"),
                                                row.getName()));
                        }

                        long successCount = savedProducts.size();
                        long failureCount = results.stream().filter(r -> !r.isSuccess()).count();
                        int totalRows = rowNumber - 1;

                        return new BulkUploadResult(
                                        totalRows,
                                        (int) successCount,
                                        (int) failureCount,
                                        allResults);
                }
        }

        /**
         * Bulk upload products via JSON with per-row validation, image support, and
         * brand auto-creation
         */
        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products" }, allEntries = true)
        public BulkUploadResult bulkUploadProductsJson(BulkProductUploadRequest request)
                        throws IllegalArgumentException {
                List<BulkUploadResult.RowResult> results = new ArrayList<>();
                List<Product> productsToSave = new ArrayList<>();
                List<BulkProductUploadRow> validRows = new ArrayList<>();
                List<Integer> validRowNumbers = new ArrayList<>();

                if (request.getProducts() == null || request.getProducts().isEmpty()) {
                        return new BulkUploadResult(0, 0, 0, results);
                }

                int rowNumber = 1;
                for (BulkProductUploadRow row : request.getProducts()) {
                        try {
                                // Validate the row
                                List<String> errors = BulkProductValidator.validate(row, rowNumber);
                                if (!errors.isEmpty()) {
                                        results.add(BulkUploadResult.RowResult.failure(rowNumber, row.getName(),
                                                        String.join("; ", errors)));
                                        rowNumber++;
                                        continue;
                                }

                                // Create product from validated row
                                Product product = createProductFromRow(row);
                                productsToSave.add(product);
                                validRows.add(row);
                                validRowNumbers.add(rowNumber);

                        } catch (Exception e) {
                                results.add(BulkUploadResult.RowResult.failure(rowNumber, row.getName(),
                                                "Error processing row: " + e.getMessage()));
                        }
                        rowNumber++;
                }

                // Save all valid products
                List<Product> savedProducts = new ArrayList<>();
                if (!productsToSave.isEmpty()) {
                        savedProducts = productRepository.saveAll(productsToSave);
                        for (int i = 0; i < savedProducts.size(); i++) {
                                Product saved = savedProducts.get(i);
                                BulkProductUploadRow originalRow = validRows.get(i);
                                results.add(BulkUploadResult.RowResult.success(validRowNumbers.get(i),
                                                Objects.requireNonNull(saved.getId(), "Product id must not be null"),
                                                originalRow.getName()));
                        }
                }

                return new BulkUploadResult(
                                request.getProducts().size(),
                                (int) results.stream().filter(BulkUploadResult.RowResult::isSuccess).count(),
                                (int) results.stream().filter(r -> !r.isSuccess()).count(),
                                results);
        }

        /**
         * Parse a CSV record into a BulkProductUploadRow
         */
        private BulkProductUploadRow parseCsvRecord(CSVRecord record) {
                BulkProductUploadRow row = new BulkProductUploadRow();

                row.setName(getValueByHeader(record, "name"));
                row.setDescription(getValueByHeader(record, "description"));
                row.setPrice(new BigDecimal(getValueByHeader(record, "price")));
                row.setQuantity(Integer.parseInt(getValueByHeader(record, "quantity")));

                row.setSku(getValueByHeader(record, "sku"));

                // Optional: parse dimensions and weight
                String lengthMm = getValueByHeader(record, "lengthMm");
                String widthMm = getValueByHeader(record, "widthMm");
                String heightMm = getValueByHeader(record, "heightMm");
                String weightGrams = getValueByHeader(record, "weightGrams");
                if (lengthMm == null || widthMm == null || heightMm == null || weightGrams == null
                                || lengthMm.isEmpty() || widthMm.isEmpty() || heightMm.isEmpty()
                                || weightGrams.isEmpty()) {
                        throw new IllegalArgumentException("CSV is missing required dimension or weight fields");
                }
                row.setLengthMm(Integer.parseInt(lengthMm));
                row.setWidthMm(Integer.parseInt(widthMm));
                row.setHeightMm(Integer.parseInt(heightMm));
                row.setWeightGrams(Integer.parseInt(weightGrams));

                String categoryId = getValueByHeader(record, "category_id");
                if (categoryId != null && !categoryId.isEmpty()) {
                        row.setCategoryId(Long.parseLong(categoryId));
                }

                String brand = getValueByHeader(record, "brand");
                if (brand != null && !brand.isEmpty()) {
                        row.setBrand(brand);
                }

                String imageUrls = getValueByHeader(record, "image_urls");
                if (imageUrls == null || imageUrls.isBlank()) {
                        imageUrls = getValueByHeader(record, "image_filenames");
                }
                if (imageUrls != null && !imageUrls.isEmpty()) {
                        String delimiter = imageUrls.contains(";") ? ";" : ",";
                        List<String> urls = Arrays.stream(imageUrls.split(delimiter))
                                        .map(String::trim)
                                        .filter(v -> !v.isBlank())
                                        .toList();
                        row.setImageUrls(urls);
                }

                return row;
        }

        /**
         * Helper method to safely get value from CSV record by header name
         */
        private String getValueByHeader(CSVRecord record, String headerName) {
                try {
                        return record.get(headerName);
                } catch (IllegalArgumentException e) {
                        return null;
                }
        }

        /**
         * Create a Product entity from a BulkProductUploadRow
         */

        private Product createProductFromRow(BulkProductUploadRow row) {
                Product product = new Product();
                product.setName(row.getName());
                product.setDescription(row.getDescription());
                product.setPrice(requireValidPrice(row.getPrice()));
                product.setQuantity(row.getQuantity());
                if (row.getSku() == null || row.getSku().isBlank()) {
                        throw new IllegalArgumentException("SKU is required");
                }
                String normalizedSku = row.getSku().trim();
                if (productRepository.findBySkuIgnoreCase(normalizedSku).isPresent()) {
                        throw new IllegalArgumentException("A product with SKU '" + normalizedSku + "' already exists");
                }
                product.setSku(normalizedSku);
                product.setCreatedAt(Instant.now());

                // Require and validate dimensions and weight for bulk upload
                if (row.getLengthMm() <= 0 || row.getWidthMm() <= 0 || row.getHeightMm() <= 0
                                || row.getWeightGrams() <= 0) {
                        throw new IllegalArgumentException(
                                        "All dimensions and weight must be positive integers for each product");
                }
                product.setDimensions(new kood.eshop.product.entity.Dimensions(row.getLengthMm(), row.getWidthMm(),
                                row.getHeightMm()));
                product.setWeight(new kood.eshop.product.entity.Weight(row.getWeightGrams()));

                // Set category if provided
                if (row.getCategoryId() != null) {
                        Long categoryId = row.getCategoryId();
                        if (categoryId != null) {
                                categoryRepository.findById(categoryId)
                                                .ifPresent(product::setProductCategory);
                        }
                }

                // Create or find brand if provided
                if (row.getBrand() != null && !row.getBrand().isBlank()) {
                        String trimmedBrand = row.getBrand().trim();
                        ProductBrand brand = brandRepository.findByName(trimmedBrand)
                                        .orElseGet(() -> {
                                                ProductBrand newBrand = new ProductBrand();
                                                newBrand.setName(trimmedBrand);
                                                newBrand.setCreatedAt(Instant.now());
                                                return brandRepository.save(newBrand);
                                        });
                        product.setProductBrand(brand);
                }

                // Add images if provided
                if (row.getImageUrls() != null && !row.getImageUrls().isEmpty()) {
                        List<String> safeImageUrls = sanitizeImageUrls(row.getImageUrls());
                        List<ProductImage> images = new ArrayList<>();
                        for (int i = 0; i < safeImageUrls.size(); i++) {
                                ProductImage img = new ProductImage();
                                img.setImageUrl(safeImageUrls.get(i));
                                img.setProduct(product);
                                img.setIsPrimary(i == 0); // First image is primary
                                images.add(img);
                        }
                        product.setImages(images);
                }

                return product;
        }

        @Transactional
        @CacheEvict(value = { "admin-products", "products", "product", "product-search",
                        "featured-products" }, allEntries = true)
        public AdminProductDTO updateStock(Long productId, int quantity) {
                Long nonNullProductId = Objects.requireNonNull(productId, "Product id must not be null");
                Product product = productRepository.findById(nonNullProductId)
                                .orElseThrow(() -> new RuntimeException("Product not found"));
                product.setQuantity(quantity);
                Product saved = productRepository.save(product);
                return toAdminProductDTO(saved);
        }

        /**
         * Get all users with pagination
         */
        public PaginatedResponse<AdminUserDTO> getAllUsers(int page, int size, String search) {
                PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
                Page<UserInfo> userPage = userRepository.findAll(pageRequest);

                List<AdminUserDTO> users = userPage.getContent().stream()
                                .map(this::toAdminUserDTO)
                                .collect(Collectors.toList());

                return new PaginatedResponse<>(
                                users, page, size,
                                userPage.getTotalElements(),
                                userPage.getTotalPages(),
                                userPage.isFirst(),
                                userPage.isLast());
        }

        /**
         * Get review moderation queue (pending and reported reviews) with pagination
         */
        public PaginatedResponse<ReviewDTO> getPendingReviews(int page, int size) {
                PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").descending());
                Page<Review> reviewPage = reviewRepository.findPendingOrReported(pageRequest);

                List<ReviewDTO> reviews = reviewPage.getContent().stream()
                                .map(this::toReviewDTO)
                                .collect(Collectors.toList());

                return new PaginatedResponse<>(
                                reviews, page, size,
                                reviewPage.getTotalElements(),
                                reviewPage.getTotalPages(),
                                reviewPage.isFirst(),
                                reviewPage.isLast());
        }

        public AdminUserDTO getUserById(Long userId) {
                Long nonNullUserId = Objects.requireNonNull(userId, "User id must not be null");
                UserInfo user = userRepository.findById(nonNullUserId)
                                .orElseThrow(() -> new RuntimeException("User not found"));
                return toAdminUserDTO(user);
        }

        @Transactional
        public AdminUserDTO updateUserStatus(Long userId, boolean enabled) {
                // Get the currently authenticated user
                Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext()
                                .getAuthentication();
                String authenticatedEmail = auth != null ? auth.getName() : null;

                Long nonNullUserId = Objects.requireNonNull(userId, "User id must not be null");
                UserInfo targetUser = userRepository.findById(nonNullUserId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // Prevent disabling the Super Admin
                if (!enabled && targetUser.isSuperAdmin()) {
                        throw new IllegalArgumentException("Cannot disable the Super Admin account");
                }

                // Prevent Super Admin from disabling themselves
                if (!enabled && authenticatedEmail != null) {
                        String authenticatedEmailHash = emailHashService.generateEmailHash(authenticatedEmail);
                        UserInfo authenticatedUser = userRepository.findByEmailHash(authenticatedEmailHash)
                                        .orElse(null);
                        if (authenticatedUser != null && authenticatedUser.isSuperAdmin() &&
                                        authenticatedUser.getId().equals(userId)) {
                                throw new IllegalArgumentException("You cannot disable your own Super Admin account");
                        }
                }

                targetUser.setEnabled(enabled);
                UserInfo saved = userRepository.save(targetUser);
                return toAdminUserDTO(saved);
        }

        @Transactional
        public AdminUserDTO updateUserRoles(Long userId, List<String> roles) {
                Long nonNullUserId = Objects.requireNonNull(userId, "User id must not be null");
                UserInfo targetUser = userRepository.findById(nonNullUserId)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                if (targetUser.isSuperAdmin()) {
                        throw new IllegalArgumentException("Cannot modify roles for Super Admin account");
                }

                if (targetUser.isAdmin()) {
                        throw new IllegalArgumentException("Use promote/demote workflow to change admin privileges");
                }

                Set<String> allowedRoleSet = Set.of("USER", "SALES", "SUPPORT");
                List<String> normalizedRoles = roles == null
                                ? new ArrayList<>()
                                : roles.stream()
                                                .filter(Objects::nonNull)
                                                .map(String::trim)
                                                .map(String::toUpperCase)
                                                .filter(r -> !r.isBlank())
                                                .distinct()
                                                .collect(Collectors.toCollection(ArrayList::new));

                boolean hasUnsupportedRole = normalizedRoles.stream().anyMatch(role -> !allowedRoleSet.contains(role));
                if (hasUnsupportedRole) {
                        throw new IllegalArgumentException("Unsupported role. Allowed roles: USER, SALES, SUPPORT");
                }

                if (!normalizedRoles.contains("USER")) {
                        normalizedRoles.add("USER");
                }

                targetUser.setRoles(normalizedRoles);
                UserInfo saved = userRepository.save(targetUser);
                return toAdminUserDTO(saved);
        }

        /**
         * Get system health status
         */
        public SystemHealthDTO getSystemHealth() {
                Runtime runtime = Runtime.getRuntime();
                long maxMemory = runtime.maxMemory();
                long usedMemory = runtime.totalMemory() - runtime.freeMemory();
                double memoryUsage = (double) usedMemory / maxMemory * 100;

                DatabaseHealthDTO dbHealth = new DatabaseHealthDTO("UP", 5, 10);
                RabbitMQHealthDTO mqHealth = new RabbitMQHealthDTO("UP", 0, 150);

                Map<String, String> components = new HashMap<>();
                components.put("database", "UP");
                components.put("rabbitmq", "UP");
                components.put("stripe", "UP");
                components.put("email", "UP");

                return new SystemHealthDTO(
                                "UP", dbHealth, mqHealth,
                                System.currentTimeMillis(),
                                memoryUsage, 0.0, components);
        }

        // Helper methods
        private BigDecimal calculateRevenue(Instant start, Instant end) {
                List<OrderStatus> paidStatuses = List.of(OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.DELIVERED);
                BigDecimal revenue;
                if (start == null || end == null) {
                        revenue = orderRepository.sumTotalAmountByStatusIn(paidStatuses);
                } else {
                        revenue = orderRepository.sumTotalAmountByCreatedAtBetweenAndStatusIn(start, end, paidStatuses);
                }
                return revenue != null ? revenue : BigDecimal.ZERO;
        }

        private RecentOrderDTO toRecentOrderDTO(Order order) {
                String customerName = order.getUser() != null
                                ? order.getUser().getName()
                                : order.getShippingAddress().firstName() + " " + order.getShippingAddress().lastName();
                String customerEmail = order.getUser() != null
                                ? order.getUser().getEmail()
                                : order.getGuestEmail();

                return new RecentOrderDTO(
                                order.getId(),
                                order.getOrderNumber(),
                                customerName,
                                customerEmail,
                                order.getTotalAmount(),
                                order.getStatus().name(),
                                order.getCreatedAt());
        }

        private List<RecentActivityDTO> generateRecentActivity() {
                List<RecentActivityDTO> activities = new ArrayList<>();
                activities.add(new RecentActivityDTO("ORDER", "New order placed",
                                Instant.now().minus(5, ChronoUnit.MINUTES)));
                activities.add(new RecentActivityDTO("USER", "New user registered",
                                Instant.now().minus(15, ChronoUnit.MINUTES)));
                activities.add(new RecentActivityDTO("PAYMENT", "Payment received",
                                Instant.now().minus(30, ChronoUnit.MINUTES)));
                return activities;
        }

        @Transactional
        public void deleteOrder(Long id) {
                Long nonNullId = Objects.requireNonNull(id, "Order id must not be null");
                Order order = orderRepository.findById(nonNullId)
                                .orElseThrow(() -> new RuntimeException("Order not found with id: " + nonNullId));
                Objects.requireNonNull(order, "Order must not be null");
                orderRepository.delete(order);
        }

        @Transactional
        public OrderDTO createManualOrder(AdminCreateOrderRequest request) {
                Order order = new Order();
                order.setOrderNumber("MAN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                order.setGuestEmail(request.customerEmail);

                // Set user if email exists using hash lookup
                String emailHash = emailHashService.generateEmailHash(request.customerEmail);
                userRepository.findByEmailHash(emailHash).ifPresent(order::setUser);

                ShippingAddress address = new ShippingAddress(
                                request.shippingAddress.firstName,
                                request.shippingAddress.lastName,
                                request.shippingAddress.addressLine1,
                                request.shippingAddress.addressLine2,
                                request.shippingAddress.city,
                                request.shippingAddress.state,
                                request.shippingAddress.postalCode,
                                request.shippingAddress.country,
                                request.shippingAddress.phone);
                order.setShippingAddress(address);
                order.setBillingAddress(address);

                for (AdminCreateOrderRequest.OrderItemRequest reqItem : request.items) {
                        Long nonNullProductId = Objects.requireNonNull(reqItem.productId,
                                        "Product id must not be null");
                        Product product = productRepository.findById(nonNullProductId)
                                        .orElseThrow(() -> new RuntimeException(
                                                        "Product not found: " + nonNullProductId));
                        OrderItem orderItem = new OrderItem(product, reqItem.quantity);
                        order.addItem(orderItem);
                }

                order.setShippingCost(BigDecimal.valueOf(5));
                BigDecimal subtotal = order.getItems().stream()
                                .map(OrderItem::getLineTotal)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                order.setTaxAmount(subtotal.multiply(BigDecimal.valueOf(0.10)));
                order.recalculateTotals();

                order.updateStatus(OrderStatus.valueOf(request.status));
                Order savedOrder = orderRepository.save(order);
                return toOrderDTO(savedOrder);
        }

        private OrderDTO toOrderDTO(Order order) {
                List<OrderItemDTO> items = order.getItems().stream()
                                .map(item -> new OrderItemDTO(
                                                item.getId(),
                                                item.getProduct().getId(),
                                                item.getProduct().getName(),
                                                item.getProduct().getImages().isEmpty() ? null
                                                                : item.getProduct().getImages().get(0).getImageUrl(),
                                                item.getQuantity(),
                                                item.getUnitPrice(),
                                                item.getLineTotal()))
                                .collect(Collectors.toList());

                ShippingAddressDTO shippingDTO = null;
                if (order.getShippingAddress() != null) {
                        shippingDTO = new ShippingAddressDTO(
                                        order.getShippingAddress().firstName(),
                                        order.getShippingAddress().lastName(),
                                        order.getShippingAddress().addressLine1(),
                                        order.getShippingAddress().addressLine2(),
                                        null,
                                        order.getShippingAddress().city(),
                                        order.getShippingAddress().state(),
                                        order.getShippingAddress().postalCode(),
                                        order.getShippingAddress().country(),
                                        order.getShippingAddress().phone());
                }

                ShippingAddressDTO billingDTO = null;
                if (order.getBillingAddress() != null) {
                        billingDTO = new ShippingAddressDTO(
                                        order.getBillingAddress().firstName(),
                                        order.getBillingAddress().lastName(),
                                        order.getBillingAddress().addressLine1(),
                                        order.getBillingAddress().addressLine2(),
                                        null,
                                        order.getBillingAddress().city(),
                                        order.getBillingAddress().state(),
                                        order.getBillingAddress().postalCode(),
                                        order.getBillingAddress().country(),
                                        order.getBillingAddress().phone());
                }

                String customerName = order.getUser() != null
                                ? order.getUser().getName()
                                : (order.getShippingAddress() != null
                                                ? order.getShippingAddress().firstName() + " "
                                                                + order.getShippingAddress().lastName()
                                                : "Guest");
                String customerEmail = order.getUser() != null
                                ? order.getUser().getEmail()
                                : order.getGuestEmail();

                return new OrderDTO(
                                order.getId(),
                                order.getOrderNumber(),
                                order.getStatus(),
                                items,
                                order.getSubtotal(),
                                order.getShippingCost(),
                                order.getTaxAmount(),
                                order.getTotalAmount(),
                                order.getTotalItems(),
                                shippingDTO,
                                billingDTO,
                                customerEmail,
                                customerName,
                                order.getTrackingNumber(),
                                order.getShippingCarrier(),
                                order.getCreatedAt(),
                                order.getPaidAt(),
                                order.getShippedAt(),
                                order.getDeliveredAt());
        }

        private AdminProductDTO toAdminProductDTO(Product product) {
                List<String> imageUrls = extractDistinctImageUrls(product.getImages());

                BigDecimal nonNullPrice = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;

                return new AdminProductDTO(
                                product.getId(),
                                product.getName(),
                                product.getDescription(),
                                nonNullPrice,
                                product.getQuantity(),
                                product.getSku(),
                                product.getProductCategory() != null ? product.getProductCategory().getId() : null,
                                product.getProductCategory() != null ? product.getProductCategory().getName() : null,
                                product.getProductBrand() != null ? product.getProductBrand().getId() : null,
                                product.getProductBrand() != null ? product.getProductBrand().getName() : null,
                                product.getProductTypes() != null
                                                ? product.getProductTypes().stream().map(ProductType::getId).toList()
                                                : List.of(),
                                product.getProductTypes() != null
                                                ? product.getProductTypes().stream().map(ProductType::getName).toList()
                                                : List.of(),
                                imageUrls,
                                true,
                                product.getCreatedAt(),
                                product.getCreatedAt());
        }

        private BigDecimal requireValidPrice(BigDecimal price) {
                if (price == null) {
                        throw new IllegalArgumentException("Price is required");
                }
                if (price.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new IllegalArgumentException("Price must be greater than 0");
                }
                return price;
        }

        private AdminUserDTO toAdminUserDTO(UserInfo user) {
                // Split full name into first and last name
                String firstName = user.getName();
                String lastName = "";
                if (user.getName() != null && user.getName().contains(" ")) {
                        String[] parts = user.getName().trim().split(" ", 2);
                        firstName = parts[0];
                        lastName = parts.length > 1 ? parts[1] : "";
                }

                return new AdminUserDTO(
                                user.getId(),
                                user.getEmail(),
                                firstName,
                                lastName,
                                null,
                                user.getRoles(),
                                user.isEnabled(),
                                user.getTwoFactorStatus() == TwoFactorStatus.ENABLED,
                                user.getTwoFactorStatus() != null ? user.getTwoFactorStatus().toString() : "DISABLED",
                                user.getAdminTier() != null ? user.getAdminTier().toString() : "USER",
                                user.isRequiresAdminSetup(),
                                user.getCreatedAt(),
                                null,
                                0L,
                                BigDecimal.ZERO);
        }

        private ReviewDTO toReviewDTO(Review review) {
                return new ReviewDTO(
                                review.getId(),
                                review.getProduct().getId(),
                                review.getProduct().getName(),
                                review.getProduct().getSku(),
                                review.getUser().getId(),
                                review.getUser().getEmail(),
                                review.getUser().getName(),
                                review.getRating(),
                                review.getComment(),
                                review.getStatus().name(),
                                review.getReportCount(),
                                review.isVerifiedPurchase(),
                                review.getCreatedAt());
        }

        private List<String> extractDistinctImageUrls(List<ProductImage> images) {
                if (images == null || images.isEmpty()) {
                        return List.of();
                }

                return images.stream()
                                .filter(Objects::nonNull)
                                .sorted(Comparator.comparing(
                                                image -> image.getDisplayOrder() == null ? Integer.MAX_VALUE
                                                                : image.getDisplayOrder()))
                                .map(ProductImage::getImageUrl)
                                .filter(Objects::nonNull)
                                .map(String::trim)
                                .filter(url -> !url.isEmpty())
                                .distinct()
                                .toList();
        }

        private List<String> sanitizeImageUrls(List<String> imageUrls) {
                if (imageUrls == null || imageUrls.isEmpty()) {
                        return List.of();
                }

                Set<String> safeUrls = new LinkedHashSet<>();
                for (String rawUrl : imageUrls) {
                        if (rawUrl == null) {
                                continue;
                        }

                        String trimmed = rawUrl.trim();
                        if (trimmed.isEmpty()) {
                                continue;
                        }

                        if (!isAllowedImageUrl(trimmed)) {
                                throw new IllegalArgumentException("Unsupported image URL: " + trimmed);
                        }

                        safeUrls.add(trimmed);
                }

                return List.copyOf(safeUrls);
        }

        private boolean isAllowedImageUrl(String url) {
                if (url.startsWith("/api/files/")) {
                        return true;
                }

                try {
                        URI uri = URI.create(url);
                        String scheme = uri.getScheme();
                        return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
                } catch (IllegalArgumentException ignored) {
                        return false;
                }
        }

        private void cleanupRemovedUploadFiles(List<String> before, List<String> after) {
                if (before == null || before.isEmpty()) {
                        return;
                }

                Set<String> keep = after == null ? Set.of() : new HashSet<>(after);
                for (String candidate : before) {
                        if (candidate == null || candidate.isBlank() || keep.contains(candidate)) {
                                continue;
                        }

                        if (!candidate.contains("/api/files/")) {
                                continue;
                        }

                        try {
                                fileUploadService.deleteFile(candidate);
                        } catch (Exception ignored) {
                        }
                }
        }
}
