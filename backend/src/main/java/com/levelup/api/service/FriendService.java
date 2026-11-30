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

// Amizades: pedido e aceite
@Service
@RequiredArgsConstructor
public class FriendService {

    private final AccountRepository accountRepository;
    private final FriendshipRepository friendshipRepository;
    private final PlayerService playerService;

    @Transactional(readOnly = true)
    public FriendsDTO list(Long accountId) {
        List<Friendship> all = friendshipRepository.findAllInvolving(accountId);
        List<Account> friends = new ArrayList<>();
        List<Friendship> received = new ArrayList<>();
        List<Friendship> sent = new ArrayList<>();
        for (Friendship f : all) {
            boolean mine = f.getRequester().getIdAccount().equals(accountId);
            if (f.getStatus() == FriendshipStatus.ACCEPTED) friends.add(mine ? f.getAddressee() : f.getRequester());
            else if (mine) sent.add(f);
            else received.add(f);
        }
        List<PlayerSummaryDTO> friendDtos = playerService.summaries(friends, accountId).stream()
                .sorted(Comparator.comparing(PlayerSummaryDTO::username, String.CASE_INSENSITIVE_ORDER)).toList();
        return new FriendsDTO(friendDtos, toRequests(received, accountId, false), toRequests(sent, accountId, true));
    }

    private List<FriendRequestDTO> toRequests(List<Friendship> list, Long viewerId, boolean sent) {
        List<Account> others = list.stream().map(f -> sent ? f.getAddressee() : f.getRequester()).toList();
        List<PlayerSummaryDTO> players = playerService.summaries(others, viewerId);
        List<FriendRequestDTO> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            result.add(new FriendRequestDTO(list.get(i).getIdFriendship(), players.get(i), list.get(i).getCreatedAt()));
        }
        return result;
    }

    @Transactional
    public FriendsDTO request(Long accountId, String username) {
        Account target = accountRepository.findByUsernameIgnoreCase(username == null ? "" : username.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Não encontramos um jogador com esse nome."));
        if (target.getIdAccount().equals(accountId)) {
            throw new BusinessException("Você não pode enviar um pedido de amizade para si.");
        }
        Optional<Friendship> existing = friendshipRepository.findBetween(accountId, target.getIdAccount());
        if (existing.isPresent()) {
            Friendship f = existing.get();
            if (f.getStatus() == FriendshipStatus.ACCEPTED) throw new ConflictException("Vocês já são amigos.");
            if (f.getRequester().getIdAccount().equals(accountId)) throw new ConflictException("O pedido já foi enviado. Agora é só esperar a resposta.");
            // A outra pessoa já tinha pedido: aceitar direto
            f.setStatus(FriendshipStatus.ACCEPTED);
            return list(accountId);
        }
        Account me = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Conta não encontrada."));
        Friendship friendship = new Friendship();
        friendship.setRequester(me);
        friendship.setAddressee(target);
        friendship.setStatus(FriendshipStatus.PENDING);
        friendshipRepository.save(friendship);
        return list(accountId);
    }

    @Transactional
    public FriendsDTO accept(Long accountId, Long friendshipId) {
        Friendship f = findInvolvingOrThrow(accountId, friendshipId);
        if (!f.getAddressee().getIdAccount().equals(accountId)) {
            throw new AccessDeniedException("Só quem recebeu o pedido pode aceitar.");
        }
        f.setStatus(FriendshipStatus.ACCEPTED);
        return list(accountId);
    }

    // Recusar um pedido recebido, cancelar um enviado ou desfazer a amizade
    @Transactional
    public FriendsDTO remove(Long accountId, Long friendshipId) {
        friendshipRepository.delete(findInvolvingOrThrow(accountId, friendshipId));
        return list(accountId);
    }

    private Friendship findInvolvingOrThrow(Long accountId, Long friendshipId) {
        Friendship f = friendshipRepository.findById(friendshipId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido de amizade não encontrado."));
        if (!f.getRequester().getIdAccount().equals(accountId) && !f.getAddressee().getIdAccount().equals(accountId)) {
            throw new ResourceNotFoundException("Pedido de amizade não encontrado.");
        }
        return f;
    }
}
