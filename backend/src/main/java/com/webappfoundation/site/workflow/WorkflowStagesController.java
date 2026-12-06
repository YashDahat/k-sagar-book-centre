package com.webappfoundation.site.workflow;

import com.webappfoundation.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Public stage definitions per workflow + the signed-in customer's order progress timeline. */
@RestController
@RequestMapping("/api/v1")
public class WorkflowStagesController {

    private final OrderProgressService orderProgressService;

    public WorkflowStagesController(OrderProgressService orderProgressService) {
        this.orderProgressService = orderProgressService;
    }

    @GetMapping("/workflows/{code}/stages")
    public List<OrderProgressService.StageView> stages(@PathVariable String code) {
        return orderProgressService.stages(code);
    }

    @GetMapping("/order-progress/{orderId}")
    public OrderProgressService.OrderProgress progress(@CurrentUser Integer userId, @PathVariable Long orderId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in");
        }
        return orderProgressService.progress(userId, orderId);
    }
}
