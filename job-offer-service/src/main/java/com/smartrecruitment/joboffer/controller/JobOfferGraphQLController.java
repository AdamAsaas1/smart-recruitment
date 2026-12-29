package com.smartrecruitment.joboffer.controller;

import com.smartrecruitment.joboffer.config.GraphQlRoleInterceptor;
import com.smartrecruitment.joboffer.entity.JobOffer;
import com.smartrecruitment.joboffer.service.JobOfferService;
import com.smartrecruitment.joboffer.service.OfferAccess;
import graphql.GraphQLError;
import org.springframework.data.domain.Page;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
public class JobOfferGraphQLController {

    private final JobOfferService service;
    private final OfferAccess access;

    public JobOfferGraphQLController(JobOfferService service, OfferAccess access) {
        this.service = service;
        this.access = access;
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
        return service.publicOffer(id);
    }

    @MutationMapping
    public JobOffer createJobOffer(@ContextValue(name = GraphQlRoleInterceptor.ROLE, required = false) String role, @ContextValue(name = GraphQlRoleInterceptor.USER_ID, required = false) Long userId,
            @Argument JobOfferService.JobOfferInput input) {
        return service.create(access.withOwner(userId, role, input));
    }

    @MutationMapping
    public JobOffer publishJobOffer(@ContextValue(name = GraphQlRoleInterceptor.ROLE, required = false) String role, @ContextValue(name = GraphQlRoleInterceptor.USER_ID, required = false) Long userId,
            @Argument Long id) {
        access.requireOwner(userId, role, id);
        return service.publish(id);
    }

    @MutationMapping
    public JobOffer closeJobOffer(@ContextValue(name = GraphQlRoleInterceptor.ROLE, required = false) String role, @ContextValue(name = GraphQlRoleInterceptor.USER_ID, required = false) Long userId,
            @Argument Long id) {
        access.requireOwner(userId, role, id);
        return service.close(id);
    }

    @GraphQlExceptionHandler
    public GraphQLError handle(ResponseStatusException ex) {
        ErrorType type = switch (HttpStatus.valueOf(ex.getStatusCode().value())) {
            case FORBIDDEN -> ErrorType.FORBIDDEN;
            case NOT_FOUND -> ErrorType.NOT_FOUND;
            default -> ErrorType.BAD_REQUEST;
        };
        return GraphQLError.newError().errorType(type).message(ex.getReason()).build();
    }
}
