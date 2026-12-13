package com.rpindustries.chemtrack.service;

import com.rpindustries.chemtrack.entity.*;
import com.rpindustries.chemtrack.repository.AlertNotificationRepository;
import com.rpindustries.chemtrack.repository.AppSettingsRepository;
import com.rpindustries.chemtrack.repository.ChemicalRepository;
import com.rpindustries.chemtrack.repository.StockLotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(AlertSchedulerService.class);

    private final ChemicalRepository chemicalRepo;
    private final StockLotRepository lotRepo;
    private final AppSettingsRepository settingsRepo;
    private final AlertNotificationRepository alertRepo;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.host:}")
    private String mailHost;

    public AlertSchedulerService(ChemicalRepository chemicalRepo,
                                 StockLotRepository lotRepo,
                                 AppSettingsRepository settingsRepo,
                                 AlertNotificationRepository alertRepo,
                                 ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.chemicalRepo = chemicalRepo;
        this.lotRepo = lotRepo;
        this.settingsRepo = settingsRepo;
        this.alertRepo = alertRepo;
        this.mailSenderProvider = mailSenderProvider;
    }

    @Scheduled(fixedDelay = 300000, initialDelay = 15000)
    @Transactional
    public void evaluateAlerts() {
        AppSettings settings = settingsRepo.findById(1L).orElse(new AppSettings());
        if (!Boolean.TRUE.equals(settings.getStockLimitNotifications())) {
            return;
        }

        LocalDate today = LocalDate.now();
        int alertDays = settings.getExpiryAlertDays() != null ? settings.getExpiryAlertDays() : 30;
        LocalDate cutoff = today.plusDays(alertDays);

        for (Chemical chem : chemicalRepo.findLowStockChemicals()) {
            createAlertIfNew(AlertType.LOW_STOCK, chem.getChemicalId(), "-",
                    "Low stock alert: " + chem.getName() + " (" + chem.getStock() + " " + chem.getUnit()
                            + " <= threshold " + chem.getLowStockThreshold() + ")", settings);
        }

        for (StockLot lot : lotRepo.findLotsExpiringOnOrBefore(cutoff)) {
            AlertType type = lot.getExpiryDate().isBefore(today) ? AlertType.EXPIRED_LOT : AlertType.EXPIRING_SOON;
            createAlertIfNew(type, lot.getChemicalId(), lot.getLotNumber(),
                    (type == AlertType.EXPIRED_LOT ? "EXPIRED lot " : "Expiring soon lot ")
                            + lot.getLotNumber() + " (" + lot.getChemicalName() + ", exp: " + lot.getExpiryDate() + ")",
                    settings);
        }
    }

    private void createAlertIfNew(AlertType type, String chemicalId, String lotNumber,
                                  String message, AppSettings settings) {
        if (alertRepo.existsByAlertTypeAndChemicalIdAndLotNumberAndAcknowledgedFalse(type, chemicalId, lotNumber)) {
            return;
        }
        AlertNotification alert = new AlertNotification();
        alert.setAlertType(type);
        alert.setChemicalId(chemicalId);
        alert.setLotNumber(lotNumber);
        alert.setMessage(message);
        alert.setAcknowledged(false);
        alert.setCreatedAt(LocalDateTime.now());
        alertRepo.save(alert);

        sendEmailIfConfigured(settings.getAlertRecipientEmail(), "[Chem-Track Alert] " + type, message);
    }

    private void sendEmailIfConfigured(String to, String subject, String body) {
        if (mailHost == null || mailHost.isBlank() || to == null || to.isBlank()) {
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) return;
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(body);
            sender.send(mail);
        } catch (Exception ex) {
            log.warn("SMTP email alert skipped: {}", ex.getMessage());
        }
    }

    public List<AlertNotification> getActiveAlerts() {
        return alertRepo.findByAcknowledgedFalseOrderByCreatedAtDesc();
    }

    @Transactional
    public void acknowledgeAlert(Long id) {
        alertRepo.findById(id).ifPresent(a -> {
            a.setAcknowledged(true);
            alertRepo.save(a);
        });
    }
}
