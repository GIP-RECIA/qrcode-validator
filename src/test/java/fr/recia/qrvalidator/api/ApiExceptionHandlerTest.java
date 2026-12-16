package fr.recia.qrvalidator.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTest {

    @RestController
    static class BoomController {
        @PostMapping("/api/generate")
        String generate() { throw new RuntimeException("boom"); }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new BoomController())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @org.junit.jupiter.api.Test
    void apiErreurInterneRenvoieJsonControle() throws Exception {
        mvc.perform(post("/api/generate"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("internal_error"));
    }
}
