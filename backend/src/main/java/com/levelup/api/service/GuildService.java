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

// Guildas, convites, pedidos e mural de missões
@Service
@RequiredArgsConstructor
public class GuildService {

    public static final int CAPACITY_BASIC = 30;
    public static final int CAPACITY_PATRON = 100;
    public static final int MEMBERSHIP_BASIC = 4;
    public static final int MEMBERSHIP_PATRON = 10;
    public static final Set<String> TONES = Set.of("purple", "green", "gold", "blue", "red", "orange");

    private final AccountRepository accountRepository;
    private final GuildRepository guildRepository;
    private final GuildMemberRepository memberRepository;
    private final GuildRequestRepository requestRepository;
    private final GuildPostRepository postRepository;
    private final GuildPostParticipantRepository participantRepository;
    private final QuestRepository questRepository;
    private final AccomplishRepository accomplishRepository;
    private final AreaService areaService;
    private final AccomplishService accomplishService;
    private final PlayerService playerService;
    private final Clock clock;

    // ------------------------------------------------------------ guildas

    @Transactional(readOnly = true)
    public List<GuildDTO> list(Long viewerId, String search) {
        String text = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        Map<Long, Long> counts = memberCounts();
        Map<Long, String> statuses = myStatuses(viewerId);
        return guildRepository.findAllWithLeader().stream()
                .filter(g -> text.isEmpty() || g.getName().toLowerCase(Locale.ROOT).contains(text))
                .map(g -> toDto(g, counts.getOrDefault(g.getIdGuild(), 0L), statuses.getOrDefault(g.getIdGuild(), "NONE")))
                .toList();
    }

    @Transactional
    public GuildDetailDTO create(Long viewerId, CreateGuildDTO dto) {
        Account me = findAccount(viewerId);
        String name = dto.name().trim();
        if (guildRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Já existe uma guilda com esse nome. Escolha outro.");
        }
        ensureMembershipRoom(me);
        Guild guild = new Guild();
        guild.setName(name);
        guild.setDescription(blankToNull(dto.description()));
        guild.setTone(validTone(dto.tone()));
        guild.setOpen(dto.open() == null || dto.open());
        guild.setLeader(me);
        guild.setCreatedAt(LocalDateTime.now(clock));
        guild = guildRepository.save(guild);
        memberRepository.save(new GuildMember(guild, me, LocalDateTime.now(clock)));
        return detail(viewerId, guild.getIdGuild());
    }

    @Transactional
    public GuildDetailDTO detail(Long viewerId, Long guildId) {
        Guild guild = findGuild(guildId);
        boolean leader = guild.getLeader().getIdAccount().equals(viewerId);
        boolean member = leader || memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(guildId, viewerId);

        List<GuildMember> members = memberRepository.findByGuildWithAccount(guildId);
        List<PlayerSummaryDTO> players = playerService.summaries(members.stream().map(GuildMember::getAccount).toList(), viewerId);
        List<GuildMemberDTO> memberDtos = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            memberDtos.add(new GuildMemberDTO(players.get(i),
                    members.get(i).getAccount().getIdAccount().equals(guild.getLeader().getIdAccount()),
                    members.get(i).getJoinedAt()));
        }

        List<GuildRequestDTO> requests = leader ? toRequestDtos(requestRepository.findByGuildAndType(guildId, GuildRequestType.REQUEST), guild, viewerId) : List.of();
        List<GuildRequestDTO> invites = leader ? toRequestDtos(requestRepository.findByGuildAndType(guildId, GuildRequestType.INVITE), guild, viewerId) : List.of();
        List<GuildPostDTO> posts = member ? postDtos(postRepository.findByGuilds(List.of(guildId)), viewerId) : List.of();

        String status = myStatuses(viewerId).getOrDefault(guildId, "NONE");
        return new GuildDetailDTO(toDto(guild, members.size(), status), memberDtos, requests, invites, posts);
    }

    @Transactional
    public GuildDetailDTO update(Long viewerId, Long guildId, UpdateGuildDTO dto) {
        Guild guild = findLedGuild(viewerId, guildId);
        if (dto.name() != null && !dto.name().isBlank()) {
            String name = dto.name().trim();
            if (guildRepository.existsByNameIgnoreCaseAndIdGuildNot(name, guildId)) {
                throw new ConflictException("Já existe uma guilda com esse nome. Escolha outro.");
            }
            guild.setName(name);
        }
        if (dto.description() != null) guild.setDescription(blankToNull(dto.description()));
        if (dto.tone() != null) guild.setTone(validTone(dto.tone()));
        if (dto.open() != null) guild.setOpen(dto.open());
        return detail(viewerId, guildId);
    }

    @Transactional
    public void delete(Long viewerId, Long guildId) {
        Guild guild = findLedGuild(viewerId, guildId);
        List<GuildPost> posts = postRepository.findAllByGuild_IdGuild(guildId);
        posts.forEach(this::closeGroupQuests);
        if (!posts.isEmpty()) {
            participantRepository.deleteAllByPostIds(posts.stream().map(GuildPost::getIdGuildPost).toList());
            postRepository.deleteAll(posts);
        }
        requestRepository.deleteAllByGuildId(guildId);
        memberRepository.deleteAllByGuildId(guildId);
        guildRepository.delete(guild);
    }

    // Guilda aberta: entra direto. Fechada: vira pedido para o líder aprovar.
    @Transactional
    public GuildDetailDTO join(Long viewerId, Long guildId) {
        Guild guild = findGuild(guildId);
        Account me = findAccount(viewerId);
        if (memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(guildId, viewerId)) {
            throw new ConflictException("Você já faz parte desta guilda.");
        }
        Optional<GuildRequest> pending = requestRepository.findByGuild_IdGuildAndAccount_IdAccount(guildId, viewerId);
        if (pending.isPresent() && pending.get().getType() == GuildRequestType.INVITE) {
            return acceptInvite(viewerId, pending.get().getIdGuildRequest());
        }
        ensureMembershipRoom(me);
        ensureCapacity(guild);
        if (Boolean.TRUE.equals(guild.getOpen())) {
            memberRepository.save(new GuildMember(guild, me, LocalDateTime.now(clock)));
        } else {
            if (pending.isPresent()) throw new ConflictException("Seu pedido já foi enviado. Agora é só esperar a resposta do líder.");
            requestRepository.save(new GuildRequest(guild, me, GuildRequestType.REQUEST, LocalDateTime.now(clock)));
        }
        return detail(viewerId, guildId);
    }

    @Transactional
    public void leave(Long viewerId, Long guildId) {
        Guild guild = findGuild(guildId);
        if (guild.getLeader().getIdAccount().equals(viewerId)) {
            throw new BusinessException("Quem lidera não pode sair da guilda. Se quiser encerrar, desfaça a guilda.");
        }
        GuildMember member = memberRepository.findByGuild_IdGuildAndAccount_IdAccount(guildId, viewerId)
                .orElseThrow(() -> new BusinessException("Você não faz parte desta guilda."));
        memberRepository.delete(member);
    }

    // Cancela o próprio pedido de entrada
    @Transactional
    public void cancelRequest(Long viewerId, Long guildId) {
        requestRepository.findByGuild_IdGuildAndAccount_IdAccount(guildId, viewerId)
                .filter(r -> r.getType() == GuildRequestType.REQUEST)
                .ifPresent(requestRepository::delete);
    }

    @Transactional
    public GuildDetailDTO removeMember(Long viewerId, Long guildId, Long accountId) {
        Guild guild = findLedGuild(viewerId, guildId);
        if (guild.getLeader().getIdAccount().equals(accountId)) {
            throw new BusinessException("O líder não pode ser removido da própria guilda.");
        }
        memberRepository.findByGuild_IdGuildAndAccount_IdAccount(guildId, accountId).ifPresent(memberRepository::delete);
        return detail(viewerId, guildId);
    }

    @Transactional
    public GuildDetailDTO invite(Long viewerId, Long guildId, String username) {
        Guild guild = findLedGuild(viewerId, guildId);
        Account target = accountRepository.findByUsernameIgnoreCase(username == null ? "" : username.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Não encontramos um jogador com esse nome."));
        if (memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(guildId, target.getIdAccount())) {
            throw new ConflictException(target.getUsername() + " já faz parte da guilda.");
        }
        ensureCapacity(guild);
        Optional<GuildRequest> pending = requestRepository.findByGuild_IdGuildAndAccount_IdAccount(guildId, target.getIdAccount());
        if (pending.isPresent()) {
            GuildRequest request = pending.get();
            if (request.getType() == GuildRequestType.INVITE) throw new ConflictException("O convite já foi enviado.");
            // A pessoa já tinha pedido para entrar: o convite equivale a aprovar
            return acceptRequest(viewerId, guildId, request.getIdGuildRequest());
        }
        requestRepository.save(new GuildRequest(guild, target, GuildRequestType.INVITE, LocalDateTime.now(clock)));
        return detail(viewerId, guildId);
    }

    @Transactional
    public GuildDetailDTO acceptRequest(Long viewerId, Long guildId, Long requestId) {
        Guild guild = findLedGuild(viewerId, guildId);
        GuildRequest request = findRequest(requestId, guildId);
        ensureMembershipRoom(request.getAccount());
        ensureCapacity(guild);
        memberRepository.save(new GuildMember(guild, request.getAccount(), LocalDateTime.now(clock)));
        requestRepository.delete(request);
        return detail(viewerId, guildId);
    }

    // Recusar um pedido ou cancelar um convite enviado
    @Transactional
    public GuildDetailDTO declineRequest(Long viewerId, Long guildId, Long requestId) {
        findLedGuild(viewerId, guildId);
        requestRepository.delete(findRequest(requestId, guildId));
        return detail(viewerId, guildId);
    }

    @Transactional(readOnly = true)
    public List<GuildRequestDTO> myInvites(Long viewerId) {
        List<GuildRequest> invites = requestRepository.findByAccountWithGuild(viewerId).stream()
                .filter(r -> r.getType() == GuildRequestType.INVITE).toList();
        PlayerSummaryDTO me = playerService.summary(findAccount(viewerId), viewerId);
        return invites.stream().map(r -> new GuildRequestDTO(r.getIdGuildRequest(), r.getGuild().getIdGuild(),
                r.getGuild().getName(), r.getGuild().getLeader().getUsername(), r.getType().name(), me, r.getCreatedAt())).toList();
    }

    @Transactional
    public GuildDetailDTO acceptInvite(Long viewerId, Long requestId) {
        GuildRequest invite = findOwnInvite(viewerId, requestId);
        Guild guild = invite.getGuild();
        ensureMembershipRoom(invite.getAccount());
        ensureCapacity(guild);
        memberRepository.save(new GuildMember(guild, invite.getAccount(), LocalDateTime.now(clock)));
        requestRepository.delete(invite);
        return detail(viewerId, guild.getIdGuild());
    }

    @Transactional
    public void declineInvite(Long viewerId, Long requestId) {
        requestRepository.delete(findOwnInvite(viewerId, requestId));
    }

    // ------------------------------------------------------------ mural

    // Publicações de todas as guildas do jogador
    @Transactional
    public List<GuildPostDTO> mural(Long viewerId) {
        List<Long> guildIds = memberRepository.findByAccountWithGuild(viewerId).stream()
                .map(m -> m.getGuild().getIdGuild()).toList();
        if (guildIds.isEmpty()) return List.of();
        return postDtos(postRepository.findByGuilds(guildIds), viewerId);
    }

    @Transactional
    public GuildPostDTO createPost(Long viewerId, Long guildId, CreateGuildPostDTO dto) {
        Guild guild = findGuild(guildId);
        ensureMember(guild, viewerId);
        LocalDate today = LocalDate.now(clock);
        GuildPost post = new GuildPost();
        post.setGuild(guild);
        post.setAuthor(findAccount(viewerId));
        post.setKind(dto.kind());
        post.setTitle(dto.title().trim());
        post.setDifficulty(dto.difficulty());
        post.setAreaSlug(blankToNull(dto.areaSlug()));
        post.setCreatedAt(LocalDateTime.now(clock));
        if (dto.kind() == GuildPostKind.GROUP) {
            if (!guild.getLeader().getIdAccount().equals(viewerId)) {
                throw new AccessDeniedException("Só quem lidera a guilda pode criar missões em grupo.");
            }
            if (dto.goal() == null || dto.goal() < 2 || dto.goal() > 1000) {
                throw new BusinessException("A meta precisa ser de 2 a 1.000 registros.");
            }
            if (dto.deadline() == null || dto.deadline().isBefore(today)) {
                throw new BusinessException("Escolha um prazo a partir de hoje.");
            }
            if (dto.deadline().isAfter(today.plusDays(90))) {
                throw new BusinessException("O prazo pode ser de até 90 dias.");
            }
            post.setMissionType(MissionType.HABITO);
            post.setGoal(dto.goal());
            post.setDeadline(dto.deadline());
        } else {
            post.setMissionType(dto.missionType() != null ? dto.missionType() : MissionType.AFAZER);
        }
        post = postRepository.save(post);
        return postDtos(List.of(post), viewerId).get(0);
    }

    @Transactional
    public void deletePost(Long viewerId, Long postId) {
        GuildPost post = findPost(postId);
        boolean leader = post.getGuild().getLeader().getIdAccount().equals(viewerId);
        if (!leader && !post.getAuthor().getIdAccount().equals(viewerId)) {
            throw new AccessDeniedException("Só quem publicou ou quem lidera a guilda pode apagar esta publicação.");
        }
        closeGroupQuests(post);
        participantRepository.deleteAllByPostIds(List.of(postId));
        postRepository.delete(post);
    }

    // Adotar a missão do mural ou entrar na missão em grupo: cria a missão na conta do jogador
    @Transactional
    public GuildPostDTO joinPost(Long viewerId, Long postId) {
        GuildPost post = findPost(postId);
        ensureMember(post.getGuild(), viewerId);
        ensureParticipantQuest(post, viewerId);
        return postDtos(List.of(post), viewerId).get(0);
    }

    @Transactional
    public GroupRegistrationDTO register(Long viewerId, Long postId) {
        GuildPost post = findPost(postId);
        ensureMember(post.getGuild(), viewerId);
        if (post.getKind() != GuildPostKind.GROUP) {
            throw new BusinessException("Só missões em grupo recebem registros no mural.");
        }
        if (LocalDate.now(clock).isAfter(post.getDeadline())) {
            throw new BusinessException("O prazo desta missão em grupo já acabou.");
        }
        Long questId = ensureParticipantQuest(post, viewerId);
        QuestCompletionDTO completion = accomplishService.completeQuest(viewerId, questId);
        boolean wasPaid = Boolean.TRUE.equals(post.getBonusPaid());
        settle(post);
        boolean goalReached = !wasPaid && Boolean.TRUE.equals(post.getBonusPaid());
        int bonusXp = goalReached ? post.getDifficulty().getXpReward() : 0;
        int bonusGold = goalReached ? post.getDifficulty().getGcReward() : 0;
        Account account = findAccount(viewerId);
        return new GroupRegistrationDTO(completion, postDtos(List.of(post), viewerId).get(0), goalReached,
                bonusXp, bonusGold, AccountDTO.fromEntity(account));
    }

    // ------------------------------------------------------------ auxiliares do mural

    private Long ensureParticipantQuest(GuildPost post, Long viewerId) {
        Optional<GuildPostParticipant> existing = participantRepository
                .findByPost_IdGuildPostAndAccount_IdAccount(post.getIdGuildPost(), viewerId);
        if (existing.isPresent() && existing.get().getQuestId() != null
                && questRepository.existsById(existing.get().getQuestId())) {
            if (post.getKind() == GuildPostKind.SHARED) {
                throw new ConflictException("Esta missão já está na sua lista.");
            }
            return existing.get().getQuestId();
        }
        if (post.getKind() == GuildPostKind.GROUP && LocalDate.now(clock).isAfter(post.getDeadline())) {
            throw new BusinessException("O prazo desta missão em grupo já acabou.");
        }
        Account me = findAccount(viewerId);
        Area area;
        try {
            area = post.getAreaSlug() != null ? areaService.findAccessibleBySlugOrThrow(viewerId, post.getAreaSlug())
                    : areaService.findDefaultOutrosOrThrow();
        } catch (ResourceNotFoundException ex) {
            area = areaService.findDefaultOutrosOrThrow();
        }
        Quest quest = new Quest();
        quest.setTitle(post.getTitle());
        quest.setDifficulty(post.getDifficulty());
        quest.setXpReward(post.getDifficulty().getXpReward());
        quest.setGcAmount(post.getDifficulty().getGcReward());
        quest.setMissionType(post.getMissionType());
        quest.setArea(area);
        quest.setAccount(me);
        quest.setCreatedAt(LocalDateTime.now(clock));
        if (post.getKind() == GuildPostKind.GROUP) {
            quest.setGroupPostId(post.getIdGuildPost());
            quest.setGroupDeadline(post.getDeadline());
            quest.setDescription("Missão em grupo da guilda " + post.getGuild().getName() + ".");
        } else {
            quest.setDescription("Adotada do mural da guilda " + post.getGuild().getName() + ".");
        }
        quest = questRepository.save(quest);
        if (existing.isPresent()) {
            existing.get().setQuestId(quest.getIdQuest());
        } else {
            participantRepository.save(new GuildPostParticipant(post, me, quest.getIdQuest(), LocalDateTime.now(clock)));
        }
        return quest.getIdQuest();
    }

    private Map<Long, Long> registrations(GuildPost post) {
        Map<Long, Long> map = new HashMap<>();
        if (post.getKind() != GuildPostKind.GROUP) return map;
        LocalDateTime start = post.getCreatedAt().toLocalDate().atStartOfDay();
        LocalDateTime end = post.getDeadline().plusDays(1).atStartOfDay();
        for (Object[] row : accomplishRepository.countGroupRegistrations(post.getIdGuildPost(), start, end)) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    // Paga o bônus uma única vez quando a meta é batida dentro do prazo
    private void settle(GuildPost post) {
        if (post.getKind() != GuildPostKind.GROUP || Boolean.TRUE.equals(post.getBonusPaid())) return;
        Map<Long, Long> regs = registrations(post);
        long total = regs.values().stream().mapToLong(Long::longValue).sum();
        if (total < post.getGoal()) return;
        int xp = post.getDifficulty().getXpReward();
        int gold = post.getDifficulty().getGcReward();
        regs.keySet().forEach(accountId -> accomplishService.grantBonus(accountId, xp, gold));
        post.setBonusPaid(true);
        postRepository.save(post);
    }

    private List<GuildPostDTO> postDtos(List<GuildPost> posts, Long viewerId) {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime startToday = today.atStartOfDay();
        List<GuildPostDTO> result = new ArrayList<>();
        for (GuildPost post : posts) {
            settle(post);
            Map<Long, Long> regs = registrations(post);
            int progress = (int) regs.values().stream().mapToLong(Long::longValue).sum();
            Optional<GuildPostParticipant> mine = participantRepository
                    .findByPost_IdGuildPostAndAccount_IdAccount(post.getIdGuildPost(), viewerId);
            boolean joined = mine.isPresent() && mine.get().getQuestId() != null && questRepository.existsById(mine.get().getQuestId());
            boolean registeredToday = joined && post.getKind() == GuildPostKind.GROUP && accomplishRepository
                    .existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
                            viewerId, mine.get().getQuestId(), AccomplishStatus.COMPLETED, startToday, startToday.plusDays(1));
            String status = "OPEN";
            if (post.getKind() == GuildPostKind.GROUP) {
                if (Boolean.TRUE.equals(post.getBonusPaid())) status = "DONE";
                else if (today.isAfter(post.getDeadline())) status = "EXPIRED";
            }
            boolean canDelete = post.getAuthor().getIdAccount().equals(viewerId)
                    || post.getGuild().getLeader().getIdAccount().equals(viewerId);
            result.add(new GuildPostDTO(post.getIdGuildPost(), post.getGuild().getIdGuild(), post.getGuild().getName(),
                    post.getKind().name(), post.getTitle(), post.getMissionType(), post.getDifficulty(), post.getAreaSlug(),
                    post.getAuthor().getUsername(), post.getGoal(), post.getDeadline(), progress,
                    participantRepository.countByPost_IdGuildPost(post.getIdGuildPost()), joined, registeredToday,
                    Boolean.TRUE.equals(post.getBonusPaid()), status, canDelete, post.getCreatedAt()));
        }
        return result;
    }

    // Ao apagar uma missão em grupo, encerra as cópias nas contas (o histórico fica)
    private void closeGroupQuests(GuildPost post) {
        if (post.getKind() != GuildPostKind.GROUP) return;
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        participantRepository.findByPostWithAccount(post.getIdGuildPost()).forEach(p -> {
            if (p.getQuestId() == null) return;
            questRepository.findById(p.getQuestId()).ifPresent(q -> q.setGroupDeadline(yesterday));
        });
        if (post.getDeadline() != null && post.getDeadline().isAfter(yesterday)) {
            post.setDeadline(yesterday);
        }
    }

    // ------------------------------------------------------------ auxiliares gerais

    private GuildDTO toDto(Guild guild, long members, String status) {
        return new GuildDTO(guild.getIdGuild(), guild.getName(), guild.getDescription(), guild.getTone(),
                Boolean.TRUE.equals(guild.getOpen()), guild.getLeader().getIdAccount(), guild.getLeader().getUsername(),
                members, capacityOf(guild), status);
    }

    private List<GuildRequestDTO> toRequestDtos(List<GuildRequest> list, Guild guild, Long viewerId) {
        List<PlayerSummaryDTO> players = playerService.summaries(list.stream().map(GuildRequest::getAccount).toList(), viewerId);
        List<GuildRequestDTO> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            GuildRequest r = list.get(i);
            result.add(new GuildRequestDTO(r.getIdGuildRequest(), guild.getIdGuild(), guild.getName(),
                    guild.getLeader().getUsername(), r.getType().name(), players.get(i), r.getCreatedAt()));
        }
        return result;
    }

    public static int capacityOf(Guild guild) {
        return Boolean.TRUE.equals(guild.getLeader().getIsPremium()) ? CAPACITY_PATRON : CAPACITY_BASIC;
    }

    private Map<Long, Long> memberCounts() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : memberRepository.countAllByGuild()) map.put((Long) row[0], ((Number) row[1]).longValue());
        return map;
    }

    private Map<Long, String> myStatuses(Long viewerId) {
        Map<Long, String> map = new HashMap<>();
        requestRepository.findByAccountWithGuild(viewerId).forEach(r ->
                map.put(r.getGuild().getIdGuild(), r.getType() == GuildRequestType.INVITE ? "INVITED" : "REQUESTED"));
        memberRepository.findByAccountWithGuild(viewerId).forEach(m ->
                map.put(m.getGuild().getIdGuild(),
                        m.getGuild().getLeader().getIdAccount().equals(viewerId) ? "LEADER" : "MEMBER"));
        return map;
    }

    private void ensureMembershipRoom(Account account) {
        int limit = Boolean.TRUE.equals(account.getIsPremium()) ? MEMBERSHIP_PATRON : MEMBERSHIP_BASIC;
        if (memberRepository.countByAccount_IdAccount(account.getIdAccount()) >= limit) {
            throw new BusinessException(Boolean.TRUE.equals(account.getIsPremium())
                    ? "Você já participa de " + limit + " guildas, o limite do Patrono. Saia de uma para entrar em outra."
                    : "No plano básico, dá para participar de até " + limit + " guildas. Saia de uma ou torne-se Patrono para participar de até " + MEMBERSHIP_PATRON + ".");
        }
    }

    private void ensureCapacity(Guild guild) {
        if (memberRepository.countByGuild_IdGuild(guild.getIdGuild()) >= capacityOf(guild)) {
            throw new BusinessException("A guilda está cheia.");
        }
    }

    private void ensureMember(Guild guild, Long viewerId) {
        if (!memberRepository.existsByGuild_IdGuildAndAccount_IdAccount(guild.getIdGuild(), viewerId)) {
            throw new AccessDeniedException("Só quem faz parte da guilda pode usar o mural dela.");
        }
    }

    private Guild findGuild(Long guildId) {
        return guildRepository.findWithLeader(guildId)
                .orElseThrow(() -> new ResourceNotFoundException("Guilda não encontrada."));
    }

    private Guild findLedGuild(Long viewerId, Long guildId) {
        Guild guild = findGuild(guildId);
        if (!guild.getLeader().getIdAccount().equals(viewerId)) {
            throw new AccessDeniedException("Só quem lidera a guilda pode fazer isso.");
        }
        return guild;
    }

    private GuildRequest findRequest(Long requestId, Long guildId) {
        GuildRequest request = requestRepository.findWithGuild(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));
        if (!request.getGuild().getIdGuild().equals(guildId)) throw new ResourceNotFoundException("Pedido não encontrado.");
        return request;
    }

    private GuildRequest findOwnInvite(Long viewerId, Long requestId) {
        GuildRequest invite = requestRepository.findWithGuild(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Convite não encontrado."));
        if (!invite.getAccount().getIdAccount().equals(viewerId) || invite.getType() != GuildRequestType.INVITE) {
            throw new ResourceNotFoundException("Convite não encontrado.");
        }
        return invite;
    }

    private GuildPost findPost(Long postId) {
        return postRepository.findWithGuild(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Publicação não encontrada."));
    }

    private Account findAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
    }

    private static String validTone(String tone) {
        if (tone == null || tone.isBlank()) return "purple";
        String value = tone.trim().toLowerCase(Locale.ROOT);
        if (!TONES.contains(value)) throw new BusinessException("Cor de estandarte inválida.");
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
