package com.verdi.app.controller;

import com.verdi.app.entity.UniversityDict;
import com.verdi.app.repository.UniversityDictRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dict")
// Уточняем CORS под твой порт фронтенда
@CrossOrigin(origins = "http://localhost:63343", allowCredentials = "true")
public class DictionaryController {

    @Autowired
    private UniversityDictRepository dictRepository;

    @GetMapping("/universities")
    public List<String> getSuggestions(@RequestParam String query) {
        if (query == null || query.length() < 3) return List.of();

        // Ограничиваем выборку первыми 10 совпадениями
        Pageable limit = PageRequest.of(0, 10);

        return dictRepository.findByFullNameContainingIgnoreCase(query, limit)
                .stream()
                .map(UniversityDict::getFullName)
                .collect(Collectors.toList());
    }
}