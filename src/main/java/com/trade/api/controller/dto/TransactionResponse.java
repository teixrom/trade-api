package com.trade.api.controller.dto;

import com.trade.api.model.Transaction;
import com.trade.api.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionResponse {

    private Long id;
    private String assetName;
    private TransactionType type;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalValue;
    private BigDecimal totalTax;
    private LocalDateTime date;

    public static TransactionResponse fromEntity(Transaction t) {
        TransactionResponse r = new TransactionResponse();
        r.id = t.getId();
        r.assetName = t.getAssetName();
        r.type = t.getType();
        r.quantity = t.getQuantity();
        r.unitPrice = t.getUnitPrice();
        r.totalValue = t.getUnitPrice().multiply(BigDecimal.valueOf(t.getQuantity()));
        r.totalTax = t.getTotalTax();
        r.date = t.getDate();
        return r;
    }

    public Long getId() { return id; }
    public String getAssetName() { return assetName; }
    public TransactionType getType() { return type; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotalValue() { return totalValue; }
    public BigDecimal getTotalTax() { return totalTax; }
    public LocalDateTime getDate() { return date; }
}
