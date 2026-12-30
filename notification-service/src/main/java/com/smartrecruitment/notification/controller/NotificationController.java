package com.smartrecruitment.notification.controller;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.notification.client.CandidateClient;
import com.smartrecruitment.notification.client.RecruiterClient;
import org.springframework.transaction.annotation.Transactional;
import com.smartrecruitment.notification.entity.Notification;
import com.smartrecruitment.notification.repository.NotificationRepository;
import feign.FeignException;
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
    private final CandidateClient candidateClient;

    private final RecruiterClient recruiterClient;

    public NotificationController(NotificationRepository repository, CandidateClient candidateClient, RecruiterClient recruiterClient) {
        this.repository = repository;
        this.candidateClient = candidateClient;
        this.recruiterClient = recruiterClient;
    }

    @GetMapping("/me")
    public List<Notification> mine(@RequestHeader("X-User-Id") Long userId,
                                   @RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRole(role, "CANDIDATE", "RECRUITER");
        try {
            if ("RECRUITER".equals(role)) {
                Long company = companyId(userId);
                return company == null ? List.of() : repository.findByCompanyIdOrderByCreatedAtDesc(company);
            }
            return repository.findByRecipientIdOrderByCreatedAtDesc(candidateClient.getMe(userId).id());
        } catch (FeignException.NotFound ex) {
            return List.of();
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    @PatchMapping("/me/read")
    @Transactional
    public void readAll(@RequestHeader("X-User-Id") Long userId,
                        @RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        mine(userId, role).forEach(item -> item.setReadFlag(true));
    }

    @GetMapping
    public List<Notification> listAll(@RequestHeader(RoleChecker.ROLE_HEADER) String role) {
        RoleChecker.requireRole(role, "ADMIN");
        return repository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @GetMapping("/recipient/{recipientId}")
    public List<Notification> byRecipient(@RequestHeader("X-User-Id") Long userId, @PathVariable Long recipientId) {
        requireMine(userId, recipientId);
        return repository.findByRecipientIdOrderByCreatedAtDesc(recipientId);
    }

    @GetMapping("/unread-count/{recipientId}")
    public Map<String, Long> unreadCount(@RequestHeader("X-User-Id") Long userId, @PathVariable Long recipientId) {
        requireMine(userId, recipientId);
        return Map.of("unreadCount", repository.countByRecipientIdAndReadFlagFalse(recipientId));
    }

    @PatchMapping("/{id}/read")
    public Notification markAsRead(@RequestHeader("X-User-Id") Long userId,
                                   @RequestHeader(value=RoleChecker.ROLE_HEADER, defaultValue="CANDIDATE") String role,
                                   @PathVariable Long id) {
        Notification notif = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found: " + id));
        if (notif.getCompanyId() != null) {
            RoleChecker.requireRole(role, "RECRUITER");
            if (!notif.getCompanyId().equals(companyId(userId))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
        } else {
            RoleChecker.requireRole(role, "CANDIDATE");
            requireMine(userId, notif.getRecipientId());
        }
        notif.setReadFlag(true);
        return repository.save(notif);
    }

    private Long companyId(Long userId) {
        try {
            var company = recruiterClient.getMe(userId).company();
            return company == null ? null : company.id();
        } catch (FeignException.NotFound ex) {
            return null;
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private void requireMine(Long userId, Long recipientId) {
        try {
            if (candidateClient.getMe(userId).id().equals(recipientId)) {
                return;
            }
        } catch (FeignException.NotFound e) {
            // pas de profil candidat : aucune notification à lire
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Vérification impossible, réessayez plus tard");
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ces notifications ne sont pas les vôtres");
    }
}
