package com.smartcanteen;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcanteen.entity.*;
import com.smartcanteen.enums.*;
import com.smartcanteen.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SmartCanteenAcceptanceTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private FoodItemRepository foodItemRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PredictionRunRepository predictionRunRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin;
    private User staff;
    private User student1;
    private User student2;
    private FoodItem samosa;
    private FoodItem dosa;
    private FoodItem unavailableLime;
    private FoodItem newMomos;

    private String adminToken;
    private String staffToken;
    private String student1Token;
    private String student2Token;

    @BeforeEach
    void setUp() throws Exception {
        predictionRunRepository.deleteAll();
        orderRepository.deleteAll();
        foodItemRepository.deleteAll();
        userRepository.deleteAll();

        admin = saveUser("Admin User", "admin@canteen.edu", "Admin@123", Role.ADMIN);
        staff = saveUser("Staff User", "staff@canteen.edu", "Staff@123", Role.STAFF);
        student1 = saveUser("Student One", "student1@canteen.edu", "Student@123", Role.STUDENT);
        student2 = saveUser("Student Two", "student2@canteen.edu", "Student@123", Role.STUDENT);

        samosa = saveFood("Samosa (2 pcs)", "Snacks", "25.00", true, false);
        dosa = saveFood("Masala Dosa", "South Indian", "60.00", true, true);
        unavailableLime = saveFood("Fresh Lime Soda", "Beverages", "30.00", false, false);
        newMomos = saveFood("Cheese Corn Momos", "Quick Bites", "70.00", true, true);

        adminToken = loginAndGetToken("admin@canteen.edu", "Admin@123");
        staffToken = loginAndGetToken("staff@canteen.edu", "Staff@123");
        student1Token = loginAndGetToken("student1@canteen.edu", "Student@123");
        student2Token = loginAndGetToken("student2@canteen.edu", "Student@123");
    }

    @Test
    void at01_studentRegistersAndLogsInWithValidCredentials() throws Exception {
        Map<String, String> registerPayload = Map.of(
                "name", "New Student",
                "email", "newstudent@canteen.edu",
                "password", "Pass@123"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("STUDENT"));

        Map<String, String> loginPayload = Map.of(
                "email", "newstudent@canteen.edu",
                "password", "Pass@123"
        );
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("STUDENT"));
    }

    @Test
    void at02_studentCannotAccessAdminOrStaffEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/predictions/daily")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void at03_compulsoryUpiItemsEnforceUpiAndOptionalItemsAllowCounterAndGenerateOrderId() throws Exception {
        // Compulsory UPI item (dosa) ordered with COUNTER or without UTR must be rejected
        Map<String, Object> missingUpiReq = Map.of(
                "items", List.of(Map.of("foodItemId", dosa.getId(), "quantity", 1)),
                "paymentMethod", "COUNTER"
        );
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingUpiReq)))
                .andExpect(status().isBadRequest());

        // Valid UPI order succeeds, sets PAID via UPI, and generates Order ID
        Map<String, Object> upiOrderReq = Map.of(
                "items", List.of(
                        Map.of("foodItemId", samosa.getId(), "quantity", 2),
                        Map.of("foodItemId", dosa.getId(), "quantity", 1)
                ),
                "paymentMethod", "UPI",
                "upiTransactionId", "UTR433600001111",
                "upiVpa", "student@okicici"
        );

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .header("Idempotency-Key", "idem-at03-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upiOrderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.orderNumber").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.payment.method").value("UPI"))
                .andExpect(jsonPath("$.payment.upiTransactionId").value("UTR433600001111"))
                .andExpect(jsonPath("$.totalAmount").value(110.00))
                .andExpect(jsonPath("$.items.length()").value(2));

        // Reusing the same UPI Transaction ID on another order must be rejected
        Map<String, Object> dupUpiReq = Map.of(
                "items", List.of(Map.of("foodItemId", samosa.getId(), "quantity", 1)),
                "paymentMethod", "UPI",
                "upiTransactionId", "UTR433600001111"
        );
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .header("Idempotency-Key", "idem-at03-dup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupUpiReq)))
                .andExpect(status().isConflict());

        // Non-compulsory item (samosa) can still choose COUNTER payment
        Map<String, Object> counterReq = Map.of(
                "items", List.of(Map.of("foodItemId", samosa.getId(), "quantity", 1)),
                "paymentMethod", "COUNTER"
        );
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .header("Idempotency-Key", "idem-at03-counter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(counterReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.payment.method").value("COUNTER"));
    }

    @Test
    void at04_studentSubmittingUnavailableItemIsRejected() throws Exception {
        Map<String, Object> orderReq = Map.of(
                "items", List.of(Map.of("foodItemId", unavailableLime.getId(), "quantity", 1)),
                "paymentMethod", "UPI",
                "upiTransactionId", "UTR433600002222"
        );

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Item 'Fresh Lime Soda' is currently unavailable"));
    }

    @Test
    void at05_at06_at07_staffUpdatesStatusesRecordsCounterPaymentAndConfirmsCollection() throws Exception {
        // Place COUNTER order for non-compulsory samosa so AT-06 counter payment can also be verified
        Map<String, Object> counterReq = Map.of(
                "items", List.of(Map.of("foodItemId", samosa.getId(), "quantity", 2)),
                "paymentMethod", "COUNTER"
        );
        MvcResult createRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(counterReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long orderId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Invalid jump PLACED -> READY rejected
        mockMvc.perform(patch("/api/staff/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "READY"))))
                .andExpect(status().isBadRequest());

        // AT-05: PLACED -> ACCEPTED -> PREPARING -> READY
        for (String nextStatus : List.of("ACCEPTED", "PREPARING", "READY")) {
            mockMvc.perform(patch("/api/staff/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + staffToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("status", nextStatus))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(nextStatus));
        }

        // Cannot collect before payment is recorded
        mockMvc.perform(post("/api/staff/orders/" + orderId + "/collection")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isBadRequest());

        // AT-06: Record counter payment
        mockMvc.perform(post("/api/staff/orders/" + orderId + "/payment")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"))
                .andExpect(jsonPath("$.payment.receivedByName").value("Staff User"))
                .andExpect(jsonPath("$.payment.receivedAt").isNotEmpty());

        // AT-07: Confirm collection
        mockMvc.perform(post("/api/staff/orders/" + orderId + "/collection")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COLLECTED"))
                .andExpect(jsonPath("$.collectedAt").isNotEmpty());
    }

    @Test
    void at08_adminChangesAvailabilityCompulsoryPaymentAndSoftDeactivatesOrderedItem() throws Exception {
        Long orderId = placeSampleOrder(student1Token, samosa.getId(), 1);
        assertThat(orderId).isNotNull();

        mockMvc.perform(patch("/api/admin/menu/" + samosa.getId() + "/compulsory-payment")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("compulsoryPayment", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compulsoryPayment").value(true));

        mockMvc.perform(patch("/api/admin/menu/" + samosa.getId() + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("available", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(get("/api/menu")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + samosa.getId() + ")].available").value(false))
                .andExpect(jsonPath("$[?(@.id == " + samosa.getId() + ")].compulsoryPayment").value(true));

        // Soft deactivate item referenced in past order (must not hard-delete)
        mockMvc.perform(delete("/api/admin/menu/" + samosa.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        assertThat(foodItemRepository.findById(samosa.getId())).isPresent();
    }

    @Test
    void at09_at10_predictionsReturnBaselineForecastAndInsufficientData() throws Exception {
        LocalDate targetMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

        // Seed 3 comparable Mondays for Samosa (quantities 10, 14, 12 -> avg 12) + 1 cancelled order (excluded)
        createHistoricalOrder(targetMonday.minusWeeks(1).atTime(10, 0), samosa, 10, OrderStatus.COLLECTED, PaymentStatus.PAID);
        createHistoricalOrder(targetMonday.minusWeeks(2).atTime(10, 0), samosa, 14, OrderStatus.COLLECTED, PaymentStatus.PAID);
        createHistoricalOrder(targetMonday.minusWeeks(3).atTime(10, 0), samosa, 12, OrderStatus.COLLECTED, PaymentStatus.PAID);
        createHistoricalOrder(targetMonday.minusWeeks(1).atTime(11, 0), samosa, 50, OrderStatus.CANCELLED, PaymentStatus.PENDING);

        MvcResult res = mockMvc.perform(get("/api/predictions/daily")
                        .param("date", targetMonday.toString())
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horizon").value("DAILY"))
                .andExpect(jsonPath("$.method").value("HISTORICAL_WEEKDAY_AVERAGE"))
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        JsonNode items = root.get("items");

        JsonNode samosaPred = findItemNode(items, samosa.getId());
        JsonNode momosPred = findItemNode(items, newMomos.getId());

        // AT-09: Samosa forecast = (10 + 14 + 12) / 3 = 12 (cancelled 50 excluded)
        assertThat(samosaPred.get("predictedQuantity").asInt()).isEqualTo(12);
        assertThat(samosaPred.get("statusMessage").asText()).isEqualTo("OK");

        // AT-10: Brand-new Cheese Corn Momos has 0 history -> "insufficient data"
        assertThat(momosPred.get("predictedQuantity").isNull()).isTrue();
        assertThat(momosPred.get("statusMessage").asText()).isEqualTo("insufficient data");
    }

    @Test
    void at11_orderTotalIsRecalculatedFromServerPriceSnapshot() throws Exception {
        Long orderId = placeSampleOrder(student1Token, samosa.getId(), 3); // 3 * 25 = 75

        // Admin raises Samosa price to 35 later
        mockMvc.perform(put("/api/admin/menu/" + samosa.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Samosa (2 pcs)",
                                "description", "Updated price",
                                "category", "Snacks",
                                "price", 35.00,
                                "available", true
                        ))))
                .andExpect(status().isOk());

        // Original order retains unitPriceSnapshot = 25.00 and totalAmount = 75.00
        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(75.00))
                .andExpect(jsonPath("$.items[0].unitPriceSnapshot").value(25.00));
    }

    @Test
    void at12_studentCannotAccessAnotherStudentsOrder() throws Exception {
        Long student1OrderId = placeSampleOrder(student1Token, samosa.getId(), 1);

        mockMvc.perform(get("/api/orders/" + student1OrderId)
                        .header("Authorization", "Bearer " + student2Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void nfr04_idempotencyKeyPreventsDuplicateOrdersAndCancellationPolicyIsEnforced() throws Exception {
        Map<String, Object> orderReq = Map.of(
                "items", List.of(Map.of("foodItemId", dosa.getId(), "quantity", 1)),
                "upiTransactionId", "UTR433600009999"
        );

        MvcResult first = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .header("Idempotency-Key", "same-key-999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult second = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + student1Token)
                        .header("Idempotency-Key", "same-key-999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();

        long id1 = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asLong();
        long id2 = objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asLong();
        assertThat(id1).isEqualTo(id2);

        // Cancel allowed while PLACED
        mockMvc.perform(post("/api/orders/" + id1 + "/cancel")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Second order moved to ACCEPTED cannot be cancelled
        Long order2 = placeSampleOrder(student1Token, samosa.getId(), 1);
        mockMvc.perform(patch("/api/staff/orders/" + order2 + "/status")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "ACCEPTED"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders/" + order2 + "/cancel")
                        .header("Authorization", "Bearer " + student1Token))
                .andExpect(status().isBadRequest());
    }

    private User saveUser(String name, String email, String rawPass, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private FoodItem saveFood(
            String name,
            String category,
            String price,
            boolean available,
            boolean compulsoryPayment
    ) {
        FoodItem f = new FoodItem();
        f.setName(name);
        f.setCategory(category);
        f.setDescription(name);
        f.setPrice(new BigDecimal(price));
        f.setAvailable(available);
        f.setCompulsoryPayment(compulsoryPayment);
        f.setActive(true);
        return foodItemRepository.save(f);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private Long placeSampleOrder(String token, Long foodItemId, int qty) throws Exception {
        Map<String, Object> req = Map.of(
                "items", List.of(Map.of("foodItemId", foodItemId, "quantity", qty)),
                "paymentMethod", "UPI",
                "upiTransactionId", "UTR" + System.nanoTime()
        );
        MvcResult res = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private void createHistoricalOrder(
            LocalDateTime createdAt,
            FoodItem food,
            int qty,
            OrderStatus status,
            PaymentStatus paymentStatus
    ) {
        Order order = new Order();
        order.setOrderNumber("HIST-" + System.nanoTime());
        order.setStudent(student1);
        order.setStatus(status);
        order.setPaymentStatus(paymentStatus);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        if (status == OrderStatus.COLLECTED) {
            order.setCollectedAt(createdAt.plusMinutes(10));
        }
        BigDecimal lineTotal = food.getPrice().multiply(BigDecimal.valueOf(qty));
        order.setTotalAmount(lineTotal);

        OrderItem oi = new OrderItem();
        oi.setFoodItem(food);
        oi.setItemNameSnapshot(food.getName());
        oi.setUnitPriceSnapshot(food.getPrice());
        oi.setQuantity(qty);
        oi.setLineTotal(lineTotal);
        order.addItem(oi);

        Payment p = new Payment();
        p.setOrder(order);
        p.setAmount(lineTotal);
        p.setMethod(PaymentMethod.COUNTER);
        p.setStatus(paymentStatus);
        if (paymentStatus == PaymentStatus.PAID) {
            p.setReceivedBy(staff);
            p.setReceivedAt(createdAt.plusMinutes(10));
        }
        order.setPayment(p);

        orderRepository.save(order);
    }

    private JsonNode findItemNode(JsonNode itemsArray, Long foodId) {
        for (JsonNode node : itemsArray) {
            if (node.get("foodItemId").asLong() == foodId) {
                return node;
            }
        }
        throw new AssertionError("Food item " + foodId + " not found in prediction items");
    }
}
