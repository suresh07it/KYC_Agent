package com.kycagent.controller;

import com.kycagent.model.KycRequest;
import com.kycagent.model.KycResponse;
import com.kycagent.service.KycService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kyc")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
@RequiredArgsConstructor
public class KycController {

    private final KycService kycService;

    @PostMapping("/process")
    public KycResponse processKyc(@RequestBody KycRequest request) {
        return kycService.processKyc(request);
    }
}
