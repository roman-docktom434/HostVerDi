package com.verdi.app.repository;

import com.verdi.app.entity.TempLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Repository
// Переименуем в TempLinkRepository для соответствия сущности TempLink
public interface TempRepository extends JpaRepository<TempLink, String> {

    @Modifying
    @Transactional
        // Метод для автоматической очистки просроченных ссылок
    void deleteByExpiryDateBefore(LocalDateTime now);
}