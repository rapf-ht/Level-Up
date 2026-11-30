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

@RestController
@RequestMapping("/api/guilds")
@RequiredArgsConstructor
public class GuildController {

    private final GuildService guildService;

    @GetMapping
    public ResponseEntity<List<GuildDTO>> list(@AuthenticationPrincipal AccountUserDetails principal,
                                               @RequestParam(defaultValue = "") String search) {
        return ResponseEntity.ok(guildService.list(principal.getIdAccount(), search));
    }

    @PostMapping
    public ResponseEntity<GuildDetailDTO> create(@AuthenticationPrincipal AccountUserDetails principal,
                                                 @Valid @RequestBody CreateGuildDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guildService.create(principal.getIdAccount(), dto));
    }

    @GetMapping("/invites")
    public ResponseEntity<List<GuildRequestDTO>> invites(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(guildService.myInvites(principal.getIdAccount()));
    }

    @PostMapping("/invites/{id}/accept")
    public ResponseEntity<GuildDetailDTO> acceptInvite(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        return ResponseEntity.ok(guildService.acceptInvite(principal.getIdAccount(), id));
    }

    @DeleteMapping("/invites/{id}")
    public ResponseEntity<Void> declineInvite(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        guildService.declineInvite(principal.getIdAccount(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/mural")
    public ResponseEntity<List<GuildPostDTO>> mural(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(guildService.mural(principal.getIdAccount()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GuildDetailDTO> detail(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        return ResponseEntity.ok(guildService.detail(principal.getIdAccount(), id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<GuildDetailDTO> update(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id,
                                                 @Valid @RequestBody UpdateGuildDTO dto) {
        return ResponseEntity.ok(guildService.update(principal.getIdAccount(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        guildService.delete(principal.getIdAccount(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<GuildDetailDTO> join(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        return ResponseEntity.ok(guildService.join(principal.getIdAccount(), id));
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Void> leave(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        guildService.leave(principal.getIdAccount(), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/request")
    public ResponseEntity<Void> cancelRequest(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id) {
        guildService.cancelRequest(principal.getIdAccount(), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/members/{accountId}")
    public ResponseEntity<GuildDetailDTO> removeMember(@AuthenticationPrincipal AccountUserDetails principal,
                                                       @PathVariable Long id, @PathVariable Long accountId) {
        return ResponseEntity.ok(guildService.removeMember(principal.getIdAccount(), id, accountId));
    }

    @PostMapping("/{id}/invites")
    public ResponseEntity<GuildDetailDTO> invite(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id,
                                                 @Valid @RequestBody UsernameDTO dto) {
        return ResponseEntity.ok(guildService.invite(principal.getIdAccount(), id, dto.username()));
    }

    @PostMapping("/{id}/requests/{requestId}/accept")
    public ResponseEntity<GuildDetailDTO> acceptRequest(@AuthenticationPrincipal AccountUserDetails principal,
                                                        @PathVariable Long id, @PathVariable Long requestId) {
        return ResponseEntity.ok(guildService.acceptRequest(principal.getIdAccount(), id, requestId));
    }

    @DeleteMapping("/{id}/requests/{requestId}")
    public ResponseEntity<GuildDetailDTO> declineRequest(@AuthenticationPrincipal AccountUserDetails principal,
                                                         @PathVariable Long id, @PathVariable Long requestId) {
        return ResponseEntity.ok(guildService.declineRequest(principal.getIdAccount(), id, requestId));
    }

    @PostMapping("/{id}/posts")
    public ResponseEntity<GuildPostDTO> createPost(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long id,
                                                   @Valid @RequestBody CreateGuildPostDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guildService.createPost(principal.getIdAccount(), id, dto));
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<Void> deletePost(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long postId) {
        guildService.deletePost(principal.getIdAccount(), postId);
        return ResponseEntity.noContent().build();
    }

    // Adotar a missão do mural ou entrar na missão em grupo
    @PostMapping("/posts/{postId}/join")
    public ResponseEntity<GuildPostDTO> joinPost(@AuthenticationPrincipal AccountUserDetails principal, @PathVariable Long postId) {
        return ResponseEntity.ok(guildService.joinPost(principal.getIdAccount(), postId));
    }

    @PostMapping("/posts/{postId}/register")
    public ResponseEntity<GroupRegistrationDTO> register(@AuthenticationPrincipal AccountUserDetails principal,
                                                         @PathVariable Long postId) {
        return ResponseEntity.ok(guildService.register(principal.getIdAccount(), postId));
    }
}
