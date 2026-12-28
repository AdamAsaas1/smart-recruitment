package com.smartrecruitment.joboffer.config;

import com.smartrecruitment.common.security.RoleChecker;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/** Rend les en-têtes X-User-Id et X-User-Role disponibles dans les méthodes GraphQL. */
@Component
public class GraphQlRoleInterceptor implements WebGraphQlInterceptor {

    public static final String ROLE = "userRole";
    public static final String USER_ID = "userId";

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        String role = request.getHeaders().getFirst(RoleChecker.ROLE_HEADER);
        String userId = request.getHeaders().getFirst("X-User-Id");
        if (role != null && userId != null) {
            request.configureExecutionInput((input, builder) ->
                    builder.graphQLContext(Map.of(ROLE, role, USER_ID, Long.valueOf(userId))).build());
        }
        return chain.next(request);
    }
}
