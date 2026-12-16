package com.balikuep.claim;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Everything here needs a signed-in user (see SecurityConfig). ClaimService checks who may do what. */
@RestController
@RequestMapping("/api")
public class ClaimController {

    private final ClaimService claims;

    public ClaimController(ClaimService claims) {
        this.claims = claims;
    }

    @GetMapping("/items/{itemId}/question")
    public Map<String, String> question(@PathVariable Long itemId, @AuthenticationPrincipal Jwt token) {
        return Map.of("question", claims.question(itemId, userId(token)));
    }

    @PostMapping("/items/{itemId}/claims")
    @ResponseStatus(HttpStatus.CREATED)
    public ClaimResponse submit(@PathVariable Long itemId, @Valid @RequestBody ClaimRequest request,
                                @AuthenticationPrincipal Jwt token) {
        return claims.submit(itemId, request, userId(token));
    }

    @GetMapping("/items/{itemId}/claims")
    public List<ClaimResponse> received(@PathVariable Long itemId, @AuthenticationPrincipal Jwt token) {
        return claims.received(itemId, userId(token), isAdmin(token));
    }

    @GetMapping("/claims/mine")
    public List<ClaimResponse> mine(@AuthenticationPrincipal Jwt token) {
        return claims.mine(userId(token));
    }

    @PatchMapping("/claims/{id}/approve")
    public ClaimResponse approve(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return claims.approve(id, userId(token), isAdmin(token));
    }

    @PatchMapping("/claims/{id}/reject")
    public ClaimResponse reject(@PathVariable Long id, @Valid @RequestBody RejectRequest request,
                                @AuthenticationPrincipal Jwt token) {
        return claims.reject(id, request, userId(token), isAdmin(token));
    }

    @PatchMapping("/claims/{id}/cancel")
    public ClaimResponse cancel(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return claims.cancel(id, userId(token), isAdmin(token));
    }

    @PatchMapping("/claims/{id}/complete")
    public ClaimResponse complete(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return claims.complete(id, userId(token), isAdmin(token));
    }

    private static Long userId(Jwt token) {
        return Long.valueOf(token.getSubject());
    }

    private static boolean isAdmin(Jwt token) {
        return "ADMIN".equals(token.getClaimAsString("role"));
    }
}
