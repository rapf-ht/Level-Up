package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuildRequestRepository extends JpaRepository<GuildRequest, Long> {

    Optional<GuildRequest> findByGuild_IdGuildAndAccount_IdAccount(Long guildId, Long accountId);

    @Query("SELECT r FROM GuildRequest r JOIN FETCH r.account WHERE r.guild.idGuild = :guildId AND r.type = :type ORDER BY r.createdAt ASC")
    List<GuildRequest> findByGuildAndType(@Param("guildId") Long guildId, @Param("type") GuildRequestType type);

    @Query("SELECT r FROM GuildRequest r JOIN FETCH r.guild g JOIN FETCH g.leader WHERE r.account.idAccount = :accountId ORDER BY r.createdAt DESC")
    List<GuildRequest> findByAccountWithGuild(@Param("accountId") Long accountId);

    @Query("SELECT r FROM GuildRequest r JOIN FETCH r.guild g JOIN FETCH g.leader JOIN FETCH r.account WHERE r.idGuildRequest = :id")
    Optional<GuildRequest> findWithGuild(@Param("id") Long id);

    @Modifying
    @Query("DELETE FROM GuildRequest r WHERE r.guild.idGuild = :guildId")
    void deleteAllByGuildId(@Param("guildId") Long guildId);

    @Modifying
    @Query("DELETE FROM GuildRequest r WHERE r.account.idAccount = :accountId")
    void deleteAllByAccountId(@Param("accountId") Long accountId);
}
