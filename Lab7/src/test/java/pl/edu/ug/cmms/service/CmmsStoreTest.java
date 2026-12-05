package pl.edu.ug.cmms.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.edu.ug.cmms.config.SampleData;
import pl.edu.ug.cmms.domain.WorkOrder;

class CmmsStoreTest {

    private static final LocalDateTime FIXED_TIME = LocalDateTime.parse("2026-09-21T06:00:00");
    private CmmsStore store;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_TIME.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        store = new CmmsStore(
                new ArrayList<>(SampleData.machines()),
                new ArrayList<>(SampleData.workOrders()),
                clock
        );
    }

    @Test
    void machinesCanBeFilteredByHall() {
        assertEquals(9, store.getMachines(null).size());
        assertEquals(3, store.getMachines("A").size());
        assertTrue(store.getMachineById("M-06").isPresent());
        assertTrue(store.getMachineById("M-99").isEmpty());
    }

    @Test
    void workOrdersCanBeFilteredByStatus() {
        assertEquals(45, store.getWorkOrders(null).size());
        assertEquals(4, store.getWorkOrders(WorkOrder.WorkOrderStatus.OPEN).size());
        assertEquals(1, store.getWorkOrders(WorkOrder.WorkOrderStatus.IN_PROGRESS).size());
    }

    @Test
    void createWorkOrderAssignsSequentialIdAndClockTime() {
        Optional<WorkOrder> created = store.createWorkOrder(
                "M-06", WorkOrder.WorkOrderType.BREAKDOWN, WorkOrder.Priority.HIGH);

        assertTrue(created.isPresent());
        assertEquals("WO-0046", created.get().id());
        assertEquals(WorkOrder.WorkOrderStatus.OPEN, created.get().status());
        assertEquals(FIXED_TIME, created.get().reportedAt());
        assertTrue(store.createWorkOrder("M-99", WorkOrder.WorkOrderType.BREAKDOWN, WorkOrder.Priority.HIGH).isEmpty());
    }

    @Test
    void closeWorkOrderHandlesClosedConflictAndNotFound() {
        CmmsStore.CloseResult first = store.closeWorkOrder("WO-0043");
        assertEquals(CmmsStore.CloseStatus.CLOSED, first.status());
        assertEquals(WorkOrder.WorkOrderStatus.DONE, first.workOrder().status());
        assertEquals(FIXED_TIME, first.workOrder().closedAt());

        CmmsStore.CloseResult second = store.closeWorkOrder("WO-0043");
        assertEquals(CmmsStore.CloseStatus.CONFLICT, second.status());

        CmmsStore.CloseResult cancelled = store.closeWorkOrder("WO-0006");
        assertEquals(CmmsStore.CloseStatus.CONFLICT, cancelled.status());

        CmmsStore.CloseResult missing = store.closeWorkOrder("WO-9999");
        assertEquals(CmmsStore.CloseStatus.NOT_FOUND, missing.status());
    }
}
