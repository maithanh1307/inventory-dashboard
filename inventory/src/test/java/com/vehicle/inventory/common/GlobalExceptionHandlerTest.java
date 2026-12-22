package com.vehicle.inventory.common;

import com.vehicle.inventory.common.exception.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void notFoundMapsTo404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("Vehicle 42 not found"));
    }

    @Test
    void businessRuleViolationMapsTo422() throws Exception {
        mockMvc.perform(get("/test/rule"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    void invalidFilterMapsTo400() throws Exception {
        mockMvc.perform(get("/test/filter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILTER"));
    }

    @Test
    void conflictMapsTo409() throws Exception {
        mockMvc.perform(get("/test/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
    }

    @Test
    void databaseOutageMapsTo503WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/db-down"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.detail").value("The service is temporarily unavailable. Please try again later."));
    }

    @Test
    void unexpectedErrorMapsTo500WithoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }

    @Test
    void wrongParameterTypeMapsTo400() throws Exception {
        mockMvc.perform(get("/test/number").param("n", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidBodyMapsTo400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/test/body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Vehicle 42 not found");
        }

        @GetMapping("/test/rule")
        void rule() {
            throw new BusinessRuleViolationException("Vehicle is not aging");
        }

        @GetMapping("/test/filter")
        void filter() {
            throw new InvalidFilterException("minAgeDays must not exceed maxAgeDays");
        }

        @GetMapping("/test/conflict")
        void conflict() {
            throw new ConflictException("Vehicle was modified");
        }

        @GetMapping("/test/db-down")
        void dbDown() {
            throw new CannotCreateTransactionException("connection refused: secret-host:3306");
        }

        @GetMapping("/test/boom")
        void boom() {
            throw new IllegalStateException("secret internal detail");
        }

        @GetMapping("/test/number")
        void number(@RequestParam("n") int n) {
        }

        @PostMapping("/test/body")
        void body(@Valid @RequestBody Body body) {
        }

        record Body(@NotBlank String name) {
        }
    }
}

