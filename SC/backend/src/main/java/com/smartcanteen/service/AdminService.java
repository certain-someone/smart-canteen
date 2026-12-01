package com.smartcanteen.service;

import com.smartcanteen.dto.AdminDtos.*;
import com.smartcanteen.entity.Order;
import com.smartcanteen.entity.OrderItem;
import com.smartcanteen.entity.User;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentStatus;
import com.smartcanteen.enums.Role;
import com.smartcanteen.exception.BadRequestException;
import com.smartcanteen.exception.ConflictException;
import com.smartcanteen.exception.ResourceNotFoundException;
import com.smartcanteen.repository.OrderRepository;
import com.smartcanteen.repository.PaymentRepository;
import com.smartcanteen.repository.UserRepository;
import com.smartcanteen.security.UserPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            UserRepository userRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(AdminService::toUserResponse)
                .toList();
    }

    @Transactional
    public AdminUserResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateUserRole(Long userId, Role role, UserPrincipal adminPrincipal) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getId().equals(adminPrincipal.getId()) && role != Role.ADMIN) {
            throw new BadRequestException("You cannot remove your own ADMIN role");
        }
        user.setRole(role);
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateUserActive(Long userId, boolean active, UserPrincipal adminPrincipal) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getId().equals(adminPrincipal.getId()) && !active) {
            throw new BadRequestException("You cannot deactivate your own account");
        }
        user.setActive(active);
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long userId, UserPrincipal adminPrincipal) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getId().equals(adminPrincipal.getId())) {
            throw new BadRequestException("You cannot delete your own account");
        }
        if (orderRepository.existsByStudentId(userId)
                || orderRepository.existsByUpdatedById(userId)
                || paymentRepository.existsByReceivedById(userId)) {
            throw new ConflictException(
                    "User is referenced by existing orders or payments. Disable the account instead."
            );
        }
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public AdminReportResponse generateSalesReport(LocalDate from, LocalDate to) {
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(29);
        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new BadRequestException("'from' date must be on or before 'to' date");
        }

        LocalDateTime startDt = effectiveFrom.atStartOfDay();
        LocalDateTime endDt = effectiveTo.plusDays(1).atStartOfDay().minusNanos(1);
        List<Order> orders = orderRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(startDt, endDt);

        long collected = 0;
        long cancelled = 0;
        long active = 0;
        BigDecimal paidRevenue = BigDecimal.ZERO;
        BigDecimal pendingCounter = BigDecimal.ZERO;

        Map<Long, ItemAccumulator> itemAgg = new HashMap<>();
        Map<LocalDate, DailyAccumulator> dailyAgg = new TreeMap<>();

        for (Order o : orders) {
            if (o.getStatus() == OrderStatus.COLLECTED) {
                collected++;
            } else if (o.getStatus() == OrderStatus.CANCELLED) {
                cancelled++;
            } else {
                active++;
            }

            if (o.getStatus() != OrderStatus.CANCELLED) {
                if (o.getPaymentStatus() == PaymentStatus.PAID) {
                    paidRevenue = paidRevenue.add(o.getTotalAmount());
                    LocalDate day = o.getCreatedAt().toLocalDate();
                    DailyAccumulator da = dailyAgg.computeIfAbsent(day, d -> new DailyAccumulator());
                    da.orderCount++;
                    da.revenue = da.revenue.add(o.getTotalAmount());
                } else {
                    pendingCounter = pendingCounter.add(o.getTotalAmount());
                }

                if (o.getStatus() == OrderStatus.COLLECTED && o.getPaymentStatus() == PaymentStatus.PAID) {
                    for (OrderItem oi : o.getItems()) {
                        Long fid = oi.getFoodItem().getId();
                        ItemAccumulator acc = itemAgg.computeIfAbsent(
                                fid,
                                k -> new ItemAccumulator(fid, oi.getItemNameSnapshot())
                        );
                        acc.qty += oi.getQuantity();
                        acc.revenue = acc.revenue.add(oi.getLineTotal());
                    }
                }
            }
        }

        List<TopItemSales> topItems = itemAgg.values().stream()
                .sorted((a, b) -> Integer.compare(b.qty, a.qty))
                .limit(10)
                .map(a -> new TopItemSales(a.foodItemId, a.name, a.qty, a.revenue))
                .toList();

        List<DailySalesPoint> dailySales = dailyAgg.entrySet().stream()
                .map(e -> new DailySalesPoint(e.getKey(), e.getValue().orderCount, e.getValue().revenue))
                .toList();

        return new AdminReportResponse(
                effectiveFrom,
                effectiveTo,
                orders.size(),
                collected,
                cancelled,
                active,
                paidRevenue,
                pendingCounter,
                topItems,
                dailySales
        );
    }

    private static AdminUserResponse toUserResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }

    private static class ItemAccumulator {
        final Long foodItemId;
        final String name;
        int qty = 0;
        BigDecimal revenue = BigDecimal.ZERO;

        ItemAccumulator(Long foodItemId, String name) {
            this.foodItemId = foodItemId;
            this.name = name;
        }
    }

    private static class DailyAccumulator {
        long orderCount = 0;
        BigDecimal revenue = BigDecimal.ZERO;
    }
}
