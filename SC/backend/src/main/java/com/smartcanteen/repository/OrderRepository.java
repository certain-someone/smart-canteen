package com.smartcanteen.repository;

import com.smartcanteen.entity.Order;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    Optional<Order> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    List<Order> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    List<Order> findByStatusInOrderByCreatedAtAsc(List<OrderStatus> statuses);

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"items", "items.foodItem", "student", "payment", "payment.receivedBy"})
    List<Order> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    @EntityGraph(attributePaths = {"items", "items.foodItem"})
    List<Order> findByStatusAndPaymentStatusAndCreatedAtBetween(
            OrderStatus status,
            PaymentStatus paymentStatus,
            LocalDateTime start,
            LocalDateTime end
    );

    boolean existsByStudentId(Long studentId);

    boolean existsByUpdatedById(Long updatedById);
}
