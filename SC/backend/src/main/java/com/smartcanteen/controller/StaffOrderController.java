package com.smartcanteen.controller;

import com.smartcanteen.dto.OrderDtos.OrderResponse;
import com.smartcanteen.dto.OrderDtos.UpdateOrderStatusRequest;
import com.smartcanteen.security.UserPrincipal;
import com.smartcanteen.service.OrderService;
import com.smartcanteen.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff/orders")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
public class StaffOrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    public StaffOrderController(OrderService orderService, PaymentService paymentService) {
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> listOrders(
            @RequestParam(defaultValue = "false") boolean includeCompleted
    ) {
        return ResponseEntity.ok(orderService.getStaffOrderQueue(includeCompleted));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(orderService.updateOrderStatus(id, request.status(), principal));
    }

    @PostMapping("/{id}/payment")
    public ResponseEntity<OrderResponse> recordCounterPayment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(paymentService.recordCounterPayment(id, principal));
    }

    @PostMapping("/{id}/collection")
    public ResponseEntity<OrderResponse> confirmCollection(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(orderService.confirmCollection(id, principal));
    }
}
