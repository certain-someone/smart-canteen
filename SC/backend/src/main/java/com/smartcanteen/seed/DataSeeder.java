package com.smartcanteen.seed;

import com.smartcanteen.entity.*;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentMethod;
import com.smartcanteen.enums.PaymentStatus;
import com.smartcanteen.enums.Role;
import com.smartcanteen.repository.FoodItemRepository;
import com.smartcanteen.repository.OrderRepository;
import com.smartcanteen.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final FoodItemRepository foodItemRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UserRepository userRepository,
            FoodItemRepository foodItemRepository,
            OrderRepository orderRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.foodItemRepository = foodItemRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0 || foodItemRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial Smart Canteen users, menu items, and 6 weeks of historical orders...");

        User admin = createUser("Canteen Administrator", "admin@canteen.edu", "Admin@123", Role.ADMIN);
        User staff = createUser("Ramesh Counter Staff", "staff@canteen.edu", "Staff@123", Role.STAFF);
        User student1 = createUser("Aarav Sharma", "student@canteen.edu", "Student@123", Role.STUDENT);
        User student2 = createUser("Priya Nair", "priya@canteen.edu", "Student@123", Role.STUDENT);
        userRepository.saveAll(List.of(admin, staff, student1, student2));

        List<FoodItem> items = List.of(
                createItem("Samosa (2 pcs)", "Crispy potato-stuffed pastry served with mint and tamarind chutney", "Snacks", "25.00", true, false),
                createItem("Masala Dosa", "South Indian rice crepe stuffed with spiced potato masala and sambar", "South Indian", "60.00", true, true),
                createItem("Veg Grilled Sandwich", "Toasted multigrain sandwich with spiced veggies, chutney and cheese", "Snacks", "45.00", true, false),
                createItem("Cold Coffee", "Chilled blended espresso coffee with milk and chocolate drizzle", "Beverages", "50.00", true, false),
                createItem("Rajma Chawal", "Slow-cooked kidney bean curry served over steamed basmati rice", "Meals", "80.00", true, true),
                createItem("Masala Chai", "Freshly brewed Indian spiced tea with ginger and cardamom", "Beverages", "15.00", true, false),
                createItem("Paneer Tikka Roll", "Char-grilled cottage cheese wrapped in flaky paratha with mint mayo", "Wraps", "75.00", true, true),
                createItem("Veg Masala Maggi", "Hot noodle bowl tossed with mixed vegetables and house spices", "Quick Bites", "40.00", true, false),
                createItem("Chole Bhature", "Spiced chickpea curry paired with two fluffy fried bhature", "Meals", "85.00", true, true),
                createItem("Idli Sambar (3 pcs)", "Steamed rice cakes served with hot lentil sambar and coconut chutney", "South Indian", "40.00", true, false),
                createItem("Fresh Lime Soda", "Chilled sparkling sweet-and-salt lime cooler (currently out of stock)", "Beverages", "30.00", false, false),
                createItem("Cheese Corn Momos", "Brand-new steamed dumplings stuffed with sweet corn and melted cheese", "Quick Bites", "70.00", true, true)
        );
        List<FoodItem> savedItems = foodItemRepository.saveAll(items);

        // First 10 items get 6 weeks (42 days) of weekday historical orders.
        // Item 10 (Fresh Lime Soda) gets 1 historical day only (<2 periods -> insufficient data).
        // Item 11 (Cheese Corn Momos) gets 0 historical orders (brand-new -> insufficient data).
        Random random = new Random(20261125L);
        List<Order> ordersToSave = new ArrayList<>();
        LocalDate today = LocalDate.now();
        int orderSeq = 1001;

        for (int daysAgo = 42; daysAgo >= 1; daysAgo--) {
            LocalDate date = today.minusDays(daysAgo);
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.SUNDAY) {
                continue;
            }
            int dailyOrderCount = (dow == DayOfWeek.SATURDAY) ? 4 : 6;

            for (int o = 0; o < dailyOrderCount; o++) {
                User buyer = (o % 2 == 0) ? student1 : student2;
                LocalTime time = LocalTime.of(9 + (o % 7), 10 + random.nextInt(45));
                LocalDateTime created = LocalDateTime.of(date, time);
                LocalDateTime collected = created.plusMinutes(12 + random.nextInt(15));

                Order order = new Order();
                order.setOrderNumber("ORD-" + date.toString().replace("-", "") + "-" + (orderSeq++));
                order.setStudent(buyer);
                order.setStatus(OrderStatus.COLLECTED);
                order.setPaymentStatus(PaymentStatus.PAID);
                order.setCreatedAt(created);
                order.setUpdatedAt(collected);
                order.setCollectedAt(collected);
                order.setUpdatedBy(staff);

                BigDecimal total = BigDecimal.ZERO;
                // Pick 2 or 3 distinct items from the first 10 items
                int lineCount = 2 + random.nextInt(2);
                List<Integer> pickedIndices = new ArrayList<>();
                for (int l = 0; l < lineCount; l++) {
                    int idx = (o * 2 + l + daysAgo) % 10;
                    if (pickedIndices.contains(idx)) {
                        idx = (idx + 1) % 10;
                    }
                    pickedIndices.add(idx);

                    FoodItem item = savedItems.get(idx);
                    int qty = 1 + random.nextInt(3);
                    BigDecimal lineTotal = item.getPrice().multiply(BigDecimal.valueOf(qty));

                    OrderItem oi = new OrderItem();
                    oi.setFoodItem(item);
                    oi.setItemNameSnapshot(item.getName());
                    oi.setUnitPriceSnapshot(item.getPrice());
                    oi.setQuantity(qty);
                    oi.setLineTotal(lineTotal);
                    order.addItem(oi);
                    total = total.add(lineTotal);
                }

                // Give Fresh Lime Soda (index 10) a single historical order so it stays below min-periods=2
                if (daysAgo == 10 && o == 0) {
                    FoodItem lime = savedItems.get(10);
                    OrderItem oi = new OrderItem();
                    oi.setFoodItem(lime);
                    oi.setItemNameSnapshot(lime.getName());
                    oi.setUnitPriceSnapshot(lime.getPrice());
                    oi.setQuantity(2);
                    oi.setLineTotal(lime.getPrice().multiply(BigDecimal.valueOf(2)));
                    order.addItem(oi);
                    total = total.add(oi.getLineTotal());
                }

                order.setTotalAmount(total);

                Payment payment = new Payment();
                payment.setOrder(order);
                payment.setAmount(total);
                payment.setMethod(PaymentMethod.UPI);
                payment.setStatus(PaymentStatus.PAID);
                payment.setUpiTransactionId("UPIHIST" + order.getOrderNumber().replaceAll("[^A-Z0-9]", ""));
                payment.setUpiVpa("student@okicici");
                payment.setReceivedBy(staff);
                payment.setReceivedAt(created);
                order.setPayment(payment);

                ordersToSave.add(order);
            }
        }

        // Seed two active demo orders for today so the staff queue has immediate live orders
        Order placedDemo = createActiveDemoOrder(
                "ORD-LIVE-" + (orderSeq++),
                student1,
                OrderStatus.PLACED,
                List.of(savedItems.get(0), savedItems.get(5)),
                new int[]{2, 1},
                LocalDateTime.now().minusMinutes(8)
        );
        Order preparingDemo = createActiveDemoOrder(
                "ORD-LIVE-" + (orderSeq++),
                student2,
                OrderStatus.PREPARING,
                List.of(savedItems.get(1), savedItems.get(3)),
                new int[]{1, 1},
                LocalDateTime.now().minusMinutes(15)
        );
        ordersToSave.add(placedDemo);
        ordersToSave.add(preparingDemo);

        orderRepository.saveAll(ordersToSave);
        log.info("Seeded {} users, {} food items, and {} orders.", 4, savedItems.size(), ordersToSave.size());
    }

    private User createUser(String name, String email, String rawPassword, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setActive(true);
        return u;
    }

    private FoodItem createItem(
            String name,
            String description,
            String category,
            String price,
            boolean available,
            boolean compulsoryPayment
    ) {
        FoodItem item = new FoodItem();
        item.setName(name);
        item.setDescription(description);
        item.setCategory(category);
        item.setPrice(new BigDecimal(price));
        item.setAvailable(available);
        item.setCompulsoryPayment(compulsoryPayment);
        item.setActive(true);
        return item;
    }

    private Order createActiveDemoOrder(
            String orderNumber,
            User student,
            OrderStatus status,
            List<FoodItem> foods,
            int[] quantities,
            LocalDateTime createdAt
    ) {
        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setStudent(student);
        order.setStatus(status);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < foods.size(); i++) {
            FoodItem food = foods.get(i);
            int qty = quantities[i];
            BigDecimal lineTotal = food.getPrice().multiply(BigDecimal.valueOf(qty));
            OrderItem oi = new OrderItem();
            oi.setFoodItem(food);
            oi.setItemNameSnapshot(food.getName());
            oi.setUnitPriceSnapshot(food.getPrice());
            oi.setQuantity(qty);
            oi.setLineTotal(lineTotal);
            order.addItem(oi);
            total = total.add(lineTotal);
        }
        order.setTotalAmount(total);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(total);
        payment.setMethod(PaymentMethod.UPI);
        payment.setStatus(PaymentStatus.PAID);
        payment.setUpiTransactionId("UPILIVE" + orderNumber.replaceAll("[^A-Z0-9]", ""));
        payment.setUpiVpa("student@okaxis");
        payment.setReceivedAt(createdAt);
        order.setPayment(payment);
        return order;
    }
}
