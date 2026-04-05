package com.verdi.app.repository;

import com.verdi.app.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, String> {

    // Проверка существования (для регистрации/активации)
    boolean existsBySernameAndNameAndMiddleNameAndDiplomCode(
            String sername, String name, String middleName, String diplomCode
    );

    // Поиск для логина
    Optional<Student> findBySernameAndNameAndMiddleNameAndDiplomCode(
            String sername, String name, String middleName, String diplomCode
    );

    // Поиск для личного кабинета и генерации ссылок
    Optional<Student> findByDiplomCode(String diplomCode);
}