package com.verdi.app.controller;

import com.verdi.app.entity.Student;
import com.verdi.app.entity.TempLink;
import com.verdi.app.repository.StudentRepository;
import com.verdi.app.repository.HighschoolRepository;
import com.verdi.app.repository.TempRepository;
import com.verdi.app.service.QrCodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:63343", allowCredentials = "true")
public class StudentController {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private HighschoolRepository highschoolRepository;

    @Autowired
    private TempRepository tempLinkRepository;

    @Autowired
    private QrCodeService qrCodeService;

    @GetMapping("/profile/{code}")
    public ResponseEntity<?> getStudentProfile(@PathVariable String code) {
        if (code == null || code.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Введите номер диплома"));
        }

        return studentRepository.findById(code).map(student -> {
            Map<String, Object> response = new HashMap<>();

            // 1. Извлекаем поля и сразу чистим от null и строки "undefined"
            String sn = cleanNamePart(student.getSername());
            String n = cleanNamePart(student.getName());
            String mn = cleanNamePart(student.getMiddleName());

            // 2. Склеиваем ФИО, убирая лишние пробелы
            String fullName = (sn + " " + n + " " + mn).trim().replaceAll("\\s+", " ");

            // Если после чистки всё пусто — ставим заглушку
            if (fullName.isEmpty()) {
                fullName = "Студент";
            }

            response.put("fio", fullName);
            response.put("diplomCode", student.getDiplomCode());

            // 3. Поиск ВУЗа
            String universityName = "ВУЗ не указан";
            if (student.getHsCode() != null) {
                universityName = highschoolRepository.findById(student.getHsCode())
                        .map(vuz -> vuz.getName())
                        .orElse("ВУЗ не найден в реестре");
            }

            response.put("universityName", universityName);
            response.put("status", "Верифицирован");

            return ResponseEntity.ok(response);
        }).orElse(ResponseEntity.status(404).body(Map.of("error", "Студент не найден")));
    }

    private String cleanNamePart(String part) {
        if (part == null || part.trim().equalsIgnoreCase("undefined") || part.trim().isEmpty()) {
            return "";
        }
        return part.trim();
    }

    @GetMapping(value = "/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getQrCode(@RequestParam("code") String code) {
        try {
            String url = "http://localhost:63343/verify.html?code=" + code;
            byte[] image = qrCodeService.generateQrCode(url, 250, 250);
            return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(image);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/generate-link")
    public ResponseEntity<?> generateTempLink(@RequestParam String diplomCode, @RequestParam int hours) {
        try {
            if (!studentRepository.existsById(diplomCode)) {
                return ResponseEntity.status(404).body(Map.of("error", "Диплом не найден"));
            }

            String token = UUID.randomUUID().toString();
            LocalDateTime expiry = LocalDateTime.now().plusHours(hours);

            TempLink tempLink = new TempLink();
            tempLink.setToken(token);
            tempLink.setDiplomCode(diplomCode);
            tempLink.setExpiryDate(expiry);

            tempLinkRepository.save(tempLink);

            String fullUrl = "http://localhost:63343/verify.html?token=" + token;

            return ResponseEntity.ok(Map.of(
                    "link", fullUrl,
                    "expiry", expiry.toString()
            ));

        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Ошибка: " + e.getMessage()));
        }
    }
}