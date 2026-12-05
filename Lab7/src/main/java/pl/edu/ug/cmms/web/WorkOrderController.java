package pl.edu.ug.cmms.web;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pl.edu.ug.cmms.domain.WorkOrder;
import pl.edu.ug.cmms.service.CmmsStore;

@RestController
@RequestMapping("/api/work-orders")
public class WorkOrderController {

    public record NewWorkOrder(
        String machineId,
        WorkOrder.WorkOrderType type,
        WorkOrder.Priority priority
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
    public ResponseEntity<WorkOrder> create(@RequestBody NewWorkOrder request) {
        return store.createWorkOrder(request.machineId(), request.type(), request.priority())
            .map(wo -> ResponseEntity.created(URI.create("/api/work-orders/" + wo.id())).body(wo))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<WorkOrder> close(@PathVariable("id") String id) {
        CmmsStore.CloseResult result = store.closeWorkOrder(id);
        return switch (result.status()) {
            case CLOSED -> ResponseEntity.ok(result.workOrder());
            case NOT_FOUND -> ResponseEntity.notFound().build();
            case CONFLICT -> ResponseEntity.status(HttpStatus.CONFLICT).build();
        };
    }
}
