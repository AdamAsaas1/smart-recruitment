package com.smartrecruitment.interview.service;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.interview.client.ApplicationClient;
import com.smartrecruitment.interview.client.ApplicationDto;
import com.smartrecruitment.interview.client.CandidateClient;
import com.smartrecruitment.interview.client.RecruiterClient;
import com.smartrecruitment.interview.entity.Interview;
import com.smartrecruitment.interview.service.InterviewService.ScheduleInterviewRequest;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Supplier;

/** Un candidat voit ses entretiens, un recruteur gère les siens. */
@Component
public class InterviewAccess {

    private final CandidateClient candidateClient;
    private final RecruiterClient recruiterClient;
    private final ApplicationClient applicationClient;

    public InterviewAccess(CandidateClient candidateClient, RecruiterClient recruiterClient, ApplicationClient applicationClient) {
        this.candidateClient = candidateClient;
        this.recruiterClient = recruiterClient;
        this.applicationClient = applicationClient;
    }

    /** Le recruteur, le candidat et l'offre viennent des autres services, pas de la requête. */
    public ScheduleInterviewRequest verified(Long userId, String role, ScheduleInterviewRequest req) {
        RoleChecker.requireRecruiter(role);
        if ("ADMIN".equals(role)) {
            return req;
        }
        var recruiter = ask(() -> recruiterClient.getMe(userId));
        ApplicationDto application = ask(() -> applicationClient.getById(req.applicationId(), userId, role));
        if ("ACCEPTED".equals(application.status()) || "REJECTED".equals(application.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Candidature déjà traitée");
        }
        return new ScheduleInterviewRequest(application.id(), application.offerId(), application.candidateId(), application.candidateEmail(),
                recruiter.id(), req.scheduledAt(), req.durationMinutes(), req.mode(), req.meetingLinkOrLocation(),
                application.jobTitle(), recruiter.company() == null ? null : recruiter.company().name());
    }

    public void requireCandidate(Long userId, String role, Long candidateId) {
        if (!"ADMIN".equals(role)) {
            RoleChecker.requireRole(role, "CANDIDATE");
            requireSame(ask(() -> candidateClient.getMe(userId).id()), candidateId);
        }
    }

    public void requireRecruiter(Long userId, String role, Long recruiterId) {
        RoleChecker.requireRecruiter(role);
        if (!"ADMIN".equals(role)) {
            requireSame(ask(() -> recruiterClient.getMe(userId).id()), recruiterId);
        }
    }

    public void requireParticipant(Long userId, String role, Interview interview) {
        if ("CANDIDATE".equals(role)) {
            requireCandidate(userId, role, interview.getCandidateId());
        } else {
            requireRecruiter(userId, role, interview.getRecruiterId());
        }
    }

    private static void requireSame(Long mine, Long asked) {
        if (!mine.equals(asked)) {
            throw forbidden();
        }
    }

    private static <T> T ask(Supplier<T> call) {
        try {
            return call.get();
        } catch (FeignException.NotFound | FeignException.Forbidden e) {
            throw forbidden();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Vérification impossible, réessayez plus tard");
        }
    }

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous n'avez pas accès à cet entretien");
    }
}
