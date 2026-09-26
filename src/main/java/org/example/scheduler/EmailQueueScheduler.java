package org.example.scheduler;

import org.example.service.EmailQueueService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class EmailQueueScheduler {

    private final EmailQueueService queueService;

    public EmailQueueScheduler(EmailQueueService queueService) {
        this.queueService = queueService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processQueue() {
        queueService.processPending();
    }
}