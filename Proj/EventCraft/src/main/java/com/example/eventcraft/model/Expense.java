package com.example.eventcraft.model;

import com.example.eventcraft.visitor.Visitor;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.math.BigDecimal;

@Entity
@DiscriminatorValue("EXPENSE")
public class Expense extends Element {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999999.99");
    @Column(precision = 14, scale = 2)
    private BigDecimal amount;

    protected Expense() {
    }

    public Expense(String name, BigDecimal amount) {
        super(name, "");
        setAmount(amount);
    }

    @Override
    public void accept(Visitor visitor) {
        visitor.visit(this);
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
