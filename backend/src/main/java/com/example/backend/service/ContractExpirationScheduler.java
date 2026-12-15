package com.example.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ContractExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(ContractExpirationScheduler.class);

    private final ContractService contractService;

    public ContractExpirationScheduler(ContractService contractService) {
        this.contractService = contractService;
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void runDailyExpirationCheck() {
        int updated = contractService.processDailyStatusTransitions();
        if (updated > 0) {
            log.info("Daily contract status check transitioned {} contract(s)", updated);
        }
    }
}
