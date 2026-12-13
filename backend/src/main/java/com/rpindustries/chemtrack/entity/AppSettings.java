package com.rpindustries.chemtrack.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "app_settings")
public class AppSettings {

    @Id
    private Long id = 1L;

    @Column(name = "operator_name", nullable = false, length = 100)
    private String operatorName = "Plant Admin";

    @Column(name = "operator_email", nullable = false, length = 120)
    private String operatorEmail = "admin@rpindustries.com";

    @Column(name = "appearance_theme", nullable = false, length = 30)
    private String appearanceTheme = "Light Mode";

    @Column(name = "stock_limit_notifications", nullable = false)
    private Boolean stockLimitNotifications = true;

    @Column(name = "default_low_stock_threshold", nullable = false, precision = 14, scale = 3)
    private BigDecimal defaultLowStockThreshold = new BigDecimal("150.000");

    @Column(name = "expiry_alert_days", nullable = false)
    private Integer expiryAlertDays = 30;

    @Column(name = "company_gstin", nullable = false, length = 30)
    private String companyGstin = "24AABCR1234F1Z5";

    @Column(name = "alert_recipient_email", length = 120)
    private String alertRecipientEmail = "alerts@rpindustries.com";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }

    public String getOperatorEmail() { return operatorEmail; }
    public void setOperatorEmail(String operatorEmail) { this.operatorEmail = operatorEmail; }

    public String getAppearanceTheme() { return appearanceTheme; }
    public void setAppearanceTheme(String appearanceTheme) { this.appearanceTheme = appearanceTheme; }

    public Boolean getStockLimitNotifications() { return stockLimitNotifications; }
    public void setStockLimitNotifications(Boolean stockLimitNotifications) { this.stockLimitNotifications = stockLimitNotifications; }

    public BigDecimal getDefaultLowStockThreshold() { return defaultLowStockThreshold; }
    public void setDefaultLowStockThreshold(BigDecimal defaultLowStockThreshold) { this.defaultLowStockThreshold = defaultLowStockThreshold; }

    public Integer getExpiryAlertDays() { return expiryAlertDays; }
    public void setExpiryAlertDays(Integer expiryAlertDays) { this.expiryAlertDays = expiryAlertDays; }

    public String getCompanyGstin() { return companyGstin; }
    public void setCompanyGstin(String companyGstin) { this.companyGstin = companyGstin; }

    public String getAlertRecipientEmail() { return alertRecipientEmail; }
    public void setAlertRecipientEmail(String alertRecipientEmail) { this.alertRecipientEmail = alertRecipientEmail; }
}
