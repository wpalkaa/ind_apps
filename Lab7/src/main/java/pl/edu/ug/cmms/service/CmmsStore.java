package pl.edu.ug.cmms.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import pl.edu.ug.cmms.domain.Machine;
import pl.edu.ug.cmms.domain.WorkOrder;
import pl.edu.ug.cmms.domain.WorkOrder.WorkOrderStatus;

@Service 
public class CmmsStore {
    public enum CloseStatus {
        CLOSED,
        NOT_FOUND,
        CONFLICT
    }

    public record CloseResult(CloseStatus status, WorkOrder workOrder) {};

    private final List<Machine> machines;
    private final List<WorkOrder> workOrders;
    private final Clock clock;

    public CmmsStore(List<Machine> machines, List<WorkOrder> workOrders, Clock clock) {
        this.machines = machines;
        this.workOrders = workOrders;
        this.clock = clock;
    }

    public synchronized List<Machine> getMachines(String hall) {
        if( hall == null || hall.isBlank() ) {
            return List.copyOf(machines);
        }
        return machines.stream()
            .filter(m -> m.hall().equals(hall))
            .toList();
    }

    public synchronized Optional<Machine> getMachineById(String id) {
        return machines.stream()
            .filter(m -> m.id().equals(id))
            .findFirst();
    }

    public synchronized List<WorkOrder> getWorkOrders(WorkOrder.WorkOrderStatus status) {
        if( status == null ) {
            return List.copyOf(workOrders);
        }
        return workOrders.stream()
            .filter(wo -> wo.status() == status)
            .toList();
    }

    public synchronized Optional<WorkOrder> createWorkOrder(
        String machineId,
        WorkOrder.WorkOrderType type,
        WorkOrder.Priority priority
    ) {
        boolean machineExists = machines.stream().anyMatch(m -> m.id().equals(machineId));
        if( !machineExists ) {
            return Optional.empty();
        }

        int nextNumber = workOrders.stream()
            .map(WorkOrder::id)
            .filter(id -> id.startsWith("WO-"))
            .mapToInt(id -> Integer.parseInt(id.substring(3)))
            .max()
            .orElse(0) + 1;

        WorkOrder created = new WorkOrder(
            String.format("WO-%04d", nextNumber),
            machineId,
            type,
            priority,
            WorkOrderStatus.OPEN,
            LocalDateTime.now(clock),
            null
        );
        workOrders.add(created);
        return Optional.of(created);
    }

    public synchronized CloseResult closeWorkOrder(String id) {
        for( int i = 0; i < workOrders.size() ; i++ ) {
            WorkOrder existing = workOrders.get(i);
            
            if(!existing.id().equals(id)) {
                continue;
            }

            if(existing.status() == WorkOrderStatus.DONE || existing.status() == WorkOrderStatus.CANCELLED) {
                return new CloseResult(CloseStatus.CONFLICT, null);
            }
            WorkOrder closed = new WorkOrder(
                existing.id(),
                existing.machineId(),
                existing.type(),
                existing.priority(),
                WorkOrderStatus.DONE,
                existing.reportedAt(),
                LocalDateTime.now(clock)
            );

            workOrders.set(i, closed);
            return new CloseResult(CloseStatus.CLOSED, closed);
        }

        return new CloseResult(CloseStatus.NOT_FOUND, null);
    }
}
