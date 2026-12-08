package pl.edu.ug.cmms.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.xpath;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.edu.ug.cmms.domain.Machine;
import pl.edu.ug.cmms.service.CmmsStore;

@WebMvcTest(MachineController.class)
class MachineControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CmmsStore store;

    private static final Machine M01 = new Machine(
            "M-01", "Tokarka CNC 1", Machine.MachineType.CNC_LATHE, "A", LocalDate.parse("2019-03-02"));
    private static final Machine M06 = new Machine(
            "M-06", "Prasa hydrauliczna 1", Machine.MachineType.HYDRAULIC_PRESS, "B", LocalDate.parse("2019-10-19"));

    @Test
    void listMachinesReturnsJson() throws Exception {
        when(store.getMachines(null)).thenReturn(List.of(M01, M06));

        mvc.perform(get("/api/machines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("M-01"));
    }

    @Test
    void listMachinesFiltersByHall() throws Exception {
        when(store.getMachines("A")).thenReturn(List.of(M01));

        mvc.perform(get("/api/machines").param("hall", "A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].hall").value("A"));
    }

    @Test
    void singleMachineSupportsXml() throws Exception {
        when(store.getMachineById("M-06")).thenReturn(Optional.of(M06));

        mvc.perform(get("/api/machines/M-06").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML))
                .andExpect(xpath("/Machine/id").string("M-06"));
    }

    @Test
    void missingMachineGives404Problem() throws Exception {
        when(store.getMachineById("M-99")).thenReturn(Optional.empty());

        mvc.perform(get("/api/machines/M-99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("machine M-99 does not exist"));
    }
}
