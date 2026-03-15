package com.kycagent.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kycagent.model.KycRequest;
import com.kycagent.model.KycResponse;
import com.kycagent.service.KycService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KycController.class)
class KycControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KycService kycService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testProcessKyc() throws Exception {
        KycRequest request = KycRequest.builder()
                .name("John Doe")
                .dob("1990-01-01")
                .address("123 Main St, New York, NY 10001")
                .documentType("Passport")
                .documentNumber("A1234567")
                .country("USA")
                .build();

        KycResponse mockResponse = KycResponse.builder()
                .documentVerified(true)
                .identityValidated(true)
                .riskScore(10)
                .amlCheckPassed(true)
                .summary("All checks passed.")
                .alerts(Collections.emptyList())
                .build();

        when(kycService.processKyc(any(KycRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/kyc/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentVerified").value(true))
                .andExpect(jsonPath("$.identityValidated").value(true))
                .andExpect(jsonPath("$.riskScore").value(10))
                .andExpect(jsonPath("$.amlCheckPassed").value(true))
                .andExpect(jsonPath("$.summary").value("All checks passed."));
    }
}
