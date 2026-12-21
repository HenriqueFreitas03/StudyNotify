package org.example.scheduler;

import org.example.service.EmailQueueService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class EmailQueueScheduler {

    private final EmailQueueService queueService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public EmailQueueScheduler(EmailQueueService queueService) {
        this.queueService = queueService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processQueue() {
        // Evita duas execucoes concorrentes na mesma instancia (envio duplicado).
        if (!running.compareAndSet(false, true)) return;
        try {
            queueService.processPending();
        } finally {
            running.set(false);
        }
    }
}