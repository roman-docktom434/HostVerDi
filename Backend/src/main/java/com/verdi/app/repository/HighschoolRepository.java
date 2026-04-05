package com.verdi.app.repository;

import com.verdi.app.entity.Highschool;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface HighschoolRepository extends JpaRepository<Highschool, String> {

    // Используем Optional для безопасного поиска по имени
    Optional<Highschool> findByName(String name);

    boolean existsByName(String name);
}