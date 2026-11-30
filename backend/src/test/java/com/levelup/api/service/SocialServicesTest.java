package com.levelup.api.service;

import com.levelup.api.dtos.AchievementDTO;
import com.levelup.api.dtos.AchievementsDTO;
import com.levelup.api.dtos.CreateGuildDTO;
import com.levelup.api.dtos.CreateGuildPostDTO;
import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import com.levelup.api.exceptions.BusinessException;
import com.levelup.api.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Regras da Taverna: guildas, mural, amizades e conquistas
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SocialServicesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock private AccountRepository accountRepository;
    @Mock private GuildRepository guildRepository;
    @Mock private GuildMemberRepository memberRepository;
    @Mock private GuildRequestRepository requestRepository;
    @Mock private GuildPostRepository postRepository;
    @Mock private GuildPostParticipantRepository participantRepository;
    @Mock private QuestRepository questRepository;
    @Mock private AccomplishRepository accomplishRepository;
    @Mock private AreaService areaService;
    @Mock private AccomplishService accomplishService;
    @Mock private PlayerService playerService;
    @Mock private FriendshipRepository friendshipRepository;
    @Mock private AccountAchievementRepository achievementRepository;

    private GuildService guildService;
    private FriendService friendService;
    private AchievementService achievementService;

    @BeforeEach
    void setUp() {
        guildService = new GuildService(accountRepository, guildRepository, memberRepository, requestRepository, postRepository,
                participantRepository, questRepository, accomplishRepository, areaService, accomplishService, playerService, CLOCK);
        friendService = new FriendService(accountRepository, friendshipRepository, playerService);
        achievementService = new AchievementService(accountRepository, accomplishRepository, achievementRepository, guildRepository, CLOCK);
    }

    private Account account(long id, boolean premium) {
        Account account = new Account(id, "Heroi" + id, "h" + id + "@levelup.com", "hash", ClassPlayer.GUERREIRO, 1, 0, 100, 0);
        account.setIsPremium(premium);
        when(accountRepository.findById(id)).thenReturn(Optional.of(account));
        return account;
    }

    private Guild guild(long id, Account leader, boolean open) {
        Guild guild = new Guild();
        guild.setIdGuild(id);
        guild.setName("Guilda " + id);
        guild.setLeader(leader);
        guild.setOpen(open);
        guild.setTone("green");
        when(guildRepository.findWithLeader(id)).thenReturn(Optional.of(guild));
        return guild;
    }

    // ------------------------------------------------------------ guildas

    @Test
    void basicPlayerCannotJoinMoreThanFourGuilds() {
        account(1L, false);
        when(memberRepository.countByAccount_IdAccount(1L)).thenReturn(4L);

        assertThatThrownBy(() -> guildService.create(1L, new CreateGuildDTO("Nova", null, "red", true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("até 4 guildas");
        verify(guildRepository, never()).save(any());
    }

    @Test
    void patronCanJoinUpToTenGuilds() {
        Account patron = account(1L, true);
        when(memberRepository.countByAccount_IdAccount(1L)).thenReturn(4L);
        when(guildRepository.save(any(Guild.class))).thenAnswer(inv -> {
            Guild saved = inv.getArgument(0);
            saved.setIdGuild(7L);
            when(guildRepository.findWithLeader(7L)).thenReturn(Optional.of(saved));
            return saved;
        });

        var detail = guildService.create(1L, new CreateGuildDTO("Nova", null, "red", false));

        assertThat(detail.guild().capacity()).isEqualTo(GuildService.CAPACITY_PATRON);
        assertThat(detail.guild().open()).isFalse();
        verify(memberRepository).save(argThat(m -> m.getAccount() == patron));
    }

    @Test
    void fullGuildRefusesNewMembers() {
        Account leader = account(1L, false);
        account(2L, false);
        guild(5L, leader, true);
        when(memberRepository.countByGuild_IdGuild(5L)).thenReturn((long) GuildService.CAPACITY_BASIC);

        assertThatThrownBy(() -> guildService.join(2L, 5L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("A guilda está cheia.");
    }

    @Test
    void closedGuildTurnsJoinIntoRequest() {
        Account leader = account(1L, false);
        account(2L, false);
        guild(5L, leader, false);

        guildService.join(2L, 5L);

        ArgumentCaptor<GuildRequest> captor = ArgumentCaptor.forClass(GuildRequest.class);
        verify(requestRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(GuildRequestType.REQUEST);
        verify(memberRepository, never()).save(any());
    }

    @Test
    void leaderCannotLeaveOwnGuild() {
        Account leader = account(1L, false);
        guild(5L, leader, true);

        assertThatThrownBy(() -> guildService.leave(1L, 5L)).isInstanceOf(BusinessException.class);
    }

    // ------------------------------------------------------------ mural

    @Test
    void onlyLeaderCreatesGroupMissions() {
        Account leader = account(1L, false);
        account(2L, false);
        guild(5L, leader, true);
        when(memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(5L, 2L)).thenReturn(true);

        CreateGuildPostDTO dto = new CreateGuildPostDTO(GuildPostKind.GROUP, "Treinar", null, QuestDifficulty.NOVATO,
                "saude", 5, LocalDate.of(2026, 12, 5));

        assertThatThrownBy(() -> guildService.createPost(2L, 5L, dto)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void groupBonusIsPaidOnceWhenGoalIsReached() {
        Account leader = account(1L, false);
        account(2L, false);
        Guild guild = guild(5L, leader, true);
        GuildPost post = new GuildPost();
        post.setIdGuildPost(9L);
        post.setGuild(guild);
        post.setAuthor(leader);
        post.setKind(GuildPostKind.GROUP);
        post.setTitle("Treinar");
        post.setMissionType(MissionType.HABITO);
        post.setDifficulty(QuestDifficulty.VETERANO);
        post.setGoal(2);
        post.setDeadline(LocalDate.of(2026, 12, 5));
        post.setCreatedAt(LocalDateTime.of(2026, 11, 28, 10, 0));
        when(postRepository.findWithGuild(9L)).thenReturn(Optional.of(post));
        when(memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(5L, 2L)).thenReturn(true);
        when(participantRepository.findByPost_IdGuildPostAndAccount_IdAccount(9L, 2L))
                .thenReturn(Optional.of(new GuildPostParticipant(post, null, 33L, LocalDateTime.now(CLOCK))));
        when(questRepository.existsById(33L)).thenReturn(true);
        when(accomplishRepository.countGroupRegistrations(eq(9L), any(), any()))
                .thenReturn(List.of(new Object[]{1L, 1L}, new Object[]{2L, 1L}));

        var first = guildService.register(2L, 9L);
        var second = guildService.register(2L, 9L);

        assertThat(first.goalReached()).isTrue();
        assertThat(first.bonusXp()).isEqualTo(30);
        assertThat(first.post().status()).isEqualTo("DONE");
        assertThat(second.goalReached()).isFalse();
        verify(accomplishService).grantBonus(1L, 30, 15);
        verify(accomplishService).grantBonus(2L, 30, 15);
        verify(accomplishService, times(2)).grantBonus(anyLong(), anyInt(), anyInt());
    }

    @Test
    void registrationAfterDeadlineIsRefused() {
        Account leader = account(1L, false);
        Guild guild = guild(5L, leader, true);
        GuildPost post = new GuildPost();
        post.setIdGuildPost(9L);
        post.setGuild(guild);
        post.setAuthor(leader);
        post.setKind(GuildPostKind.GROUP);
        post.setDeadline(LocalDate.of(2026, 11, 28));
        when(postRepository.findWithGuild(9L)).thenReturn(Optional.of(post));
        when(memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(5L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> guildService.register(1L, 9L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("prazo");
        verify(accomplishService, never()).completeQuest(anyLong(), anyLong());
    }

    // ------------------------------------------------------------ amizades

    @Test
    void cannotSendFriendRequestToOwnAccount() {
        Account me = account(1L, false);
        when(accountRepository.findByUsernameIgnoreCase("Heroi1")).thenReturn(Optional.of(me));

        assertThatThrownBy(() -> friendService.request(1L, "Heroi1")).isInstanceOf(BusinessException.class);
    }

    @Test
    void requestingSomeoneWhoAlreadyAskedAcceptsTheFriendship() {
        account(1L, false);
        Account other = account(2L, false);
        when(accountRepository.findByUsernameIgnoreCase("Heroi2")).thenReturn(Optional.of(other));
        Friendship pending = new Friendship();
        pending.setRequester(other);
        pending.setAddressee(accountRepository.findById(1L).orElseThrow());
        pending.setStatus(FriendshipStatus.PENDING);
        when(friendshipRepository.findBetween(1L, 2L)).thenReturn(Optional.of(pending));

        friendService.request(1L, "Heroi2");

        assertThat(pending.getStatus()).isEqualTo(FriendshipStatus.ACCEPTED);
        verify(friendshipRepository, never()).save(any());
    }

    @Test
    void onlyTheAddresseeAcceptsAFriendRequest() {
        Account me = account(1L, false);
        Account other = account(2L, false);
        Friendship pending = new Friendship();
        pending.setIdFriendship(3L);
        pending.setRequester(me);
        pending.setAddressee(other);
        when(friendshipRepository.findById(3L)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> friendService.accept(1L, 3L)).isInstanceOf(AccessDeniedException.class);
    }

    // ------------------------------------------------------------ conquistas

    @Test
    void achievementsUnlockOnceFromRealProgress() {
        account(1L, false);
        when(accomplishRepository.findCompletedTimesByAccounts(List.of(1L)))
                .thenReturn(List.<Object[]>of(new Object[]{1L, LocalDateTime.of(2026, 11, 29, 9, 0)}));
        when(accomplishRepository.countCompletedByArea(1L)).thenReturn(List.<Object[]>of(new Object[]{"estudos", 1L}));
        when(accomplishRepository.sumGoldEarned(1L)).thenReturn(5L);
        when(guildRepository.existsByLeader_IdAccount(1L)).thenReturn(true);
        when(achievementRepository.save(any(AccountAchievement.class))).thenAnswer(inv -> inv.getArgument(0));

        AchievementsDTO first = achievementService.evaluate(1L);

        assertThat(first.newlyUnlocked()).extracting(AchievementDTO::code).containsExactly("primeira", "guilda");
        assertThat(first.achievements()).hasSize(Achievement.values().length);

        AccountAchievement primeira = new AccountAchievement(null, Achievement.PRIMEIRA, LocalDateTime.now(CLOCK));
        AccountAchievement guilda = new AccountAchievement(null, Achievement.GUILDA, LocalDateTime.now(CLOCK));
        when(achievementRepository.findAllByAccount_IdAccount(1L)).thenReturn(List.of(primeira, guilda));

        assertThat(achievementService.evaluate(1L).newlyUnlocked()).isEmpty();
        assertThat(achievementService.earnedCodes(1L)).containsExactly("primeira", "guilda");
    }
}
