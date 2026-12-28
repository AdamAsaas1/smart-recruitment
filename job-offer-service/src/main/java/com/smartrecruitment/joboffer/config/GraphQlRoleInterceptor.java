package com.smartrecruitment.joboffer.config;

import com.smartrecruitment.common.security.RoleChecker;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Rend l'en-tête X-User-Role disponible dans les méthodes GraphQL. */
@Component
public class GraphQlRoleInterceptor implements WebGraphQlInterceptor {

    public static final String ROLE = "userRole";

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        String role = request.getHeaders().getFirst(RoleChecker.ROLE_HEADER);
        if (role != null) {
            request.configureExecutionInput((input, builder) ->
                    builder.graphQLContext(Map.of(ROLE, role)).build());
        }
        return chain.next(request);
    }
}
