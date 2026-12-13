package com.rpindustries.chemtrack.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.rpindustries.chemtrack.entity.HolidayType;
import com.rpindustries.chemtrack.entity.ShiftType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AdminMasterDtos {

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class SupplierRequest {
        @NotBlank private String supplierCode;
        @NotBlank private String name;
        private String gstin;
        private String contactPerson;
        private String email;
        private String phone;
        private String address;

        public String getSupplierCode() { return supplierCode; }
        public void setSupplierCode(String supplierCode) { this.supplierCode = supplierCode; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getGstin() { return gstin; }
        public void setGstin(String gstin) { this.gstin = gstin; }
        public String getContactPerson() { return contactPerson; }
        public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class CustomerRequest {
        @NotBlank private String customerCode;
        @NotBlank private String name;
        private String gstin;
        @NotBlank private String stateCode = "24";
        private String contactPerson;
        private String email;
        private String phone;
        private String address;

        public String getCustomerCode() { return customerCode; }
        public void setCustomerCode(String customerCode) { this.customerCode = customerCode; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getGstin() { return gstin; }
        public void setGstin(String gstin) { this.gstin = gstin; }
        public String getStateCode() { return stateCode; }
        public void setStateCode(String stateCode) { this.stateCode = stateCode; }
        public String getContactPerson() { return contactPerson; }
        public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class CreatePoRequest {
        private Long supplierId;
        @NotBlank private String chemicalId;
        @NotNull private BigDecimal orderedQuantity;
        private String sourceRequestCode;

        public Long getSupplierId() { return supplierId; }
        public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
        public String getChemicalId() { return chemicalId; }
        public void setChemicalId(String chemicalId) { this.chemicalId = chemicalId; }
        public BigDecimal getOrderedQuantity() { return orderedQuantity; }
        public void setOrderedQuantity(BigDecimal orderedQuantity) { this.orderedQuantity = orderedQuantity; }
        public String getSourceRequestCode() { return sourceRequestCode; }
        public void setSourceRequestCode(String sourceRequestCode) { this.sourceRequestCode = sourceRequestCode; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class ReceiveGoodsRequest {
        @NotBlank private String lotNumber;
        @NotNull private LocalDate expiryDate;

        public String getLotNumber() { return lotNumber; }
        public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class CreateShiftRequest {
        private String unitName = "Plant Floor Roster - Panoli Unit";
        @NotNull private ShiftType shiftType;
        @NotBlank private String shiftName;
        @NotBlank private String timeRange;
        private String accentColor = "blue";
        @NotBlank private String supervisorName;
        @Min(0) private Integer assignedOperatorsCount = 8;

        public String getUnitName() { return unitName; }
        public void setUnitName(String unitName) { this.unitName = unitName; }
        public ShiftType getShiftType() { return shiftType; }
        public void setShiftType(ShiftType shiftType) { this.shiftType = shiftType; }
        public String getShiftName() { return shiftName; }
        public void setShiftName(String shiftName) { this.shiftName = shiftName; }
        public String getTimeRange() { return timeRange; }
        public void setTimeRange(String timeRange) { this.timeRange = timeRange; }
        public String getAccentColor() { return accentColor; }
        public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
        public String getSupervisorName() { return supervisorName; }
        public void setSupervisorName(String supervisorName) { this.supervisorName = supervisorName; }
        public Integer getAssignedOperatorsCount() { return assignedOperatorsCount; }
        public void setAssignedOperatorsCount(Integer assignedOperatorsCount) { this.assignedOperatorsCount = assignedOperatorsCount; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class CreateHolidayRequest {
        @NotNull private LocalDate holidayDate;
        @NotBlank private String title;
        @NotNull private HolidayType holidayType;
        private String description;

        public LocalDate getHolidayDate() { return holidayDate; }
        public void setHolidayDate(LocalDate holidayDate) { this.holidayDate = holidayDate; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public HolidayType getHolidayType() { return holidayType; }
        public void setHolidayType(HolidayType holidayType) { this.holidayType = holidayType; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class CreateQcRequest {
        @NotBlank private String batchId;
        @NotBlank private String chemicalName;
        @NotBlank private String testProtocol;
        @NotBlank private String scheduledDate;

        public String getBatchId() { return batchId; }
        public void setBatchId(String batchId) { this.batchId = batchId; }
        public String getChemicalName() { return chemicalName; }
        public void setChemicalName(String chemicalName) { this.chemicalName = chemicalName; }
        public String getTestProtocol() { return testProtocol; }
        public void setTestProtocol(String testProtocol) { this.testProtocol = testProtocol; }
        public String getScheduledDate() { return scheduledDate; }
        public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    public static class UpdateSettingsRequest {
        private String operatorName;
        private String operatorEmail;
        private String appearanceTheme;
        private Boolean stockLimitNotifications;
        private BigDecimal defaultLowStockThreshold;
        private Integer expiryAlertDays;
        private String companyGstin;
        private String alertRecipientEmail;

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
}
