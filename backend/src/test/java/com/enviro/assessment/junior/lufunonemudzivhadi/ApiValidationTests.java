package com.enviro.assessment.junior.lufunonemudzivhadi;

import com.enviro.assessment.junior.lufunonemudzivhadi.controller.WithdrawalController;
import com.enviro.assessment.junior.lufunonemudzivhadi.exception.GlobalExceptionHandler;
import com.enviro.assessment.junior.lufunonemudzivhadi.service.WithdrawalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiValidationTests {
    private WithdrawalService service;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        service = mock(WithdrawalService.class);
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new WithdrawalController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator).build();
    }

    @Test
    void returns400ForMissingProductAndNegativeAmount() throws Exception {
        mvc.perform(post("/api/v1/portfolio/withdrawals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.productId").exists())
                .andExpect(jsonPath("$.errors.amount").exists());
        verifyNoInteractions(service);
    }

    @Test
    void returns400ForMalformedJson() throws Exception {
        mvc.perform(post("/api/v1/portfolio/withdrawals").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        verifyNoInteractions(service);
    }

    @Test
    void returns400ForMoreThanTwoDecimalPlaces() throws Exception {
        mvc.perform(post("/api/v1/portfolio/withdrawals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":2,\"amount\":1.001}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.amount").exists());
        verifyNoInteractions(service);
    }
}
