package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AccountAchievementRepository extends JpaRepository<AccountAchievement, Long> {

    List<AccountAchievement> findAllByAccount_IdAccount(Long accountId);

    @Modifying
    @Query("DELETE FROM AccountAchievement a WHERE a.account.idAccount = :accountId")
    void deleteAllByAccountId(@Param("accountId") Long accountId);
}
