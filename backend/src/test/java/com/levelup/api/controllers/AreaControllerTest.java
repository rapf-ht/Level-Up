package com.levelup.api.controllers;

import com.levelup.api.config.SecurityConfig;
import com.levelup.api.dtos.AreaDTO;
import com.levelup.api.dtos.AreaSlotsDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.exceptions.GlobalExceptionHandler;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.security.AccountUserDetails;
import com.levelup.api.security.CustomUserDetailsService;
import com.levelup.api.security.JwtAuthenticationFilter;
import com.levelup.api.security.JwtService;
import com.levelup.api.security.RestAccessDeniedHandler;
import com.levelup.api.security.RestAuthenticationEntryPoint;
import com.levelup.api.service.AreaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AreaController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-with-at-least-32-characters-for-hs256",
        "app.jwt.expiration-ms=3600000",
        "app.cors.allowed-origins=http://localhost:5173"
})
class AreaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AreaService areaService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    private String authenticatedToken() {
        Account account = new Account(1L, "Heroi", "heroi@levelup.com", "hash", ClassPlayer.MAGO, 1, 0, 100, 0);
        when(userDetailsService.loadUserByUsername("heroi@levelup.com"))
                .thenReturn(new AccountUserDetails(account));
        return "Bearer " + jwtService.generateToken(account);
    }

    @Test
    void shouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/areas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldListAreasAndSlots() throws Exception {
        String token = authenticatedToken();
        AreaDTO saude = new AreaDTO(1L, "saude", "Saúde", AreaColor.ROSA, "Corpo e mente", false, null);
        when(areaService.listAccessible(1L)).thenReturn(List.of(saude));
        when(areaService.getSlots(1L)).thenReturn(new AreaSlotsDTO(1, 3, 2));

        mockMvc.perform(get("/api/areas")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("saude"))
                .andExpect(jsonPath("$[0].color").value("ROSA"));

        mockMvc.perform(get("/api/areas/slots")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.used").value(1))
                .andExpect(jsonPath("$.limit").value(3))
                .andExpect(jsonPath("$.remaining").value(2));
    }

    @Test
    void shouldCreateCustomAreaAndReturn201() throws Exception {
        String token = authenticatedToken();
        AreaDTO created = new AreaDTO(8L, "academia", "Academia", AreaColor.LARANJA, "Treinos", true, 1L);
        when(areaService.create(eq(1L), any())).thenReturn(created);

        String body = """
                {
                  "label": "Academia",
                  "color": "laranja",
                  "hint": "Treinos"
                }
                """;

        mockMvc.perform(post("/api/areas")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("academia"))
                .andExpect(jsonPath("$.color").value("LARANJA"))
                .andExpect(jsonPath("$.custom").value(true));
    }

    @Test
    void shouldReturn400WhenCreateAreaPayloadIsInvalid() throws Exception {
        String token = authenticatedToken();
        String body = """
                {
                  "label": "A",
                  "color": null
                }
                """;

        mockMvc.perform(post("/api/areas")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.label").exists())
                .andExpect(jsonPath("$.fieldErrors.color").exists());
    }

    @Test
    void shouldReturn403WhenUpdatingSystemArea() throws Exception {
        String token = authenticatedToken();
        when(areaService.update(eq(1L), eq(1L), any()))
                .thenThrow(new AccessDeniedException("Você não tem permissão para alterar áreas padrão do sistema."));

        mockMvc.perform(patch("/api/areas/1")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"Novo nome\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldDeleteAreaAndReturn204() throws Exception {
        String token = authenticatedToken();
        doNothing().when(areaService).delete(1L, 8L);

        mockMvc.perform(delete("/api/areas/8")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldUpdateCustomAreaAndReturn200() throws Exception {
        String token = authenticatedToken();
        AreaDTO updated = new AreaDTO(8L, "academia", "Treino", AreaColor.VERDE, "Diário", true, 1L);
        when(areaService.update(eq(1L), eq(8L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/areas/8")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"Treino\", \"color\": \"verde\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("Treino"))
                .andExpect(jsonPath("$.color").value("VERDE"));
    }

    @Test
    void shouldReturn403WhenDeletingSystemAreaAnd404ForForeignArea() throws Exception {
        String token = authenticatedToken();
        doThrow(new AccessDeniedException("Você não tem permissão para alterar áreas padrão do sistema."))
                .when(areaService).delete(1L, 1L);
        doThrow(new ResourceNotFoundException("Área não encontrada."))
                .when(areaService).delete(1L, 99L);

        mockMvc.perform(delete("/api/areas/1")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/areas/99")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn400WhenPathIdIsNotNumeric() throws Exception {
        String token = authenticatedToken();

        mockMvc.perform(delete("/api/areas/abc")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("id")));
    }
}
