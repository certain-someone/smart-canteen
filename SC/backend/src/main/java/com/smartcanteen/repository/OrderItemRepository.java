package com.smartcanteen.repository;

import com.smartcanteen.entity.OrderItem;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByFoodItemId(Long foodItemId);

    @Query("""
            SELECT oi.foodItem.id, oi.order.createdAt, SUM(oi.quantity)
            FROM OrderItem oi
            WHERE oi.order.status = :status
              AND oi.order.paymentStatus = :paymentStatus
              AND oi.order.createdAt >= :start
              AND oi.order.createdAt < :end
            GROUP BY oi.foodItem.id, oi.order.createdAt
            """)
    List<Object[]> findCompletedOrderQuantitiesBetween(
            @Param("status") OrderStatus status,
            @Param("paymentStatus") PaymentStatus paymentStatus,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}
