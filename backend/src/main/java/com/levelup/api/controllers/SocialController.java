package com.levelup.api.controllers;

import com.levelup.api.dtos.*;
import com.levelup.api.security.AccountUserDetails;
import com.levelup.api.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Ranking, perfil público, amigos e conquistas
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SocialController {

    private final PlayerService playerService;
    private final FriendService friendService;
    private final AchievementService achievementService;

    @GetMapping("/ranking")
    public ResponseEntity<List<PlayerSummaryDTO>> ranking(@AuthenticationPrincipal AccountUserDetails principal,
                                                          @RequestParam(defaultValue = "global") String scope) {
        return ResponseEntity.ok(playerService.ranking(principal.getIdAccount(), "friends".equalsIgnoreCase(scope)));
    }

    @GetMapping("/players")
    public ResponseEntity<List<PlayerSummaryDTO>> search(@AuthenticationPrincipal AccountUserDetails principal,
                                                         @RequestParam(defaultValue = "") String search) {
        return ResponseEntity.ok(playerService.search(principal.getIdAccount(), search));
    }

    @GetMapping("/players/{username}")
    public ResponseEntity<PlayerProfileDTO> profile(@AuthenticationPrincipal AccountUserDetails principal,
                                                    @PathVariable String username) {
        return ResponseEntity.ok(playerService.profile(principal.getIdAccount(), username));
    }

    @GetMapping("/friends")
    public ResponseEntity<FriendsDTO> friends(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(friendService.list(principal.getIdAccount()));
    }

    @PostMapping("/friends/requests")
    public ResponseEntity<FriendsDTO> request(@AuthenticationPrincipal AccountUserDetails principal,
                                              @Valid @RequestBody UsernameDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(friendService.request(principal.getIdAccount(), dto.username()));
    }

    @PostMapping("/friends/requests/{id}/accept")
    public ResponseEntity<FriendsDTO> accept(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        return ResponseEntity.ok(friendService.accept(principal.getIdAccount(), id));
    }

    // Recusa, cancela ou desfaz a amizade
    @DeleteMapping("/friends/{id}")
    public ResponseEntity<FriendsDTO> remove(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        return ResponseEntity.ok(friendService.remove(principal.getIdAccount(), id));
    }

    // Confere o progresso e devolve as conquistas, com as que acabaram de ser desbloqueadas
    @PostMapping("/achievements/check")
    public ResponseEntity<AchievementsDTO> checkAchievements(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(achievementService.evaluate(principal.getIdAccount()));
    }
}
