package org.example.repository;

import org.example.entity.EmailQueue;
import org.example.entity.EmailStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailQueueRepository extends JpaRepository<EmailQueue, Long> {
    List<EmailQueue> findByStatus(EmailStatus status);
}