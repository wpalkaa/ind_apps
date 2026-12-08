package pl.edu.ug.cmms.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.edu.ug.cmms.domain.WorkOrder;
import pl.edu.ug.cmms.service.CmmsStore;

@WebMvcTest(WorkOrderController.class)
class WorkOrderControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CmmsStore store;

    @Test
    void listWorkOrdersWithStatusFilter() throws Exception {
        WorkOrder openOrder = new WorkOrder(
                "WO-0043",
                "M-02",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.HIGH,
                WorkOrder.WorkOrderStatus.OPEN,
                LocalDateTime.parse("2026-09-17T10:15:00"),
                null
        );
        when(store.getWorkOrders(WorkOrder.WorkOrderStatus.OPEN)).thenReturn(List.of(openOrder));

        mvc.perform(get("/api/work-orders").param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("WO-0043"))
                .andExpect(jsonPath("$[0].status").value("OPEN"));
    }

    @Test
    void newWorkOrderGives201WithLocation() throws Exception {
        WorkOrder created = new WorkOrder(
                "WO-0046",
                "M-06",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.HIGH,
                WorkOrder.WorkOrderStatus.OPEN,
                LocalDateTime.parse("2026-09-21T06:00:00"),
                null
        );
        when(store.createWorkOrder(
                "M-06",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.HIGH
        )).thenReturn(Optional.of(created));

        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-06", "type": "BREAKDOWN", "priority": "HIGH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/work-orders/WO-0046"))
                .andExpect(jsonPath("$.id").value("WO-0046"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.reportedAt").value("2026-09-21T06:00:00"));
    }

    @Test
    void newWorkOrderForUnknownMachineGives404() throws Exception {
        when(store.createWorkOrder(
                "M-99",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.HIGH
        )).thenReturn(Optional.empty());

        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-99", "type": "BREAKDOWN", "priority": "HIGH"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("machine M-99 does not exist"));
    }

    @Test
    void invalidWorkOrderGives400ProblemWithFields() throws Exception {
        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.machineId").exists())
                .andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.priority").exists());
    }

    @Test
    void criticalPriorityIsRejectedForNonBreakdown() throws Exception {
        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-06", "type": "PREVENTIVE", "priority": "CRITICAL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.priority").exists());
    }

    @Test
    void criticalPriorityIsAllowedForBreakdown() throws Exception {
        WorkOrder created = new WorkOrder(
                "WO-0047",
                "M-06",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.CRITICAL,
                WorkOrder.WorkOrderStatus.OPEN,
                LocalDateTime.parse("2026-09-21T06:00:00"),
                null
        );
        when(store.createWorkOrder(
                "M-06",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.CRITICAL
        )).thenReturn(Optional.of(created));

        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-06", "type": "BREAKDOWN", "priority": "CRITICAL"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("CRITICAL"));
    }

    @Test
    void unknownEnumInBodyGives400Problem() throws Exception {
        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-06", "type": "UNKNOWN", "priority": "HIGH"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void malformedJsonGives400Problem() throws Exception {
        mvc.perform(post("/api/work-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"machineId": "M-06",
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unknownStatusParamGives400Problem() throws Exception {
        mvc.perform(get("/api/work-orders").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void closingOpenWorkOrderGives200() throws Exception {
        WorkOrder closed = new WorkOrder(
                "WO-0043",
                "M-02",
                WorkOrder.WorkOrderType.BREAKDOWN,
                WorkOrder.Priority.HIGH,
                WorkOrder.WorkOrderStatus.DONE,
                LocalDateTime.parse("2026-09-17T10:15:00"),
                LocalDateTime.parse("2026-09-21T06:00:00")
        );
        when(store.closeWorkOrder("WO-0043"))
                .thenReturn(new CmmsStore.CloseResult(CmmsStore.CloseStatus.CLOSED, closed));

        mvc.perform(post("/api/work-orders/WO-0043/close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.closedAt").value("2026-09-21T06:00:00"));
    }

    @Test
    void closingAlreadyFinishedWorkOrderGives409() throws Exception {
        when(store.closeWorkOrder("WO-0043"))
                .thenReturn(new CmmsStore.CloseResult(CmmsStore.CloseStatus.CONFLICT, null));

        mvc.perform(post("/api/work-orders/WO-0043/close"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("work order WO-0043 is already closed"));
    }

    @Test
    void closingMissingWorkOrderGives404() throws Exception {
        when(store.closeWorkOrder("WO-9999"))
                .thenReturn(new CmmsStore.CloseResult(CmmsStore.CloseStatus.NOT_FOUND, null));

        mvc.perform(post("/api/work-orders/WO-9999/close"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("work order WO-9999 does not exist"));
    }
}
