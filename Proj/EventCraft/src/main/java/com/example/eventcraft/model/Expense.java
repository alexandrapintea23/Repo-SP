package com.example.eventcraft.model;

import java.math.BigDecimal;

public class Expense extends Element {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999999.99");
    private BigDecimal amount;

    protected Expense() {
    }

    public Expense(String name, BigDecimal amount) {
        super(name, "");
        setAmount(amount);
    }

    @Override
    public NodeType type() {
        return NodeType.EXPENSE;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.compareTo(MAX_AMOUNT) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount must be between 0 and 999999999999.99 with at most two decimal places.");
        }
        this.amount = amount.setScale(2);
    }
}
