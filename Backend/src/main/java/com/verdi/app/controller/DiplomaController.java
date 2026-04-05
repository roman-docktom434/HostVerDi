package com.verdi.app.controller;

import com.verdi.app.entity.Diplom;
import com.verdi.app.repository.DiplomRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:63343", allowCredentials = "true")
public class DiplomaController {

    @Autowired
    private DiplomRepository diplomRepository;

    private static final String SALT = "MySecretVibeKey2026";

    @GetMapping("/diploms/all")
    public ResponseEntity<List<Diplom>> getAllDiplomas() {
        return ResponseEntity.ok(diplomRepository.findAll());
    }

    @PostMapping("/upload")
    public ResponseEntity<String> handleFileUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("universityName") String universityName,
            @RequestParam("innCode") String innStr,
            @RequestParam("cancelled") Integer cancelledStatus,
            @RequestParam("hsCode") String hsCodeFromFrontend) { // Хэш из localStorage

        if (file.isEmpty()) return ResponseEntity.badRequest().body("Файл пуст");

        String fileName = file.getOriginalFilename();

        try (InputStream is = file.getInputStream()) {
            List<Map<String, Object>> records;

            if (fileName != null && (fileName.endsWith(".xlsx") || fileName.endsWith(".xls"))) {
                records = parseExcel(is, universityName, innStr, cancelledStatus);
            } else if (fileName != null && fileName.endsWith(".csv")) {
                records = parseCSV(is, universityName, innStr, cancelledStatus);
            } else {
                return ResponseEntity.badRequest().body("Неподдерживаемый формат файла");
            }

            List<Diplom> diplomas = records.stream().map(data -> {
                Diplom d = new Diplom();

                // 1. Номер диплома (ID)
                String dipStr = String.valueOf(data.get("Diplom_number")).replaceAll("\\D", "");
                if (!dipStr.isEmpty()) {
                    d.setDiplomNumber(Integer.parseInt(dipStr));
                }

                // 2. Данные из файла
                d.setFullName((String) data.get("full_name"));
                d.setYear((Integer) data.get("Year"));
                d.setFaculty((String) data.get("Faculty"));
                d.setCancelled((Integer) data.get("Cancelled"));
                d.setHashCode((String) data.get("Hash_code"));

                // 3. ПРИВЯЗКА К ВУЗУ (String hsCode)
                d.setHsCode(hsCodeFromFrontend);

                return d;
            }).toList();

            diplomRepository.saveAll(diplomas);
            return ResponseEntity.ok("В реестр успешно записано: " + diplomas.size() + " строк.");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().body("Ошибка при обработке: " + e.getMessage());
        }
    }

    private List<Map<String, Object>> parseExcel(InputStream is, String uni, String inn, Integer cancelled) throws Exception {
        List<Map<String, Object>> list = new ArrayList<>();
        Workbook workbook = WorkbookFactory.create(is);
        Sheet sheet = workbook.getSheetAt(0);
        DataFormatter df = new DataFormatter();

        Row headerRow = sheet.getRow(0);
        if (headerRow == null) throw new Exception("Заголовок не найден");

        int iFio = -1, iDip = -1, iYear = -1, iFaculty = -1;
        for (Cell cell : headerRow) {
            String val = df.formatCellValue(cell).trim().toLowerCase();
            if (val.contains("фио") || val.contains("fio") || val.contains("name")) iFio = cell.getColumnIndex();
            if (val.contains("номер") || val.contains("number") || val.contains("diplom")) iDip = cell.getColumnIndex();
            if (val.contains("год") || val.contains("year")) iYear = cell.getColumnIndex();
            if (val.contains("спец") || val.contains("факультет") || val.contains("faculty")) iFaculty = cell.getColumnIndex();
        }

        if (iFio == -1 || iDip == -1) throw new Exception("Не найдены обязательные колонки: ФИО и Номер диплома");

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String fio = df.formatCellValue(row.getCell(iFio));
            String dipStr = df.formatCellValue(row.getCell(iDip));
            if (fio.isEmpty() || dipStr.isEmpty()) continue;

            String yearStr = iYear != -1 ? df.formatCellValue(row.getCell(iYear)) : "2026";
            String faculty = iFaculty != -1 ? df.formatCellValue(row.getCell(iFaculty)) : "Не указано";

            list.add(createDataMap(fio, dipStr, yearStr, faculty, uni, inn, cancelled));
        }
        workbook.close();
        return list;
    }

    private List<Map<String, Object>> parseCSV(InputStream is, String uni, String inn, Integer cancelled) throws Exception {
        List<Map<String, Object>> list = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            CSVParser parser = CSVFormat.DEFAULT.withDelimiter(';').withFirstRecordAsHeader().parse(reader);
            for (CSVRecord record : parser) {
                list.add(createDataMap(
                        record.get(0), // ФИО обычно первая колонка
                        record.get(1), // Номер диплома вторая
                        record.isMapped("Год") ? record.get("Год") : "2026",
                        record.isMapped("Специальность") ? record.get("Специальность") : "Не указано",
                        uni, inn, cancelled));
            }
        }
        return list;
    }

    private Map<String, Object> createDataMap(String fio, String dip, String year, String fac, String uni, String inn, Integer cancelled) {
        Map<String, Object> map = new HashMap<>();
        String cleanDip = dip.replaceAll("\\D", "");
        int cleanYear = (year == null || year.isEmpty()) ? 2026 : Integer.parseInt(year.replaceAll("\\D", ""));

        map.put("full_name", fio);
        map.put("Diplom_number", cleanDip);
        map.put("Year", cleanYear);
        map.put("Faculty", fac);
        map.put("Cancelled", cancelled);
        // Хэш для проверки подлинности записи
        map.put("Hash_code", generateHash(fio + dip + uni + inn));
        return map;
    }

    private String generateHash(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((data + SALT).getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) { return "error"; }
    }
}