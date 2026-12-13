package com.rpindustries.chemtrack.dto;

public class DashboardSummaryDto {
    private long totalApiBatches;
    private long pendingQcApprovals;
    private long criticalStockAlerts;
    private String serverStatus;

    public DashboardSummaryDto(long totalApiBatches, long pendingQcApprovals,
                               long criticalStockAlerts, String serverStatus) {
        this.totalApiBatches = totalApiBatches;
        this.pendingQcApprovals = pendingQcApprovals;
        this.criticalStockAlerts = criticalStockAlerts;
        this.serverStatus = serverStatus;
    }

    public long getTotalApiBatches() { return totalApiBatches; }
    public void setTotalApiBatches(long totalApiBatches) { this.totalApiBatches = totalApiBatches; }

    public long getPendingQcApprovals() { return pendingQcApprovals; }
    public void setPendingQcApprovals(long pendingQcApprovals) { this.pendingQcApprovals = pendingQcApprovals; }

    public long getCriticalStockAlerts() { return criticalStockAlerts; }
    public void setCriticalStockAlerts(long criticalStockAlerts) { this.criticalStockAlerts = criticalStockAlerts; }

    public String getServerStatus() { return serverStatus; }
    public void setServerStatus(String serverStatus) { this.serverStatus = serverStatus; }
}
