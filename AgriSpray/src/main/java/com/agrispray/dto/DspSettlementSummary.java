package com.agrispray.dto;

public class DspSettlementSummary {
    private String dspId;
    private String dspName;
    private long totalOrders;
    private double totalOnlineAmount;
    private double totalCashAmount;
    private double companyShareOwedByDsp;
    private double dspShareOwedByCompany;
    private long pendingCount;

    public String getDspId() { return dspId; }
    public void setDspId(String dspId) { this.dspId = dspId; }
    public String getDspName() { return dspName; }
    public void setDspName(String dspName) { this.dspName = dspName; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public double getTotalOnlineAmount() { return totalOnlineAmount; }
    public void setTotalOnlineAmount(double totalOnlineAmount) { this.totalOnlineAmount = totalOnlineAmount; }
    public double getTotalCashAmount() { return totalCashAmount; }
    public void setTotalCashAmount(double totalCashAmount) { this.totalCashAmount = totalCashAmount; }
    public double getCompanyShareOwedByDsp() { return companyShareOwedByDsp; }
    public void setCompanyShareOwedByDsp(double companyShareOwedByDsp) { this.companyShareOwedByDsp = companyShareOwedByDsp; }
    public double getDspShareOwedByCompany() { return dspShareOwedByCompany; }
    public void setDspShareOwedByCompany(double dspShareOwedByCompany) { this.dspShareOwedByCompany = dspShareOwedByCompany; }
    public long getPendingCount() { return pendingCount; }
    public void setPendingCount(long pendingCount) { this.pendingCount = pendingCount; }
}
