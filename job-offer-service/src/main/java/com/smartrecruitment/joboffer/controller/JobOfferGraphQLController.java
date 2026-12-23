package com.smartrecruitment.joboffer.controller;

import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.service.JobOfferService;
import org.springframework.data.domain.Page;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
public class JobOfferGraphQLController {

    private final JobOfferService service;

    public JobOfferGraphQLController(JobOfferService service) {
        this.service = service;
    }

    public record JobOfferPage(List<JobOffer> content, long totalElements, int totalPages, int page, int size) {}

    @QueryMapping
    public JobOfferPage searchJobOffers(
            @Argument JobOfferService.JobOfferFilter filter,
            @Argument Integer page,
            @Argument Integer size
    ) {
        int p = page != null ? page : 0;
        int s = size != null ? size : 10;
        Page<JobOffer> result = service.search(filter, p, s);
        return new JobOfferPage(result.getContent(), result.getTotalElements(), result.getTotalPages(), p, s);
    }

    @QueryMapping
    public JobOffer jobOfferById(@Argument Long id) {
        return service.getById(id);
    }

    @MutationMapping
    public JobOffer createJobOffer(@Argument JobOfferService.JobOfferInput input) {
        return service.create(input);
    }

    @MutationMapping
    public JobOffer publishJobOffer(@Argument Long id) {
        return service.publish(id);
    }

    @MutationMapping
    public JobOffer closeJobOffer(@Argument Long id) {
        return service.close(id);
    }
}
