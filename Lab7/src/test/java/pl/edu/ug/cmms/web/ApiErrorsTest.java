package pl.edu.ug.cmms.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

class ApiErrorsTest {

    private ApiErrors apiErrors;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        apiErrors = new ApiErrors();
        mvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(apiErrors)
                .build();
    }

    @Test
    void notFoundReturns404ProblemDetail() {
        ProblemDetail problem = apiErrors.notFound(new ApiErrors.NotFoundException("machine M-99 does not exist"));

        assertThat(problem.getStatus()).isEqualTo(404);
        assertThat(problem.getTitle()).isEqualTo("Not Found");
        assertThat(problem.getDetail()).isEqualTo("machine M-99 does not exist");
    }

    @Test
    void conflictReturns409ProblemDetail() {
        ProblemDetail problem = apiErrors.conflict(new ApiErrors.ConflictException("work order WO-0043 is already closed"));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getTitle()).isEqualTo("Conflict");
        assertThat(problem.getDetail()).isEqualTo("work order WO-0043 is already closed");
    }

    @Test
    void notFoundExceptionIsSerializedAsProblemJson() throws Exception {
        mvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("item missing"));
    }

    @Test
    void conflictExceptionIsSerializedAsProblemJson() throws Exception {
        mvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("already exists"));
    }

    @Test
    void validationErrorsAreReturnedAsSortedMapInProblemDetail() throws Exception {
        mvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.alpha").exists())
                .andExpect(jsonPath("$.errors.zebra").exists())
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    assertThat(body.indexOf("\"alpha\"")).isLessThan(body.indexOf("\"zebra\""));
                });
    }

    @RestController
    static class TestController {

        record SamplePayload(@NotBlank String zebra, @NotNull Integer alpha) {}

        @GetMapping("/test/not-found")
        void notFound() {
            throw new ApiErrors.NotFoundException("item missing");
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ApiErrors.ConflictException("already exists");
        }

        @PostMapping("/test/validate")
        void validate(@Valid @RequestBody SamplePayload payload) {
        }
    }
}
