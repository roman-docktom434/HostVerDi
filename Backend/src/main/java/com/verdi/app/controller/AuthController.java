package com.verdi.app.controller;

import com.verdi.app.entity.HR;
import com.verdi.app.entity.Highschool;
import com.verdi.app.entity.Student;
import com.verdi.app.repository.HRRepository;
import com.verdi.app.repository.HighschoolRepository;
import com.verdi.app.repository.StudentRepository;
import com.verdi.app.util.HashUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:63343", allowCredentials = "true")
public class AuthController {

    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private HighschoolRepository highschoolRepository;
    @Autowired
    private HRRepository hrRepository;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> data) {
        String type = data.get("type");
        if (type == null) return ResponseEntity.badRequest().body("Тип аккаунта не указан");

        try {
            switch (type) {
                case "student": return saveStudent(data);
                case "university": return saveUniversity(data);
                case "employer": return saveEmployer(data);
                default: return ResponseEntity.badRequest().body("Неизвестный тип аккаунта");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Системная ошибка: " + e.getMessage());
        }
    }

    private ResponseEntity<?> saveStudent(Map<String, String> data) {
        String diplomCodeStr = data.get("identifier");
        String sn = data.get("surname");
        String n = data.get("name");
        String mn = data.get("middle_name");
        String password = data.get("password");

        if (diplomCodeStr == null || password == null) {
            return ResponseEntity.badRequest().body("Ошибка: Номер диплома и пароль обязательны!");
        }

        Student s = new Student();
        s.setDiplomCode(diplomCodeStr);
        s.setSername(sn != null ? sn : "");
        s.setName(n != null ? n : "");
        s.setMiddleName(mn != null ? mn : "");
        s.setPassword(HashUtil.hashSHA256(password));

        // Если при регистрации студент выбрал ВУЗ из списка, сохраняем его хэш
        if (data.containsKey("hs_code") && data.get("hs_code") != null) {
            s.setHsCode(data.get("hs_code")); // Здесь уже должен быть хэш из JS dataset
        }

        studentRepository.save(s);
        return ResponseEntity.ok(Map.of("message", "Студент успешно зарегистрирован"));
    }

    private ResponseEntity<?> saveUniversity(Map<String, String> data) {
        String hsName = data.get("name");
        String hsCodeRaw = data.get("identifier");
        String password = data.get("password");

        if (hsName == null || hsCodeRaw == null || password == null) {
            return ResponseEntity.badRequest().body("Ошибка: Данные ВУЗа не полные");
        }

        // ПРОВЕРКА НА ДУБЛИКАТ ПО ИМЕНИ
        if (highschoolRepository.existsByName(hsName)) {
            return ResponseEntity.badRequest().body("ВУЗ с таким названием уже зарегистрирован!");
        }

        // Создаем объект ВУЗа
        Highschool hs = new Highschool();
        hs.setHsCode(HashUtil.hashSHA256(hsCodeRaw)); // ID ВУЗа - это хэш его кода/ИНН
        hs.setName(hsName);
        hs.setPassword(HashUtil.hashSHA256(password));

        highschoolRepository.save(hs);

        // Возвращаем JSON, чтобы JS не вылетал с ошибкой парсинга
        return ResponseEntity.ok(Map.of("message", "ВУЗ успешно зарегистрирован"));
    }

    private ResponseEntity<?> saveEmployer(Map<String, String> data) {
        String emailRaw = data.get("identifier");
        String companyName = data.get("name");
        String password = data.get("password");

        if (emailRaw == null || password == null) {
            return ResponseEntity.badRequest().body("Ошибка: Данные не полные");
        }

        String hashedEmail = HashUtil.hashSHA256(emailRaw);
        if (hrRepository.existsById(hashedEmail)) {
            return ResponseEntity.badRequest().body("Работодатель с таким e-mail уже зарегистрирован!");
        }

        HR hr = new HR();
        hr.setEmail(hashedEmail);
        hr.setName(companyName != null ? companyName : "Компания");
        hr.setPassword(HashUtil.hashSHA256(password));

        hrRepository.save(hr);
        return ResponseEntity.ok(Map.of("message", "Работодатель успешно зарегистрирован"));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> data) {
        String type = data.get("type");
        String password = data.get("password");
        String identifier = data.get("identifier");

        if (type == null || password == null || identifier == null) {
            return ResponseEntity.badRequest().body("Ошибка: Не все данные переданы");
        }

        String hashedPassword = HashUtil.hashSHA256(password);
        Map<String, Object> responseBody = new HashMap<>();

        try {
            if ("university".equals(type)) {
                String hashedId = HashUtil.hashSHA256(identifier);
                // Ищем по хэшу ID или по точному имени
                Highschool hs = highschoolRepository.findById(hashedId)
                        .orElseGet(() -> highschoolRepository.findByName(identifier).orElse(null));

                if (hs != null && hs.getPassword().equals(hashedPassword)) {
                    responseBody.put("name", hs.getName());
                    responseBody.put("type", "university");
                    responseBody.put("identifier", hs.getHsCode());
                    return ResponseEntity.ok(responseBody);
                }
            } else if ("student".equals(type)) {
                Optional<Student> studentOpt = studentRepository.findById(identifier);
                if (studentOpt.isPresent() && studentOpt.get().getPassword().equals(hashedPassword)) {
                    Student s = studentOpt.get();
                    responseBody.put("name", s.getSername() + " " + s.getName());
                    responseBody.put("type", "student");
                    responseBody.put("identifier", s.getDiplomCode());
                    return ResponseEntity.ok(responseBody);
                }
            } else if ("employer".equals(type)) {
                String hashedEmail = HashUtil.hashSHA256(identifier);
                Optional<HR> hrOpt = hrRepository.findById(hashedEmail);
                if (hrOpt.isPresent() && hrOpt.get().getPassword().equals(hashedPassword)) {
                    responseBody.put("name", hrOpt.get().getName());
                    responseBody.put("type", "employer");
                    responseBody.put("identifier", hrOpt.get().getEmail());
                    return ResponseEntity.ok(responseBody);
                }
            }
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Ошибка авторизации: " + e.getMessage());
        }

        return ResponseEntity.status(401).body("Неверный логин или пароль");
    }
}