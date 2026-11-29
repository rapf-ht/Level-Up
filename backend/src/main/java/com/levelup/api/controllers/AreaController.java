package com.levelup.api.controllers;

import com.levelup.api.dtos.AreaDTO;
import com.levelup.api.dtos.AreaSlotsDTO;
import com.levelup.api.dtos.CreateAreaDTO;
import com.levelup.api.dtos.UpdateAreaDTO;
import com.levelup.api.security.AccountUserDetails;
import com.levelup.api.service.AreaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/areas")
@RequiredArgsConstructor
public class AreaController {

    private final AreaService areaService;

    @GetMapping
    public ResponseEntity<List<AreaDTO>> list(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(areaService.listAccessible(principal.getIdAccount()));
    }

    @GetMapping("/slots")
    public ResponseEntity<AreaSlotsDTO> slots(@AuthenticationPrincipal AccountUserDetails principal) {
        return ResponseEntity.ok(areaService.getSlots(principal.getIdAccount()));
    }

    @PostMapping
    public ResponseEntity<AreaDTO> create(
            @AuthenticationPrincipal AccountUserDetails principal,
            @Valid @RequestBody CreateAreaDTO dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(areaService.create(principal.getIdAccount(), dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AreaDTO> update(
            @AuthenticationPrincipal AccountUserDetails principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAreaDTO dto
    ) {
        return ResponseEntity.ok(areaService.update(principal.getIdAccount(), id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AccountUserDetails principal,
            @PathVariable Long id
    ) {
        areaService.delete(principal.getIdAccount(), id);
        return ResponseEntity.noContent().build();
    }
}
