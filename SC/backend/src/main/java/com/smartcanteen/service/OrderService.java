package com.smartcanteen.service;

import com.smartcanteen.dto.OrderDtos.*;
import com.smartcanteen.entity.*;
import com.smartcanteen.enums.*;
import com.smartcanteen.exception.BadRequestException;
import com.smartcanteen.exception.ConflictException;
import com.smartcanteen.exception.ForbiddenOperationException;
import com.smartcanteen.exception.ResourceNotFoundException;
import com.smartcanteen.repository.FoodItemRepository;
import com.smartcanteen.repository.OrderRepository;
import com.smartcanteen.repository.PaymentRepository;
import com.smartcanteen.repository.UserRepository;
import com.smartcanteen.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class OrderService {

    private static final Pattern UPI_TXN_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{6,50}$");
    private static final DateTimeFormatter ORDER_NUM_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final List<OrderStatus> ACTIVE_QUEUE_STATUSES = List.of(
            OrderStatus.PLACED,
            OrderStatus.ACCEPTED,
            OrderStatus.PREPARING,
            OrderStatus.READY
    );

    private final OrderRepository orderRepository;
    private final FoodItemRepository foodItemRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(
            OrderRepository orderRepository,
            FoodItemRepository foodItemRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository
    ) {
        this.orderRepository = orderRepository;
        this.foodItemRepository = foodItemRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request,
            String idempotencyKey,
            UserPrincipal principal
    ) {
        String normalizedKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : null;

        if (normalizedKey != null) {
            Optional<Order> existing = orderRepository.findByIdempotencyKey(normalizedKey);
            if (existing.isPresent()) {
                Order found = existing.get();
                if (!found.getStudent().getId().equals(principal.getId())) {
                    throw new ConflictException("Idempotency key belongs to another user");
                }
                return toResponse(found);
            }
        }

        User student = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found"));

        // Merge duplicate foodItemId entries cleanly
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (OrderItemRequest itemReq : request.items()) {
            mergedQuantities.merge(itemReq.foodItemId(), itemReq.quantity(), Integer::sum);
        }

        // Validate items and determine if any item requires compulsory UPI payment
        List<FoodItem> resolvedFoods = new ArrayList<>();
        List<String> compulsoryItems = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            FoodItem food = foodItemRepository.findByIdAndActiveTrue(entry.getKey())
                    .orElseThrow(() -> new BadRequestException("Requested food item is not available on the menu"));
            if (!food.isAvailable()) {
                throw new BadRequestException("Item '" + food.getName() + "' is currently unavailable");
            }
            if (entry.getValue() <= 0) {
                throw new BadRequestException("Quantity must be a positive integer");
            }
            resolvedFoods.add(food);
            if (food.isCompulsoryPayment()) {
                compulsoryItems.add(food.getName());
            }
        }

        boolean hasUpiTxn = request.upiTransactionId() != null && !request.upiTransactionId().isBlank();
        PaymentMethod chosenMethod;
        if (!compulsoryItems.isEmpty()) {
            if (request.paymentMethod() == PaymentMethod.COUNTER) {
                throw new BadRequestException(
                        "UPI payment is compulsory for: " + String.join(", ", compulsoryItems)
                );
            }
            chosenMethod = PaymentMethod.UPI;
        } else if (request.paymentMethod() != null) {
            chosenMethod = request.paymentMethod();
        } else {
            chosenMethod = hasUpiTxn ? PaymentMethod.UPI : PaymentMethod.COUNTER;
        }

        String normalizedUpiTxn = null;
        if (chosenMethod == PaymentMethod.UPI) {
            if (!hasUpiTxn) {
                throw new BadRequestException(
                        !compulsoryItems.isEmpty()
                                ? "UPI Transaction ID (UTR) is compulsory for: " + String.join(", ", compulsoryItems)
                                : "UPI Transaction ID (UTR) is required for UPI payment"
                );
            }
            normalizedUpiTxn = request.upiTransactionId().trim().toUpperCase();
            if (!UPI_TXN_PATTERN.matcher(normalizedUpiTxn).matches()) {
                throw new BadRequestException(
                        "UPI Transaction ID must be 6-50 alphanumeric characters (hyphens/underscores allowed)"
                );
            }
            if (paymentRepository.existsByUpiTransactionIdIgnoreCase(normalizedUpiTxn)) {
                throw new ConflictException("This UPI Transaction ID has already been used for another order");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber(now));
        order.setIdempotencyKey(normalizedKey);
        order.setStudent(student);
        order.setStatus(OrderStatus.PLACED);
        order.setPaymentStatus(chosenMethod == PaymentMethod.UPI ? PaymentStatus.PAID : PaymentStatus.PENDING);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        order.setUpdatedBy(student);

        BigDecimal total = BigDecimal.ZERO;
        for (FoodItem food : resolvedFoods) {
            int qty = mergedQuantities.get(food.getId());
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
        payment.setMethod(chosenMethod);
        if (chosenMethod == PaymentMethod.UPI) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setUpiTransactionId(normalizedUpiTxn);
            if (request.upiVpa() != null && !request.upiVpa().isBlank()) {
                payment.setUpiVpa(request.upiVpa().trim());
            }
            payment.setReceivedAt(now);
        } else {
            payment.setStatus(PaymentStatus.PENDING);
        }
        order.setPayment(payment);

        Order saved = orderRepository.save(order);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(UserPrincipal principal) {
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(principal.getId())
                .stream()
                .map(OrderService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, UserPrincipal principal) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (principal.getRole() == Role.STUDENT && !order.getStudent().getId().equals(principal.getId())) {
            throw new ForbiddenOperationException("You do not have permission to view another student's order");
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, UserPrincipal principal) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (principal.getRole() == Role.STUDENT && !order.getStudent().getId().equals(principal.getId())) {
            throw new ForbiddenOperationException("You do not have permission to cancel another student's order");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new BadRequestException("Order can only be cancelled while in PLACED status");
        }

        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        order.setStatus(OrderStatus.CANCELLED);
        order.setUpdatedBy(actor);
        order.setUpdatedAt(LocalDateTime.now());
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getStaffOrderQueue(boolean includeCompleted) {
        List<Order> orders = includeCompleted
                ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByStatusInOrderByCreatedAtAsc(ACTIVE_QUEUE_STATUSES);
        return orders.stream().map(OrderService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrdersForAdmin() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(OrderService::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus targetStatus, UserPrincipal staffPrincipal) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        User staffUser = userRepository.findById(staffPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff account not found"));

        OrderStatus current = order.getStatus();
        if (!isValidTransition(current, targetStatus)) {
            throw new BadRequestException("Invalid order status transition from " + current + " to " + targetStatus);
        }

        if (targetStatus == OrderStatus.COLLECTED) {
            if (order.getPaymentStatus() != PaymentStatus.PAID) {
                throw new BadRequestException("Counter payment must be recorded before confirming order collection");
            }
            order.setCollectedAt(LocalDateTime.now());
        }

        order.setStatus(targetStatus);
        order.setUpdatedBy(staffUser);
        order.setUpdatedAt(LocalDateTime.now());
        return toResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse confirmCollection(Long orderId, UserPrincipal staffPrincipal) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        User staffUser = userRepository.findById(staffPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff account not found"));

        if (order.getStatus() != OrderStatus.READY) {
            throw new BadRequestException("Order must be in READY status before confirming collection");
        }
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BadRequestException("Counter payment must be recorded before confirming collection");
        }

        LocalDateTime now = LocalDateTime.now();
        order.setStatus(OrderStatus.COLLECTED);
        order.setCollectedAt(now);
        order.setUpdatedBy(staffUser);
        order.setUpdatedAt(now);
        return toResponse(orderRepository.save(order));
    }

    private boolean isValidTransition(OrderStatus current, OrderStatus target) {
        return switch (current) {
            case PLACED -> target == OrderStatus.ACCEPTED || target == OrderStatus.CANCELLED;
            case ACCEPTED -> target == OrderStatus.PREPARING;
            case PREPARING -> target == OrderStatus.READY;
            case READY -> target == OrderStatus.COLLECTED;
            case COLLECTED, CANCELLED -> false;
        };
    }

    private String generateOrderNumber(LocalDateTime now) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "ORD-" + ORDER_NUM_FMT.format(now) + "-" + suffix;
    }

    public static OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(oi -> new OrderItemResponse(
                        oi.getId(),
                        oi.getFoodItem().getId(),
                        oi.getItemNameSnapshot(),
                        oi.getUnitPriceSnapshot(),
                        oi.getQuantity(),
                        oi.getLineTotal()
                ))
                .toList();

        PaymentResponse paymentResponse = null;
        if (order.getPayment() != null) {
            Payment p = order.getPayment();
            paymentResponse = new PaymentResponse(
                    p.getId(),
                    p.getAmount(),
                    p.getMethod(),
                    p.getStatus(),
                    p.getUpiTransactionId(),
                    p.getUpiVpa(),
                    p.getReceivedBy() != null ? p.getReceivedBy().getName() : null,
                    p.getReceivedAt()
            );
        }

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStudent().getId(),
                order.getStudent().getName(),
                order.getStudent().getEmail(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                order.getCollectedAt(),
                itemResponses,
                paymentResponse
        );
    }
}
