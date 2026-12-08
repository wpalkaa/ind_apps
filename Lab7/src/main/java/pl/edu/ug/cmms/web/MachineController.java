package pl.edu.ug.cmms.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pl.edu.ug.cmms.domain.Machine;
import pl.edu.ug.cmms.service.CmmsStore;

@RestController
@RequestMapping("/api/machines")
public class MachineController {
    
    private final CmmsStore store;

    public MachineController(CmmsStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Machine> all(@RequestParam(name = "hall", required = false) String hall) {
        return store.getMachines(hall);
    }

    @GetMapping("/{id}")
    public Machine one(@PathVariable("id") String id) {
        return store.getMachineById(id)
                .orElseThrow(() -> new ApiErrors.NotFoundException("machine " + id + " does not exist"));
    }
}
