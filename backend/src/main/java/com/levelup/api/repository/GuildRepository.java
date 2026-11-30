package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GuildRepository extends JpaRepository<Guild, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdGuildNot(String name, Long idGuild);

    boolean existsByLeader_IdAccount(Long idAccount);

    @Query("SELECT g FROM Guild g JOIN FETCH g.leader ORDER BY g.createdAt ASC")
    List<Guild> findAllWithLeader();

    @Query("SELECT g FROM Guild g JOIN FETCH g.leader WHERE g.idGuild = :id")
    Optional<Guild> findWithLeader(@Param("id") Long id);

    List<Guild> findAllByLeader_IdAccount(Long idAccount);
}
