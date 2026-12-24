package com.pklauction.service;

import com.pklauction.domain.Notification;
import com.pklauction.repository.NotificationRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository repo;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(NotificationRepository repo, SimpMessagingTemplate messagingTemplate) {
        this.repo = repo;
        this.messagingTemplate = messagingTemplate;
    }

    public Notification publish(String type, String title, String message) {
        Notification saved = repo.save(new Notification(type, title, message));
        try {
            messagingTemplate.convertAndSend("/topic/notifications", saved);
        } catch (Exception ignored) {
            // Do not fail transactions if broker has no subscribers
        }
        return saved;
    }

    public List<Notification> getRecent() {
        return repo.findTop30ByOrderByCreatedAtDesc();
    }
}

