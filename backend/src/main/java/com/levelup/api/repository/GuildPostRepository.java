package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuildPostRepository extends JpaRepository<GuildPost, Long> {

    @Query("SELECT p FROM GuildPost p JOIN FETCH p.author JOIN FETCH p.guild g JOIN FETCH g.leader WHERE g.idGuild IN :guildIds ORDER BY p.createdAt DESC")
    List<GuildPost> findByGuilds(@Param("guildIds") List<Long> guildIds);

    @Query("SELECT p FROM GuildPost p JOIN FETCH p.author JOIN FETCH p.guild g JOIN FETCH g.leader WHERE p.idGuildPost = :id")
    Optional<GuildPost> findWithGuild(@Param("id") Long id);

    List<GuildPost> findAllByGuild_IdGuild(Long guildId);

    List<GuildPost> findAllByAuthor_IdAccount(Long accountId);
}
