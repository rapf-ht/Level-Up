package com.levelup.api.service;

import com.levelup.api.dtos.*;
import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.exceptions.ConflictException;
import com.levelup.api.exceptions.ResourceNotFoundException;
import com.levelup.api.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

// Dados públicos dos jogadores: resumo, sequência, XP da semana, avatar, ranking e perfil
@Service
@RequiredArgsConstructor
public class PlayerService {

    private static final int RANKING_SIZE = 50;

    private final AccountRepository accountRepository;
    private final AccomplishRepository accomplishRepository;
    private final InventoryRepository inventoryRepository;
    private final FriendshipRepository friendshipRepository;
    private final GuildMemberRepository guildMemberRepository;
    private final AchievementService achievementService;
    private final Clock clock;

    public LocalDateTime startOfWeek() {
        LocalDate today = LocalDate.now(clock);
        int daysFromSunday = today.getDayOfWeek().getValue() % 7;
        return today.minusDays(daysFromSunday).atStartOfDay();
    }

    public Set<Long> friendIds(Long accountId) {
        Set<Long> ids = new HashSet<>();
        for (Friendship f : friendshipRepository.findAllInvolving(accountId)) {
            if (f.getStatus() != FriendshipStatus.ACCEPTED) continue;
            ids.add(f.getRequester().getIdAccount().equals(accountId)
                    ? f.getAddressee().getIdAccount() : f.getRequester().getIdAccount());
        }
        return ids;
    }

    // Monta o resumo de várias contas com poucas consultas
    @Transactional(readOnly = true)
    public List<PlayerSummaryDTO> summaries(List<Account> accounts, Long viewerId) {
        if (accounts.isEmpty()) return List.of();
        List<Long> ids = accounts.stream().map(Account::getIdAccount).toList();
        Map<Long, Integer> weekly = weeklyXpByAccount();
        Map<Long, Set<LocalDate>> days = completedDays(ids);
        Map<Long, Map<String, String>> equipped = equippedByAccount(ids);
        Set<Long> friends = viewerId != null ? friendIds(viewerId) : Set.of();
        LocalDate today = LocalDate.now(clock);
        return accounts.stream().map(a -> new PlayerSummaryDTO(
                a.getIdAccount(),
                a.getUsername(),
                a.getClassPlayer(),
                a.getLevel(),
                weekly.getOrDefault(a.getIdAccount(), 0),
                currentStreak(days.getOrDefault(a.getIdAccount(), Set.of()), today),
                equipped.getOrDefault(a.getIdAccount(), Map.of()),
                a.getIdAccount().equals(viewerId),
                friends.contains(a.getIdAccount())
        )).toList();
    }

    public PlayerSummaryDTO summary(Account account, Long viewerId) {
        return summaries(List.of(account), viewerId).get(0);
    }

    @Transactional(readOnly = true)
    public List<PlayerSummaryDTO> ranking(Long viewerId, boolean friendsOnly) {
        List<Account> accounts;
        if (friendsOnly) {
            Set<Long> ids = new HashSet<>(friendIds(viewerId));
            ids.add(viewerId);
            accounts = accountRepository.findAllById(ids);
        } else {
            accounts = accountRepository.findAll();
        }
        return summaries(accounts, viewerId).stream()
                .sorted(Comparator.comparingInt(PlayerSummaryDTO::weeklyXp).reversed()
                        .thenComparing(Comparator.comparing(PlayerSummaryDTO::level).reversed())
                        .thenComparing(PlayerSummaryDTO::username, String.CASE_INSENSITIVE_ORDER))
                .limit(RANKING_SIZE)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PlayerSummaryDTO> search(Long viewerId, String query) {
        String text = query == null ? "" : query.trim();
        if (text.length() < 2) return List.of();
        return summaries(accountRepository.findTop10ByUsernameContainingIgnoreCaseOrderByUsernameAsc(text), viewerId);
    }

    @Transactional
    public PlayerProfileDTO profile(Long viewerId, String username) {
        Account account = accountRepository.findByUsernameIgnoreCase(username == null ? "" : username.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Jogador não encontrado."));
        PlayerSummaryDTO summary = summary(account, viewerId);

        List<PlayerSummaryDTO> ranking = ranking(viewerId, false);
        int rank = 0;
        for (int i = 0; i < ranking.size(); i++) {
            if (ranking.get(i).idAccount().equals(account.getIdAccount())) {
                rank = i + 1;
                break;
            }
        }

        Set<LocalDate> days = completedDays(List.of(account.getIdAccount())).getOrDefault(account.getIdAccount(), Set.of());
        int completed = (int) accomplishRepository.findCompletedTimesByAccounts(List.of(account.getIdAccount())).size();
        List<String> guilds = guildMemberRepository.findByAccountWithGuild(account.getIdAccount()).stream()
                .map(m -> m.getGuild().getName()).toList();
        List<String> achievements = achievementService.earnedCodes(account.getIdAccount());

        String friendship = "NONE";
        Long friendshipId = null;
        if (!account.getIdAccount().equals(viewerId)) {
            Optional<Friendship> link = friendshipRepository.findBetween(viewerId, account.getIdAccount());
            if (link.isPresent()) {
                Friendship f = link.get();
                friendshipId = f.getIdFriendship();
                if (f.getStatus() == FriendshipStatus.ACCEPTED) friendship = "FRIENDS";
                else friendship = f.getRequester().getIdAccount().equals(viewerId) ? "SENT" : "RECEIVED";
            }
        } else {
            friendship = "ME";
        }
        return new PlayerProfileDTO(summary, rank, completed, recordStreak(days), guilds, achievements, friendship, friendshipId);
    }

    // --------------------------------------------------------------- auxiliares

    private Map<Long, Integer> weeklyXpByAccount() {
        Map<Long, Integer> map = new HashMap<>();
        for (Object[] row : accomplishRepository.sumXpByAccountSince(startOfWeek())) {
            map.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return map;
    }

    public Map<Long, Set<LocalDate>> completedDays(Collection<Long> ids) {
        Map<Long, Set<LocalDate>> map = new HashMap<>();
        for (Object[] row : accomplishRepository.findCompletedTimesByAccounts(ids)) {
            map.computeIfAbsent((Long) row[0], k -> new HashSet<>()).add(((LocalDateTime) row[1]).toLocalDate());
        }
        return map;
    }

    private Map<Long, Map<String, String>> equippedByAccount(Collection<Long> ids) {
        Map<Long, Map<String, String>> map = new HashMap<>();
        for (Inventory entry : inventoryRepository.findEquippedByAccountIds(ids)) {
            Item item = entry.getItem();
            if (item.getSlot() == null) continue;
            map.computeIfAbsent(entry.getAccount().getIdAccount(), k -> new HashMap<>())
                    .put(item.getSlot().name().toLowerCase(Locale.ROOT), item.getSlug());
        }
        return map;
    }

    public static int currentStreak(Set<LocalDate> days, LocalDate today) {
        LocalDate cursor = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    public static int recordStreak(Set<LocalDate> days) {
        int record = 0;
        for (LocalDate day : days) {
            if (days.contains(day.minusDays(1))) continue;
            int run = 0;
            LocalDate cursor = day;
            while (days.contains(cursor)) {
                run++;
                cursor = cursor.plusDays(1);
            }
            record = Math.max(record, run);
        }
        return record;
    }
}
