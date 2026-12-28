package com.smartrecruitment.notification;

import com.smartrecruitment.notification.client.CandidateClient;
import com.smartrecruitment.notification.client.CandidateDto;
import com.smartrecruitment.notification.controller.NotificationController;
import com.smartrecruitment.notification.entity.Notification;
import com.smartrecruitment.notification.repository.NotificationRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationAccessTest {

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final CandidateClient candidateClient = mock(CandidateClient.class);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new NotificationController(repository, candidateClient)).build();

    @BeforeEach
    void setUp() {
        Notification notification = new Notification();
        notification.setRecipientId(5L);
        when(repository.findById(1L)).thenReturn(Optional.of(notification));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(candidateClient.getMe(50L)).thenReturn(new CandidateDto(5L));
        when(candidateClient.getMe(60L)).thenReturn(new CandidateDto(6L));
        when(candidateClient.getMe(70L)).thenThrow(mock(FeignException.NotFound.class));
    }

    @Test
    void onlyTheRecipientReadsNotifications() throws Exception {
        for (String url : new String[]{"/api/notifications/recipient/5", "/api/notifications/unread-count/5"}) {
            mockMvc.perform(get(url).header("X-User-Id", 50)).andExpect(status().isOk());
            mockMvc.perform(get(url).header("X-User-Id", 60)).andExpect(status().isForbidden());
            mockMvc.perform(get(url).header("X-User-Id", 70)).andExpect(status().isForbidden());
        }
        mockMvc.perform(patch("/api/notifications/1/read").header("X-User-Id", 60)).andExpect(status().isForbidden());
        verify(repository, never()).save(any());
        mockMvc.perform(patch("/api/notifications/1/read").header("X-User-Id", 50)).andExpect(status().isOk());
        mockMvc.perform(get("/api/notifications").header("X-User-Role", "RECRUITER")).andExpect(status().isForbidden());
    }
}
