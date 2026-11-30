package com.levelup.api.controllers;

import com.levelup.api.config.SecurityConfig;
import com.levelup.api.dtos.AccountDTO;
import com.levelup.api.dtos.InventoryItemDTO;
import com.levelup.api.dtos.ItemDTO;
import com.levelup.api.dtos.PurchaseResultDTO;
import com.levelup.api.dtos.SaleResultDTO;
import com.levelup.api.dtos.UseItemResultDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.enums.ClassPlayer;
import com.levelup.api.enums.ConsumableEffectType;
import com.levelup.api.enums.EquipmentSlot;
import com.levelup.api.enums.ItemType;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.GlobalExceptionHandler;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.security.AccountUserDetails;
import com.levelup.api.security.CustomUserDetailsService;
import com.levelup.api.security.JwtAuthenticationFilter;
import com.levelup.api.security.JwtService;
import com.levelup.api.security.RestAccessDeniedHandler;
import com.levelup.api.security.RestAuthenticationEntryPoint;
import com.levelup.api.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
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
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private InventoryService inventoryService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    private String authenticatedToken() {
        Account account = new Account(1L, "Heroi", "heroi@levelup.com", "hash", ClassPlayer.MAGO, 1, 0, 100, 500);
        when(userDetailsService.loadUserByUsername("heroi@levelup.com"))
                .thenReturn(new AccountUserDetails(account));
        return "Bearer " + jwtService.generateToken(account);
    }

    private ItemDTO swordDto() {
        return new ItemDTO(4L, "espada_curta_1", "Espada Curta", "Lâmina", "/ui/espada.png", "espada_curta", 350, 175, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, null, null, false, false, null);
    }

    @Test
    void shouldReturn401WhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/inventory"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldListInventoryItems() throws Exception {
        String token = authenticatedToken();
        InventoryItemDTO entry = new InventoryItemDTO(10L, swordDto(), 1, true, LocalDateTime.now());
        when(inventoryService.listInventory(1L, null, null, null)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/inventory")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idInventory").value(10))
                .andExpect(jsonPath("$[0].quantity").value(1))
                .andExpect(jsonPath("$[0].equipped").value(true))
                .andExpect(jsonPath("$[0].item.name").value("Espada Curta"));
    }

    @Test
    void shouldBuyItemAndReturn201() throws Exception {
        String token = authenticatedToken();
        InventoryItemDTO invItem = new InventoryItemDTO(10L, swordDto(), 1, false, LocalDateTime.now());
        AccountDTO acc = new AccountDTO(1L, "Heroi", "heroi@levelup.com", ClassPlayer.MAGO, 1, 0, 100, 100, 150, false);
        PurchaseResultDTO purchase = new PurchaseResultDTO(invItem, 350, acc);

        when(inventoryService.buyItem(1L, 4L)).thenReturn(purchase);

        mockMvc.perform(post("/api/inventory/items/4/buy")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gcSpent").value(350))
                .andExpect(jsonPath("$.account.gcAmount").value(150))
                .andExpect(jsonPath("$.inventoryItem.quantity").value(1))
                .andExpect(jsonPath("$.inventoryItem.equipped").value(false));
    }

    @Test
    void shouldReturn409WhenBuyingAlreadyOwnedItem() throws Exception {
        String token = authenticatedToken();
        when(inventoryService.buyItem(1L, 4L)).thenThrow(new ConflictException("Você já possui este item."));

        mockMvc.perform(post("/api/inventory/items/4/buy")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Você já possui este item."));
    }

    @Test
    void shouldReturn400WhenGoldIsInsufficient() throws Exception {
        String token = authenticatedToken();
        when(inventoryService.buyItem(1L, 4L)).thenThrow(new BusinessException("Ouro insuficiente. Faltam 250 GC."));

        mockMvc.perform(post("/api/inventory/items/4/buy")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Ouro insuficiente")));
    }

    @Test
    void shouldSellItemAndReturn200() throws Exception {
        String token = authenticatedToken();
        AccountDTO acc = new AccountDTO(1L, "Heroi", "heroi@levelup.com", ClassPlayer.MAGO, 1, 0, 100, 100, 325, false);
        SaleResultDTO sale = new SaleResultDTO(10L, 4L, "Espada Curta", 175, 0, true, acc);

        when(inventoryService.sellItem(1L, 10L)).thenReturn(sale);

        mockMvc.perform(post("/api/inventory/10/sell")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idInventory").value(10))
                .andExpect(jsonPath("$.gcEarned").value(175))
                .andExpect(jsonPath("$.remainingQuantity").value(0))
                .andExpect(jsonPath("$.wasEquipped").value(true))
                .andExpect(jsonPath("$.account.gcAmount").value(325));
    }

    @Test
    void shouldUseConsumableAndReturnUpdatedStats() throws Exception {
        String token = authenticatedToken();
        AccountDTO acc = new AccountDTO(1L, "Heroi", "heroi@levelup.com", ClassPlayer.MAGO, 2, 20, 100, 100, 50, false);
        UseItemResultDTO used = new UseItemResultDTO(31L, 2L, "Pergaminho de XP", ConsumableEffectType.GRANT_XP, 0, 50, true, 1, 50, 0, acc);

        when(inventoryService.useItem(1L, 31L)).thenReturn(used);

        mockMvc.perform(post("/api/inventory/31/use")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idInventory").value(31))
                .andExpect(jsonPath("$.effectType").value("GRANT_XP"))
                .andExpect(jsonPath("$.xpGained").value(50))
                .andExpect(jsonPath("$.leveledUp").value(true))
                .andExpect(jsonPath("$.remainingQuantity").value(0))
                .andExpect(jsonPath("$.account.level").value(2));
    }

    @Test
    void shouldReturn400And404OnUseItemErrors() throws Exception {
        String token = authenticatedToken();
        when(inventoryService.useItem(1L, 12L))
                .thenThrow(new BusinessException("Apenas itens consumíveis podem ser usados."));
        when(inventoryService.useItem(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Item não encontrado no seu inventário."));

        mockMvc.perform(post("/api/inventory/12/use")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("consumíveis")));

        mockMvc.perform(post("/api/inventory/99/use")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Item não encontrado no seu inventário."));

        mockMvc.perform(post("/api/inventory/abc/use")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("inventoryId")));
    }

    @Test
    void shouldEquipAndUnequipItem() throws Exception {
        String token = authenticatedToken();
        InventoryItemDTO equippedDto = new InventoryItemDTO(10L, swordDto(), 1, true, LocalDateTime.now());
        InventoryItemDTO unequippedDto = new InventoryItemDTO(10L, swordDto(), 1, false, LocalDateTime.now());

        when(inventoryService.equip(1L, 10L)).thenReturn(equippedDto);
        when(inventoryService.unequip(1L, 10L)).thenReturn(unequippedDto);

        mockMvc.perform(patch("/api/inventory/10/equip")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipped").value(true));

        mockMvc.perform(patch("/api/inventory/10/unequip")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipped").value(false));
    }

    @Test
    void shouldReturn400WhenTypeOrSlotFilterIsInvalid() throws Exception {
        String token = authenticatedToken();

        mockMvc.perform(get("/api/inventory")
                        .param("type", "xyz")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Tipo de item inválido")));

        mockMvc.perform(get("/api/inventory")
                        .param("slot", "anel")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Slot de equipamento inválido")));
    }

    @Test
    void shouldReturn400WhenInventoryIdIsNotNumeric() throws Exception {
        String token = authenticatedToken();

        mockMvc.perform(post("/api/inventory/abc/sell")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("inventoryId")));
    }

    @Test
    void shouldListInventoryFilteredByTypeSlotAndEquipped() throws Exception {
        String token = authenticatedToken();
        InventoryItemDTO entry = new InventoryItemDTO(10L, swordDto(), 1, true, LocalDateTime.now());
        when(inventoryService.listInventory(1L, ItemType.EQUIPAMENTO, EquipmentSlot.ARMA, true))
                .thenReturn(List.of(entry));

        mockMvc.perform(get("/api/inventory")
                        .param("type", "equipamento")
                        .param("slot", "arma")
                        .param("equipped", "true")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].item.type").value("EQUIPAMENTO"))
                .andExpect(jsonPath("$[0].item.slot").value("ARMA"))
                .andExpect(jsonPath("$[0].equipped").value(true));
    }

    @Test
    void shouldReturn404WhenSellingOrEquippingMissingInventoryItem() throws Exception {
        String token = authenticatedToken();
        when(inventoryService.sellItem(1L, 99L))
                .thenThrow(new ResourceNotFoundException("Item não encontrado no seu inventário."));

        mockMvc.perform(post("/api/inventory/99/sell")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Item não encontrado no seu inventário."));
    }
}
