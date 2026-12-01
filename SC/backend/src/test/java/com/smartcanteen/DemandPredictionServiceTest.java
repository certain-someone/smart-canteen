package com.smartcanteen;

import com.smartcanteen.dto.PredictionDtos.PredictionEvaluationResponse;
import com.smartcanteen.dto.PredictionDtos.PredictionRunResponse;
import com.smartcanteen.entity.*;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentMethod;
import com.smartcanteen.enums.PaymentStatus;
import com.smartcanteen.enums.Role;
import com.smartcanteen.repository.FoodItemRepository;
import com.smartcanteen.repository.OrderRepository;
import com.smartcanteen.repository.PredictionRunRepository;
import com.smartcanteen.repository.UserRepository;
import com.smartcanteen.service.DemandPredictionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DemandPredictionServiceTest {

    @Autowired private DemandPredictionService demandPredictionService;
    @Autowired private UserRepository userRepository;
    @Autowired private FoodItemRepository foodItemRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private PredictionRunRepository predictionRunRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User student;
    private User staff;
    private FoodItem chai;
    private FoodItem momos;

    @BeforeEach
    void setUp() {
        predictionRunRepository.deleteAll();
        orderRepository.deleteAll();
        foodItemRepository.deleteAll();
        userRepository.deleteAll();

        student = new User();
        student.setName("Student");
        student.setEmail("s@canteen.edu");
        student.setPasswordHash(passwordEncoder.encode("Student@123"));
        student.setRole(Role.STUDENT);
        student = userRepository.save(student);

        staff = new User();
        staff.setName("Staff");
        staff.setEmail("st@canteen.edu");
        staff.setPasswordHash(passwordEncoder.encode("Staff@123"));
        staff.setRole(Role.STAFF);
        staff = userRepository.save(staff);

        chai = new FoodItem();
        chai.setName("Masala Chai");
        chai.setCategory("Beverages");
        chai.setPrice(new BigDecimal("15.00"));
        chai.setAvailable(true);
        chai.setActive(true);
        chai = foodItemRepository.save(chai);

        momos = new FoodItem();
        momos.setName("Cheese Corn Momos");
        momos.setCategory("Quick Bites");
        momos.setPrice(new BigDecimal("70.00"));
        momos.setAvailable(true);
        momos.setActive(true);
        momos = foodItemRepository.save(momos);
    }

    @Test
    void weeklyForecastAndMaeEvaluationUseStrictHeldOutPriorWeeks() {
        LocalDate currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate evalWeekMonday = currentMonday.minusWeeks(1);

        // Prior 3 weeks before evalWeekMonday: 20, 30, 40 -> predicted for eval week = 30
        seedCollectedOrder(evalWeekMonday.minusWeeks(3).plusDays(1).atTime(10, 0), chai, 20);
        seedCollectedOrder(evalWeekMonday.minusWeeks(2).plusDays(2).atTime(10, 0), chai, 30);
        seedCollectedOrder(evalWeekMonday.minusWeeks(1).plusDays(3).atTime(10, 0), chai, 40);

        // Actual in evalWeekMonday: 34 -> AE = |30 - 34| = 4
        seedCollectedOrder(evalWeekMonday.plusDays(1).atTime(11, 0), chai, 34);

        PredictionRunResponse weekly = demandPredictionService.generateWeeklyForecast(currentMonday.plusWeeks(1));
        assertThat(weekly.items()).hasSize(2);

        PredictionEvaluationResponse eval = demandPredictionService.evaluateLatestCompletedWeek();
        assertThat(eval.evaluatedItemCount()).isEqualTo(1);
        assertThat(eval.overallMae()).isEqualTo(4.0);
        assertThat(eval.items().stream().filter(i -> i.foodItemId().equals(momos.getId())).findFirst().orElseThrow().statusMessage())
                .isEqualTo("insufficient data");
    }

    private void seedCollectedOrder(LocalDateTime createdAt, FoodItem food, int qty) {
        Order order = new Order();
        order.setOrderNumber("EVAL-" + System.nanoTime());
        order.setStudent(student);
        order.setStatus(OrderStatus.COLLECTED);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        order.setCollectedAt(createdAt.plusMinutes(5));
        BigDecimal total = food.getPrice().multiply(BigDecimal.valueOf(qty));
        order.setTotalAmount(total);

        OrderItem oi = new OrderItem();
        oi.setFoodItem(food);
        oi.setItemNameSnapshot(food.getName());
        oi.setUnitPriceSnapshot(food.getPrice());
        oi.setQuantity(qty);
        oi.setLineTotal(total);
        order.addItem(oi);

        Payment p = new Payment();
        p.setOrder(order);
        p.setAmount(total);
        p.setMethod(PaymentMethod.COUNTER);
        p.setStatus(PaymentStatus.PAID);
        p.setReceivedBy(staff);
        p.setReceivedAt(createdAt.plusMinutes(5));
        order.setPayment(p);

        orderRepository.save(order);
    }
}
