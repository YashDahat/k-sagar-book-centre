package com.webappfoundation.site.workflow;

import com.webappfoundation.exception.ResourceNotFoundException;
import com.webappfoundation.model.OrderStageEvent;
import com.webappfoundation.model.RefundPolicy;
import com.webappfoundation.model.WorkflowStage;
import com.webappfoundation.repository.OrderRepository;
import com.webappfoundation.repository.OrderStageEventRepository;
import com.webappfoundation.service.WorkflowService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read-only: workflow stage definitions and a customer's order progress timeline (ownership-checked). */
@Service
public class OrderProgressService {

    private final OrderRepository orderRepository;
    private final OrderStageEventRepository stageEventRepository;
    private final WorkflowService workflowService;

    public OrderProgressService(OrderRepository orderRepository, OrderStageEventRepository stageEventRepository,
                                WorkflowService workflowService) {
        this.orderRepository = orderRepository;
        this.stageEventRepository = stageEventRepository;
        this.workflowService = workflowService;
    }

    public record StageView(String code, String label, int ordinal, boolean initial, boolean onPaidEntry,
                            boolean terminal, boolean cancelled, boolean cancellable, RefundPolicy refundPolicy,
                            Integer refundPercent, Integer targetMinutes) {}

    public record StageProgress(String code, String label, int ordinal, boolean terminal, boolean cancelled,
                                boolean cancellable, RefundPolicy refundPolicy, Integer refundPercent,
                                Integer targetMinutes, boolean reached, boolean current, Instant enteredAt,
                                Instant expectedBy) {}

    public record OrderProgress(Long orderId, String orderNumber, String workflowCode, String currentStageCode,
                                String currentStageLabel, boolean cancelled, boolean completed,
                                Instant stageEnteredAt, List<StageProgress> stages) {}

    @Transactional(readOnly = true)
    public List<StageView> stages(String workflowCode) {
        List<WorkflowStage> stages = workflowService.stages(workflowCode);
        if (stages.isEmpty()) {
            throw new ResourceNotFoundException("Workflow not found: " + workflowCode);
        }
        return stages.stream().map(s -> new StageView(s.getCode(), s.getLabel(), s.getOrdinal(), s.isInitial(),
                s.isOnPaidEntry(), s.isTerminal(), WorkflowService.CANCELLED_CODE.equals(s.getCode()),
                s.isCancellable(), s.getRefundPolicy(), s.getRefundPercent(), s.getTargetMinutes())).toList();
    }

    @Transactional(readOnly = true)
    public OrderProgress progress(Integer userId, Long orderId) {
        com.webappfoundation.model.Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (order.getUserId() == null || !order.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your order");
        }
        List<WorkflowStage> stages = workflowService.stages(order.getWorkflowCode());
        Map<String, Instant> entered = new HashMap<>();
        for (OrderStageEvent e : stageEventRepository.findByOrderIdOrderByEnteredAtAsc(orderId)) {
            entered.put(e.getStageCode(), e.getEnteredAt());
        }
        String current = order.getCurrentStageCode();
        String currentLabel = current;
        boolean currentTerminal = false;
        List<StageProgress> out = new ArrayList<>();
        for (WorkflowStage s : stages) {
            boolean isCurrent = s.getCode().equals(current);
            if (isCurrent) {
                currentLabel = s.getLabel();
                currentTerminal = s.isTerminal();
            }
            Instant at = entered.get(s.getCode());
            Instant expectedBy = null;
            if (isCurrent && !s.isTerminal() && s.getTargetMinutes() != null) {
                Instant base = order.getStageEnteredAt() != null ? order.getStageEnteredAt() : at;
                if (base != null) {
                    expectedBy = base.plusSeconds(s.getTargetMinutes() * 60L);
                }
            }
            out.add(new StageProgress(s.getCode(), s.getLabel(), s.getOrdinal(), s.isTerminal(),
                    WorkflowService.CANCELLED_CODE.equals(s.getCode()), s.isCancellable(), s.getRefundPolicy(),
                    s.getRefundPercent(), s.getTargetMinutes(), at != null || isCurrent, isCurrent, at, expectedBy));
        }
        boolean cancelled = WorkflowService.CANCELLED_CODE.equals(current);
        return new OrderProgress(order.getId(), order.getOrderNumber(), order.getWorkflowCode(), current, currentLabel,
                cancelled, currentTerminal && !cancelled, order.getStageEnteredAt(), out);
    }
}
