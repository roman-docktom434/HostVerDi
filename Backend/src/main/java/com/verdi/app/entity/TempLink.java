package com.verdi.app.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "temp_links")
public class TempLink {

    @Id
    private String token;

    @Column(name = "diplom_code", nullable = false)
    private String diplomCode;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    // Конструкторы
    public TempLink() {}

    public TempLink(String token, String diplomCode, LocalDateTime expiryDate) {
        this.token = token;
        this.diplomCode = diplomCode;
        this.expiryDate = expiryDate;
    }

    // Геттеры и сеттеры
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getDiplomCode() { return diplomCode; }
    public void setDiplomCode(String diplomCode) { this.diplomCode = diplomCode; }

    public LocalDateTime getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDateTime expiryDate) { this.expiryDate = expiryDate; }
}