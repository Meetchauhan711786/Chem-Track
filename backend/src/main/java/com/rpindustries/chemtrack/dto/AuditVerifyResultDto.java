package com.rpindustries.chemtrack.dto;

public class AuditVerifyResultDto {
    private boolean valid;
    private long totalRecords;
    private long verifiedRecords;
    private Long firstBrokenId;
    private String message;

    public AuditVerifyResultDto(boolean valid, long totalRecords, long verifiedRecords, Long firstBrokenId, String message) {
        this.valid = valid;
        this.totalRecords = totalRecords;
        this.verifiedRecords = verifiedRecords;
        this.firstBrokenId = firstBrokenId;
        this.message = message;
    }

    public boolean isValid() { return valid; }
    public long getTotalRecords() { return totalRecords; }
    public long getVerifiedRecords() { return verifiedRecords; }
    public Long getFirstBrokenId() { return firstBrokenId; }
    public String getMessage() { return message; }
}
