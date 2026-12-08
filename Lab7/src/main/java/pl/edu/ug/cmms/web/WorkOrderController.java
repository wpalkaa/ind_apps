package pl.edu.ug.cmms.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pl.edu.ug.cmms.domain.WorkOrder;
import pl.edu.ug.cmms.service.CmmsStore;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    @CriticalPriorityOnlyForBreakdown
    public record NewWorkOrder(
        @NotBlank String machineId,
        @NotNull WorkOrder.WorkOrderType type,
        @NotNull WorkOrder.Priority priority
    ) {}

    private final CmmsStore store;

    public WorkOrderController(CmmsStore store) {
        this.store = store;
    }

    @GetMapping
    public List<WorkOrder> getAll(
            @RequestParam(name = "status", required = false) WorkOrder.WorkOrderStatus status) {
        return store.getWorkOrders(status);
    }

    @PostMapping
    public ResponseEntity<WorkOrder> create(@Valid @RequestBody NewWorkOrder request) {
        WorkOrder created = store.createWorkOrder(request.machineId(), request.type(), request.priority())
                .orElseThrow(() -> new ApiErrors.NotFoundException("machine " + request.machineId() + " does not exist"));
        return ResponseEntity.created(URI.create("/api/work-orders/" + created.id())).body(created);
    }

    @PostMapping("/{id}/close")
    public WorkOrder close(@PathVariable("id") String id) {
        CmmsStore.CloseResult result = store.closeWorkOrder(id);
        return switch (result.status()) {
            case CLOSED -> result.workOrder();
            case NOT_FOUND -> throw new ApiErrors.NotFoundException("work order " + id + " does not exist");
            case CONFLICT -> throw new ApiErrors.ConflictException("work order " + id + " is already closed");
        };
    }
}
