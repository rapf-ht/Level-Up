package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuildMemberRepository extends JpaRepository<GuildMember, Long> {

    boolean existsByGuild_IdGuildAndAccount_IdAccount(Long guildId, Long accountId);

    Optional<GuildMember> findByGuild_IdGuildAndAccount_IdAccount(Long guildId, Long accountId);

    long countByGuild_IdGuild(Long guildId);

    long countByAccount_IdAccount(Long accountId);

    @Query("SELECT m FROM GuildMember m JOIN FETCH m.account WHERE m.guild.idGuild = :guildId ORDER BY m.joinedAt ASC")
    List<GuildMember> findByGuildWithAccount(@Param("guildId") Long guildId);

    @Query("SELECT m FROM GuildMember m JOIN FETCH m.guild g JOIN FETCH g.leader WHERE m.account.idAccount = :accountId ORDER BY m.joinedAt ASC")
    List<GuildMember> findByAccountWithGuild(@Param("accountId") Long accountId);

    @Query("SELECT m.guild.idGuild, COUNT(m) FROM GuildMember m GROUP BY m.guild.idGuild")
    List<Object[]> countAllByGuild();

    @Modifying
    @Query("DELETE FROM GuildMember m WHERE m.guild.idGuild = :guildId")
    void deleteAllByGuildId(@Param("guildId") Long guildId);

    @Modifying
    @Query("DELETE FROM GuildMember m WHERE m.account.idAccount = :accountId")
    void deleteAllByAccountId(@Param("accountId") Long accountId);
}
