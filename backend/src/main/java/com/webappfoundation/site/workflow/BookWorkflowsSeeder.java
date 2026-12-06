package com.webappfoundation.site.workflow;

import com.webappfoundation.connector.builtin.EmailConnector;
import com.webappfoundation.connector.demo.DemoRefundConnector;
import com.webappfoundation.dto.WorkflowDto;
import com.webappfoundation.model.RefundPolicy;
import com.webappfoundation.service.WorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;

/**
 * Defines K'sagar Book Centre's two processes through the fenced {@link WorkflowService#defineWorkflow}:
 * <ul>
 *   <li>{@code book-order}: buying a book for counter pickup or delivery (the site default).</li>
 *   <li>{@code book-hunt}: a free "find it for me" request that staff work on the board.</li>
 * </ul>
 * Idempotent: defineWorkflow no-ops when the code exists, so admin edits at /admin/workflow survive reboots.
 *
 * <p>Note: a freshly placed order's initial stage fires no connectors (the spine seeds it silently), so the
 * "new order" / "new hunt" store alerts are bound on the onPaidEntry stage, which every order reaches.
 */
@Component
@Order(10)
public class BookWorkflowsSeeder {

    public static final String BOOK_ORDER = "book-order";
    public static final String BOOK_HUNT = "book-hunt";

    private static final Logger log = LoggerFactory.getLogger(BookWorkflowsSeeder.class);

    private final WorkflowService workflowService;

    public BookWorkflowsSeeder(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    public void seed() {
        try {
            workflowService.defineWorkflow(bookOrder());
        } catch (Exception e) {
            log.error("Could not define workflow '{}': {}", BOOK_ORDER, e.getMessage());
        }
        try {
            workflowService.defineWorkflow(bookHunt());
        } catch (Exception e) {
            log.error("Could not define workflow '{}': {}", BOOK_HUNT, e.getMessage());
        }
    }

    private WorkflowDto bookOrder() {
        return WorkflowDto.builder()
                .code(BOOK_ORDER)
                .label("Book order (pickup or delivery)")
                .staffRole("Counter")
                .isDefault(true)
                .stages(List.of(
                        stage("PLACED", "Placed", true, false, false, true, RefundPolicy.FULL, 100, 20, List.of()),
                        stage("CONFIRMED", "Confirmed: pulling it from the shelf", false, true, false, true, RefundPolicy.FULL, 100, 30,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_STORE),
                                        bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage("PACKED", "Packed", false, false, false, true, RefundPolicy.PARTIAL, 90, 60, List.of()),
                        stage("HANDED_OVER", "Ready at counter / Out for delivery", false, false, false, false, RefundPolicy.NONE, null, 240,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage("COMPLETED", "Completed", false, false, true, false, RefundPolicy.NONE, null, null,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage(WorkflowService.CANCELLED_CODE, "Cancelled", false, false, true, false, RefundPolicy.NONE, null, null,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER),
                                        bind(EmailConnector.ID, EmailConnector.EMAIL_STORE),
                                        bind(DemoRefundConnector.ID, DemoRefundConnector.REFUND_ISSUE)))))
                .build();
    }

    private WorkflowDto bookHunt() {
        return WorkflowDto.builder()
                .code(BOOK_HUNT)
                .label("Book hunt (find it for me)")
                .staffRole("Book finder")
                .isDefault(false)
                .stages(List.of(
                        stage("RECEIVED", "Received", true, false, false, true, RefundPolicy.NONE, 0, 15,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_STORE))),
                        stage("HUNTING", "Hunting", false, true, false, true, RefundPolicy.NONE, 0, 30,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_STORE),
                                        bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage("FOUND", "Found: set aside for you", false, false, false, true, RefundPolicy.NONE, 0, 1440,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage("CLOSED", "Closed", false, false, true, false, RefundPolicy.NONE, null, null,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER))),
                        stage(WorkflowService.CANCELLED_CODE, "Cancelled", false, false, true, false, RefundPolicy.NONE, null, null,
                                List.of(bind(EmailConnector.ID, EmailConnector.EMAIL_CUSTOMER)))))
                .build();
    }

    private static WorkflowDto.StageDto stage(String code, String label, boolean initial, boolean onPaidEntry,
                                              boolean terminal, boolean cancellable, RefundPolicy refundPolicy,
                                              Integer refundPercent, Integer targetMinutes,
                                              List<WorkflowDto.BindingDto> bindings) {
        return WorkflowDto.StageDto.builder()
                .code(code).label(label)
                .initial(initial).onPaidEntry(onPaidEntry).terminal(terminal)
                .cancellable(cancellable).refundPolicy(refundPolicy).refundPercent(refundPercent)
                .targetMinutes(targetMinutes)
                .bindings(bindings)
                .build();
    }

    private static WorkflowDto.BindingDto bind(String connectorId, String actionCode) {
        return WorkflowDto.BindingDto.builder()
                .connectorId(connectorId).actionCode(actionCode).enabled(true).params(new HashMap<>())
                .build();
    }
}
