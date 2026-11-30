package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuildPostParticipantRepository extends JpaRepository<GuildPostParticipant, Long> {

    Optional<GuildPostParticipant> findByPost_IdGuildPostAndAccount_IdAccount(Long postId, Long accountId);

    @Query("SELECT p FROM GuildPostParticipant p JOIN FETCH p.account WHERE p.post.idGuildPost = :postId")
    List<GuildPostParticipant> findByPostWithAccount(@Param("postId") Long postId);

    long countByPost_IdGuildPost(Long postId);

    @Modifying
    @Query("DELETE FROM GuildPostParticipant p WHERE p.post.idGuildPost IN :postIds")
    void deleteAllByPostIds(@Param("postIds") List<Long> postIds);

    @Modifying
    @Query("DELETE FROM GuildPostParticipant p WHERE p.account.idAccount = :accountId")
    void deleteAllByAccountId(@Param("accountId") Long accountId);
}
