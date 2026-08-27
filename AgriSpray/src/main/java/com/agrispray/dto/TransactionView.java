package com.agrispray.dto;

public class TransactionView {
    private String paymentId;
    private String bookingId;
    private String dspId;
    private String dspName;
    private String farmerName;
    private String farmerPhone;
    private String village;
    private String district;
    private String state;
    private Double amount;
    private String method;
    private String status;
    private Double companyShare;
    private Double dspShare;
    // Who currently holds the money and owes the other side: "DSP" (cash in
    // the DSP's hand, owes the company its commission) or "COMPANY" (online
    // payment collected by the company, owes the DSP their share).
    private String owedBy;
    private String settlementStatus;
    private Long settledAt;
    private Long createdAt;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getDspId() { return dspId; }
    public void setDspId(String dspId) { this.dspId = dspId; }
    public String getDspName() { return dspName; }
    public void setDspName(String dspName) { this.dspName = dspName; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String farmerName) { this.farmerName = farmerName; }
    public String getFarmerPhone() { return farmerPhone; }
    public void setFarmerPhone(String farmerPhone) { this.farmerPhone = farmerPhone; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getCompanyShare() { return companyShare; }
    public void setCompanyShare(Double companyShare) { this.companyShare = companyShare; }
    public Double getDspShare() { return dspShare; }
    public void setDspShare(Double dspShare) { this.dspShare = dspShare; }
    public String getOwedBy() { return owedBy; }
    public void setOwedBy(String owedBy) { this.owedBy = owedBy; }
    public String getSettlementStatus() { return settlementStatus; }
    public void setSettlementStatus(String settlementStatus) { this.settlementStatus = settlementStatus; }
    public Long getSettledAt() { return settledAt; }
    public void setSettledAt(Long settledAt) { this.settledAt = settledAt; }
    public Long getCreatedAt() { return createdAt; }
    public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }
}
