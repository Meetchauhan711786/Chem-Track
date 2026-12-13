package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.dto.AdminMasterDtos;
import com.rpindustries.chemtrack.entity.AppSettings;
import com.rpindustries.chemtrack.entity.AuditAction;
import com.rpindustries.chemtrack.repository.AppSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {

    private final AppSettingsRepository settingsRepository;
    private final AuditService auditService;

    public SettingsService(AppSettingsRepository settingsRepository, AuditService auditService) {
        this.settingsRepository = settingsRepository;
        this.auditService = auditService;
    }

    public AppSettings getSettings() {
        return settingsRepository.findById(1L).orElseGet(() -> {
            AppSettings defaults = new AppSettings();
            defaults.setId(1L);
            return settingsRepository.save(defaults);
        });
    }

    @Transactional
    public AppSettings updateSettings(AdminMasterDtos.UpdateSettingsRequest req) {
        AppSettings current = getSettings();
        if (req.getOperatorName() != null) current.setOperatorName(req.getOperatorName().trim());
        if (req.getOperatorEmail() != null) current.setOperatorEmail(req.getOperatorEmail().trim());
        if (req.getAppearanceTheme() != null) current.setAppearanceTheme(req.getAppearanceTheme());
        if (req.getStockLimitNotifications() != null) current.setStockLimitNotifications(req.getStockLimitNotifications());
        if (req.getDefaultLowStockThreshold() != null) current.setDefaultLowStockThreshold(req.getDefaultLowStockThreshold());
        if (req.getExpiryAlertDays() != null) current.setExpiryAlertDays(req.getExpiryAlertDays());
        if (req.getCompanyGstin() != null) current.setCompanyGstin(req.getCompanyGstin().trim());
        if (req.getAlertRecipientEmail() != null) current.setAlertRecipientEmail(req.getAlertRecipientEmail().trim());

        AppSettings saved = settingsRepository.save(current);
        auditService.log(AuditAction.UPDATE_SETTINGS, "AppSettings", "1",
                "Theme: " + saved.getAppearanceTheme() + ", Expiry alert days: " + saved.getExpiryAlertDays());
        return saved;
    }
}
