package com.smartrecruitment.notification.controller;

import com.smartrecruitment.notification.entity.Notification;
import com.smartrecruitment.notification.repository.NotificationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Notification> listAll() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @GetMapping("/recipient/{recipientId}")
    public List<Notification> byRecipient(@PathVariable Long recipientId) {
        return repository.findByRecipientIdOrderByCreatedAtDesc(recipientId);
    }

    @GetMapping("/unread-count/{recipientId}")
    public Map<String, Long> unreadCount(@PathVariable Long recipientId) {
        return Map.of("unreadCount", repository.countByRecipientIdAndReadFlagFalse(recipientId));
    }

    @PatchMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id) {
        Notification notif = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found: " + id));
        notif.setReadFlag(true);
        return repository.save(notif);
    }
}
