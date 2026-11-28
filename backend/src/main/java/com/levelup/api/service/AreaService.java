package com.levelup.api.service;

import com.levelup.api.dtos.AreaDTO;
import com.levelup.api.dtos.AreaSlotsDTO;
import com.levelup.api.dtos.CreateAreaDTO;
import com.levelup.api.dtos.UpdateAreaDTO;
import com.levelup.api.entities.Account;
import com.levelup.api.entities.Area;
import com.levelup.api.enums.AreaColor;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.AccountRepository;
import com.levelup.api.repository.AreaRepository;
import com.levelup.api.repository.QuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AreaService {

    public static final int FREE_CUSTOM_AREAS_LIMIT = 3;
    public static final String DEFAULT_FALLBACK_SLUG = "outros";

    private final AreaRepository areaRepository;
    private final AccountRepository accountRepository;
    private final QuestRepository questRepository;

    @Transactional(readOnly = true)
    public List<AreaDTO> listAccessible(Long accountId) {
        return areaRepository.findAccessibleAreas(accountId)
                .stream()
                .map(AreaDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public AreaSlotsDTO getSlots(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));

        long used = areaRepository.countByAccount_IdAccountAndCustomTrue(accountId);
        if (Boolean.TRUE.equals(account.getIsPremium())) {
            return new AreaSlotsDTO(used, null, null);
        }
        int remaining = (int) Math.max(FREE_CUSTOM_AREAS_LIMIT - used, 0);
        return new AreaSlotsDTO(used, FREE_CUSTOM_AREAS_LIMIT, remaining);
    }

    @Transactional
    public AreaDTO create(Long accountId, CreateAreaDTO dto) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));

        validateSelectableColor(dto.color());
        String label = normalizeAndValidateLabel(dto.label());

        if (!Boolean.TRUE.equals(account.getIsPremium())) {
            long used = areaRepository.countByAccount_IdAccountAndCustomTrue(accountId);
            if (used >= FREE_CUSTOM_AREAS_LIMIT) {
                throw new BusinessException("Limite de 3 áreas personalizadas atingido no plano básico.");
            }
        }

        String slug = generateUniqueSlug(accountId, label);

        Area area = new Area();
        area.setSlug(slug);
        area.setLabel(label);
        area.setColor(dto.color());
        area.setHint(normalizeHint(dto.hint()));
        area.setCustom(true);
        area.setAccount(account);

        return AreaDTO.fromEntity(areaRepository.save(area));
    }

    @Transactional
    public AreaDTO update(Long accountId, Long areaId, UpdateAreaDTO dto) {
        Area area = findOwnedCustomAreaOrThrow(accountId, areaId);

        if (dto.label() != null) {
            area.setLabel(normalizeAndValidateLabel(dto.label()));
        }
        if (dto.color() != null) {
            validateSelectableColor(dto.color());
            area.setColor(dto.color());
        }
        if (dto.hint() != null) {
            area.setHint(normalizeHint(dto.hint()));
        }

        return AreaDTO.fromEntity(areaRepository.save(area));
    }

    @Transactional
    public void delete(Long accountId, Long areaId) {
        accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        Area area = findOwnedCustomAreaOrThrow(accountId, areaId);
        Area outros = findDefaultOutrosOrThrow();
        questRepository.reassignArea(area.getIdArea(), outros);
        areaRepository.delete(area);
    }

    @Transactional(readOnly = true)
    public Area findAccessibleBySlugOrThrow(Long accountId, String rawSlug) {
        if (rawSlug == null || rawSlug.isBlank()) {
            throw new ResourceNotFoundException("Área não encontrada.");
        }
        String normalizedSlug = slugify(rawSlug);
        return areaRepository.findBySlugIgnoreCaseAndAccount_IdAccount(normalizedSlug, accountId)
                .or(() -> areaRepository.findBySlugIgnoreCaseAndAccountIsNull(normalizedSlug))
                .orElseThrow(() -> new ResourceNotFoundException("Área '" + rawSlug + "' não encontrada."));
    }

    @Transactional(readOnly = true)
    public Area findDefaultOutrosOrThrow() {
        return areaRepository.findBySlugIgnoreCaseAndAccountIsNull(DEFAULT_FALLBACK_SLUG)
                .orElseThrow(() -> new IllegalStateException("Área padrão 'outros' não encontrada."));
    }

    private Area findOwnedCustomAreaOrThrow(Long accountId, Long areaId) {
        Area area = areaRepository.findById(areaId)
                .orElseThrow(() -> new ResourceNotFoundException("Área não encontrada."));

        if (area.getAccount() == null) {
            throw new AccessDeniedException("Você não tem permissão para alterar áreas padrão do sistema.");
        }
        if (!area.getAccount().getIdAccount().equals(accountId)) {
            throw new ResourceNotFoundException("Área não encontrada.");
        }
        return area;
    }

    private void validateSelectableColor(AreaColor color) {
        if (color == null || !color.isSelectableByUser()) {
            throw new BusinessException("A cor 'OUTROS' é reservada para a área padrão.");
        }
    }

    private String normalizeAndValidateLabel(String label) {
        String trimmed = label == null ? "" : label.trim();
        if (trimmed.length() < 2 || trimmed.length() > 24) {
            throw new BusinessException("Nome da área deve ter entre 2 e 24 caracteres.");
        }
        return trimmed;
    }

    private String normalizeHint(String hint) {
        if (hint == null) {
            return null;
        }
        String trimmed = hint.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String generateUniqueSlug(Long accountId, String label) {
        String base = slugify(label);
        String candidate = base;
        int suffix = 2;

        while (isSlugInUse(accountId, candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private boolean isSlugInUse(Long accountId, String slug) {
        return areaRepository.existsBySlugIgnoreCaseAndAccountIsNull(slug)
                || areaRepository.existsBySlugIgnoreCaseAndAccount_IdAccount(slug, accountId);
    }

    public static String slugify(String value) {
        if (value == null || value.isBlank()) {
            return "area";
        }
        String normalized = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return normalized.isEmpty() ? "area" : normalized;
    }
}
