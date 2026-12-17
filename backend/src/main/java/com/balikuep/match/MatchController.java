package com.balikuep.match;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MatchController {

    private final MatchService matches;

    public MatchController(MatchService matches) {
        this.matches = matches;
    }

    @GetMapping("/api/items/{id}/matches")
    public MatchList view(@PathVariable Long id, @AuthenticationPrincipal Jwt token) {
        return matches.forOwner(id, Long.valueOf(token.getSubject()));
    }
}
