package com.smartrecruitment.joboffer.service;

import com.smartrecruitment.common.security.RoleChecker;
import com.smartrecruitment.joboffer.client.RecruiterClient;
import com.smartrecruitment.joboffer.client.RecruiterDto;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Un recruteur gère seulement les offres de son entreprise. */
@Component
public class OfferAccess {

    private final RecruiterClient recruiterClient;
    private final JobOfferService service;

    public OfferAccess(RecruiterClient recruiterClient, JobOfferService service) {
        this.recruiterClient = recruiterClient;
        this.service = service;
    }

    /** L'entreprise et le recruteur viennent du compte connecté, pas de la requête. */
    public JobOfferService.JobOfferInput withOwner(Long userId, String role, JobOfferService.JobOfferInput in) {
        RoleChecker.requireRecruiter(role);
        if ("ADMIN".equals(role)) {
            return in;
        }
        RecruiterDto me = recruiter(userId);
        return new JobOfferService.JobOfferInput(in.title(), in.description(), me.company().id(), me.company().name(), me.id(),
                in.location(), in.contractType(), in.remoteMode(), in.salaryMin(), in.salaryMax(), in.requiredSkills(),
                in.expiresAt(), in.publishImmediately());
    }

    public void requireOwner(Long userId, String role, Long offerId) {
        RoleChecker.requireRecruiter(role);
        if (!"ADMIN".equals(role) && !recruiter(userId).company().id().equals(service.getById(offerId).getCompanyId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette offre appartient à une autre entreprise");
        }
    }

    private RecruiterDto recruiter(Long userId) {
        try {
            RecruiterDto me = recruiterClient.getMe(userId);
            if (me.company() != null) {
                return me;
            }
        } catch (FeignException.NotFound e) {
            // pas encore de profil : même réponse que sans entreprise
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service des recruteurs indisponible");
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Complétez d'abord votre profil recruteur");
    }
}
