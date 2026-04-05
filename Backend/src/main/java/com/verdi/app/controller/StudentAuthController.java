package com.verdi.app.controller;

import com.verdi.app.entity.Diplom;
import com.verdi.app.entity.Student;
import com.verdi.app.repository.DiplomRepository;
import com.verdi.app.repository.StudentRepository;
import com.verdi.app.util.HashUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:63343", allowCredentials = "true")
public class StudentAuthController {

    @Autowired
    private DiplomRepository diplomRepository;

    @Autowired
    private StudentRepository studentRepository;

    @PostMapping("/students/activate")
    public ResponseEntity<?> activateStudent(@RequestBody Map<String, String> request) {
        String fullName = request.get("fullName");
        String rawPassword = request.get("password");

        if (fullName == null || rawPassword == null || fullName.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Данные не заполнены");
        }

        // 1. Ищем диплом в реестре
        Optional<Diplom> diplomOpt = diplomRepository.findByFullName(fullName.trim());
        if (diplomOpt.isEmpty()) {
            return ResponseEntity.status(404).body("Студент с таким ФИО не найден в реестре дипломов");
        }

        Diplom diplom = diplomOpt.get();
        String diplomCodeStr = String.valueOf(diplom.getDiplomNumber());

        // 2. Ищем, есть ли уже такой студент в таблице аккаунтов
        Optional<Student> existingStudent = studentRepository.findById(diplomCodeStr);

        Student student = existingStudent.orElse(new Student()); // Если есть — берем его, если нет — создаем нового

        // 3. Разбиваем ФИО (на случай, если оно изменилось в реестре)
        String[] parts = fullName.trim().split("\\s+");
        student.setDiplomCode(diplomCodeStr);
        student.setSername(parts.length >= 1 ? parts[0] : "");
        student.setName(parts.length >= 2 ? parts[1] : "");
        student.setMiddleName(parts.length >= 3 ? parts[2] : "");

        // 4. Устанавливаем новый пароль (сброс пароля)
        student.setPassword(HashUtil.hashSHA256(rawPassword));

        // Привязка к ВУЗу
        student.setHsCode(diplom.getHsCode() != null ? String.valueOf(diplom.getHsCode()) : "1231231231");

        try {
            studentRepository.save(student);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Ошибка базы данных");
        }

        Map<String, String> response = new HashMap<>();
        response.put("name", fullName);
        response.put("diploma", diplomCodeStr);
        response.put("status", existingStudent.isPresent() ? "password_reset" : "activated");

        return ResponseEntity.ok(response);
    }
}