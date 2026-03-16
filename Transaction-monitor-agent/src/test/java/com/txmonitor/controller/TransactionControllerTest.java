package com.txmonitor.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.txmonitor.model.TransactionRequest;
import com.txmonitor.model.TransactionResponse;
import com.txmonitor.service.TransactionMonitoringService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TransactionMonitoringService transactionMonitoringService;

    @Test
    void processTransaction() throws Exception {
        TransactionRequest request = TransactionRequest.builder()
                .transactionId("tx-1")
                .customerId("A1234567")
                .amount(new BigDecimal("120.00"))
                .currency("USD")
                .merchant("Test Merchant")
                .channel("CARD")
                .build();

        TransactionResponse response = TransactionResponse.builder()
                .transactionId("tx-1")
                .customerId("A1234567")
                .decision("APPROVE")
                .customerRiskScore(10)
                .transactionRiskScore(10)
                .finalRiskScore(10)
                .summary("Decision=APPROVE, finalRiskScore=10")
                .alerts(List.of())
                .build();

        when(transactionMonitoringService.monitor(any(TransactionRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/tx/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("APPROVE"))
                .andExpect(jsonPath("$.transactionId").value("tx-1"));
    }
}

