package com.txmonitor.controller;

import com.txmonitor.model.TransactionRequest;
import com.txmonitor.model.TransactionResponse;
import com.txmonitor.service.TransactionMonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tx")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionMonitoringService transactionMonitoringService;

    @PostMapping("/process")
    public TransactionResponse process(@RequestBody TransactionRequest request) {
        return transactionMonitoringService.monitor(request);
    }
}

