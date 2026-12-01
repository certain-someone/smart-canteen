package com.smartcanteen.service;

import com.smartcanteen.dto.OrderDtos.OrderResponse;
import com.smartcanteen.entity.Order;
import com.smartcanteen.entity.Payment;
import com.smartcanteen.entity.User;
import com.smartcanteen.enums.OrderStatus;
import com.smartcanteen.enums.PaymentMethod;
import com.smartcanteen.enums.PaymentStatus;
import com.smartcanteen.exception.BadRequestException;
import com.smartcanteen.exception.ResourceNotFoundException;
import com.smartcanteen.repository.OrderRepository;
import com.smartcanteen.repository.UserRepository;
import com.smartcanteen.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PaymentService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public PaymentService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse recordCounterPayment(Long orderId, UserPrincipal staffPrincipal) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Cannot record payment for a cancelled order");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("Counter payment has already been recorded for this order");
        }

        User staffUser = userRepository.findById(staffPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Staff account not found"));

        LocalDateTime now = LocalDateTime.now();
        Payment payment = order.getPayment();
        if (payment == null) {
            payment = new Payment();
            payment.setOrder(order);
            payment.setAmount(order.getTotalAmount());
            payment.setMethod(PaymentMethod.COUNTER);
            order.setPayment(payment);
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setReceivedBy(staffUser);
        payment.setReceivedAt(now);

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setUpdatedBy(staffUser);
        order.setUpdatedAt(now);

        Order saved = orderRepository.save(order);
        return OrderService.toResponse(saved);
    }
}
