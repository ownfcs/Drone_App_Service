package com.agrispray.dto;

public class AdminSummary {
    private long todayOrders;
    private double todayRevenue;
    private long totalOrders;
    private double totalOnlineAmount;
    private double totalCashAmount;
    // What DSPs collectively owe the company (cash orders not yet settled).
    private double pendingCompanyShareFromCash;
    // What the company collectively owes DSPs (online orders not yet paid out).
    private double pendingDspPayoutOnline;
    private long pendingSettlementsCount;
    // Cash marked "collected" on the booking but not yet confirmed by the DSP.
    private long unconfirmedCashCount;

    public long getTodayOrders() { return todayOrders; }
    public void setTodayOrders(long todayOrders) { this.todayOrders = todayOrders; }
    public double getTodayRevenue() { return todayRevenue; }
    public void setTodayRevenue(double todayRevenue) { this.todayRevenue = todayRevenue; }
    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public double getTotalOnlineAmount() { return totalOnlineAmount; }
    public void setTotalOnlineAmount(double totalOnlineAmount) { this.totalOnlineAmount = totalOnlineAmount; }
    public double getTotalCashAmount() { return totalCashAmount; }
    public void setTotalCashAmount(double totalCashAmount) { this.totalCashAmount = totalCashAmount; }
    public double getPendingCompanyShareFromCash() { return pendingCompanyShareFromCash; }
    public void setPendingCompanyShareFromCash(double pendingCompanyShareFromCash) { this.pendingCompanyShareFromCash = pendingCompanyShareFromCash; }
    public double getPendingDspPayoutOnline() { return pendingDspPayoutOnline; }
    public void setPendingDspPayoutOnline(double pendingDspPayoutOnline) { this.pendingDspPayoutOnline = pendingDspPayoutOnline; }
    public long getPendingSettlementsCount() { return pendingSettlementsCount; }
    public void setPendingSettlementsCount(long pendingSettlementsCount) { this.pendingSettlementsCount = pendingSettlementsCount; }
    public long getUnconfirmedCashCount() { return unconfirmedCashCount; }
    public void setUnconfirmedCashCount(long unconfirmedCashCount) { this.unconfirmedCashCount = unconfirmedCashCount; }
}
