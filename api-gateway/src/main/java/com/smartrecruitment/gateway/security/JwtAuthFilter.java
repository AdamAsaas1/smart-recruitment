package com.smartrecruitment.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PATHS = List.of("/api/auth/register", "/api/auth/login");

    // consultation libre (GET seulement) : la liste et le détail des offres et des entreprises
    private static final Pattern PUBLIC_GET = Pattern.compile("/api/((jobs|companies)(/\\d+)?|companies/\\d+/(logo|brochure))");

    private final SecretKey key;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 1. routes publiques : on laisse passer
        if (estPublique(exchange.getRequest().getMethod(), path)) {
            return chain.filter(exchange);
        }

        // 2. lire l'en-tête "Authorization: Bearer <token>"
        String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return refuser(exchange);
        }
        String token = header.substring(7);

        // 3. vérifier la signature et la date d'expiration
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return refuser(exchange);
        }

        // 4. écrire qui est connecté, pour les services
        ServerHttpRequest request = exchange.getRequest().mutate()
            .header("X-User-Id", claims.getSubject())
            .header("X-User-Email", claims.get("email", String.class))
            .header("X-User-Role", claims.get("role", String.class))
            .build();

        return chain.filter(exchange.mutate().request(request).build());
    }

    private boolean estPublique(HttpMethod method, String path) {
        return PUBLIC_PATHS.contains(path)
            || (HttpMethod.GET.equals(method) && PUBLIC_GET.matcher(path).matches());
    }

    private Mono<Void> refuser(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
