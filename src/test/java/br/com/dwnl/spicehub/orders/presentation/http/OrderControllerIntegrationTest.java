package br.com.dwnl.spicehub.orders.presentation.http;

import br.com.dwnl.spicehub.cart.domain.model.Cart;
import br.com.dwnl.spicehub.cart.domain.repository.CartRepository;
import br.com.dwnl.spicehub.catalog.domain.model.Category;
import br.com.dwnl.spicehub.catalog.domain.model.MeasurementUnit;
import br.com.dwnl.spicehub.catalog.domain.model.Product;
import br.com.dwnl.spicehub.catalog.domain.model.ProductVariant;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.domain.repository.CategoryRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductVariantRepository;
import br.com.dwnl.spicehub.catalog.domain.storage.ImageStorage;
import br.com.dwnl.spicehub.config.PostgresTestContainerConfig;
import br.com.dwnl.spicehub.config.RedisTestContainerConfig;
import br.com.dwnl.spicehub.identity.infrastructure.persistence.entity.UserEntity;
import br.com.dwnl.spicehub.identity.infrastructure.persistence.repository.SpringDataUserRepository;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderStatus;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import br.com.dwnl.spicehub.orders.domain.model.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import({
        PostgresTestContainerConfig.class,
        RedisTestContainerConfig.class
})
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SpringDataUserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @MockitoBean
    private ImageStorage imageStorage;

    @Test
    void shouldCreateOrderForAuthenticatedUser() throws Exception {
        UUID userId = createUser();
        UUID variantId = createAvailableVariant();
        UUID cartItemId = addItemToCart(userId, variantId);

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(cartItemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.totalAmount").value(25.00))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].cartItemId")
                        .value(cartItemId.toString()))
                .andExpect(jsonPath("$.items[0].variantId")
                        .value(variantId.toString()))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50))
                .andExpect(jsonPath("$.items[0].subtotal").value(25.00));

        assertEquals(1L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectOrderCreationWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectOrderCreationWithEmptySelection() throws Exception {
        UUID userId = createUser();

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "cartItemIds": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Validation failed"));

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectOrderCreationWithNullCartItemId() throws Exception {
        UUID userId = createUser();

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "cartItemIds": [null]
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectOrderWhenVariantBecomesSoldOut() throws Exception {
        UUID userId = createUser();
        UUID variantId = createAvailableVariant();
        UUID cartItemId = addItemToCart(userId, variantId);

        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow();

        variant.markSoldOut();
        productVariantRepository.save(variant);

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(cartItemId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title")
                        .value("Order variant unavailable"));

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectOrderWhenProductIsInactive() throws Exception {
        UUID userId = createUser();
        UUID variantId = createAvailableVariant();
        UUID cartItemId = addItemToCart(userId, variantId);

        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow();

        Product product = productRepository.findById(variant.getProductId())
                .orElseThrow();

        product.deactivate();
        productRepository.save(product);

        assertEquals(
                VariantAvailability.AVAILABLE,
                productVariantRepository.findById(variantId)
                        .orElseThrow()
                        .getAvailability()
        );

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(cartItemId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title")
                        .value("Order variant unavailable"));

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    private UUID createUser() {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();

        UserEntity user = new UserEntity(
                userId,
                "Order Integration User",
                "order-" + userId + "@example.com",
                "test-password-hash",
                true,
                true,
                Set.of(),
                now,
                now
        );

        userRepository.saveAndFlush(user);

        return userId;
    }

    private UUID createAvailableVariant() {
        Category category = categoryRepository.save(
                Category.create("Order Category " + UUID.randomUUID())
        );

        Product product = productRepository.save(
                Product.create(
                        "Integration Product " + UUID.randomUUID(),
                        "Integration product",
                        category.getId(),
                        null
                )
        );

        ProductVariant variant = productVariantRepository.save(
                ProductVariant.create(
                        product.getId(),
                        100,
                        MeasurementUnit.GRAM,
                        new BigDecimal("12.50")
                )
        );

        return variant.getId();
    }

    private UUID addItemToCart(UUID userId, UUID variantId) {
        Cart cart = Cart.create(userId);

        cart.addItem(variantId, 2);
        cartRepository.save(cart);

        return cart.getItems().getFirst().getId();
    }

    private RequestPostProcessor authenticatedUser(UUID userId) {
        return jwt().jwt(token -> token
                .subject(userId.toString())
                .claim("roles", List.of("USER"))
                .claim("email", "order@example.com")
        ).authorities(() -> "ROLE_USER");
    }

    private String orderBody(UUID cartItemId) {
        return """
                {
                    "cartItemIds": ["%s"]
                }
                """.formatted(cartItemId);
    }


    @Test
    void shouldGetOwnOrder() throws Exception {
        UUID userId = createUser();
        Order order = createPersistedOrder(userId);

        mockMvc.perform(get("/orders/{orderId}", order.getId())
                        .with(authenticatedUser(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(order.getId().toString()))
                .andExpect(jsonPath("$.userId")
                        .value(userId.toString()))
                .andExpect(jsonPath("$.status")
                        .value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.totalAmount")
                        .value(30.00))
                .andExpect(jsonPath("$.items.length()")
                        .value(1))
                .andExpect(jsonPath("$.items[0].productName")
                        .value("Chá Verde"))
                .andExpect(jsonPath("$.items[0].quantity")
                        .value(2))
                .andExpect(jsonPath("$.items[0].unitPrice")
                        .value(15.00))
                .andExpect(jsonPath("$.items[0].subtotal")
                        .value(30.00))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void shouldNotAllowAccessToAnotherUsersOrder() throws Exception {
        UUID ownerId = createUser();
        UUID anotherUserId = createUser();

        Order order = createPersistedOrder(ownerId);

        mockMvc.perform(get("/orders/{orderId}", order.getId())
                        .with(authenticatedUser(anotherUserId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Order not found"));
    }

    @Test
    void shouldReturnNotFoundForNonexistentOrder() throws Exception {
        UUID userId = createUser();
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(get("/orders/{orderId}", orderId)
                        .with(authenticatedUser(userId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Order not found"));
    }

    @Test
    void shouldRejectOrderLookupWithoutAuthentication() throws Exception {
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(get("/orders/{orderId}", orderId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldListOnlyAuthenticatedUserOrdersWithPagination() throws Exception {
        UUID userId = createUser();
        UUID anotherUserId = createUser();

        Order oldestOrder = createPersistedOrderAt(
                userId,
                Instant.parse("2026-12-01T10:00:00Z")
        );

        Order middleOrder = createPersistedOrderAt(
                userId,
                Instant.parse("2026-12-01T11:00:00Z")
        );

        Order newestOrder = createPersistedOrderAt(
                userId,
                Instant.parse("2026-12-01T12:00:00Z")
        );

        createPersistedOrderAt(
                anotherUserId,
                Instant.parse("2026-12-01T13:00:00Z")
        );

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("page", "0")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id")
                        .value(newestOrder.getId().toString()))
                .andExpect(jsonPath("$.content[1].id")
                        .value(middleOrder.getId().toString()));

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("page", "1")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id")
                        .value(oldestOrder.getId().toString()));

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("page", "2")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }



    @Test
    void shouldReturnEmptyPageForUserWithoutOrders() throws Exception {
        UUID userId = createUser();
        UUID anotherUserId = createUser();

        createPersistedOrder(anotherUserId);

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.content.length()").value(0));
    }



    @Test
    void shouldRejectInvalidOrderPagination() throws Exception {
        UUID userId = createUser();

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid order pagination"));

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid order pagination"));

        mockMvc.perform(get("/orders")
                        .with(authenticatedUser(userId))
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid order pagination"));
    }

    @Test
    void shouldRejectOrderListWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void shouldRejectOrderCreationWithoutCart() throws Exception {
        UUID userId = createUser();

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Empty cart"));

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectDuplicateCartItemSelection() throws Exception {
        UUID userId = createUser();
        UUID variantId = createAvailableVariant();
        UUID cartItemId = addItemToCart(userId, variantId);

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "cartItemIds": ["%s", "%s"]
                            }
                            """.formatted(cartItemId, cartItemId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid order selection"));

        assertEquals(0L, orderRepository.countByUserId(userId));
    }

    @Test
    void shouldRejectSelectingAnotherUsersCartItem() throws Exception {
        UUID userId = createUser();
        UUID anotherUserId = createUser();

        UUID ownVariantId = createAvailableVariant();
        UUID anotherVariantId = createAvailableVariant();

        UUID ownCartItemId = addItemToCart(userId, ownVariantId);
        UUID anotherCartItemId = addItemToCart(
                anotherUserId,
                anotherVariantId
        );

        mockMvc.perform(post("/orders")
                        .with(authenticatedUser(userId))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "cartItemIds": ["%s", "%s"]
                            }
                            """.formatted(ownCartItemId, anotherCartItemId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title")
                        .value("Invalid order selection"));

        assertEquals(0L, orderRepository.countByUserId(userId));
        assertEquals(0L, orderRepository.countByUserId(anotherUserId));
    }

    private Order createPersistedOrder(UUID userId) {
        OrderItem item = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Chá Verde",
                100,
                "GRAM",
                2,
                new BigDecimal("15.00")
        );

        Order order = Order.create(
                userId,
                List.of(item)
        );

        return orderRepository.save(order);
    }


    private Order createPersistedOrderAt(UUID userId, Instant createdAt) {
        OrderItem item = OrderItem.create(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Chá Verde",
                100,
                "GRAM",
                2,
                new BigDecimal("15.00")
        );

        Order order = Order.restore(
                UUID.randomUUID(),
                userId,
                List.of(item),
                OrderStatus.PENDING_PAYMENT,
                createdAt,
                createdAt
        );

        return orderRepository.save(order);
    }
}
