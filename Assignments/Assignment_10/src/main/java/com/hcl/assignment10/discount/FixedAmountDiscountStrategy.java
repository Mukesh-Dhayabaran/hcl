package com.hcl.assignment10.discount;

public final class FixedAmountDiscountStrategy implements DiscountStrategy {
    private final double discount;

    public FixedAmountDiscountStrategy(double discount) {
        if (!Double.isFinite(discount) || discount < 0) {
            throw new IllegalArgumentException("Fixed discount must be finite and non-negative");
        }
        this.discount = discount;
    }

    @Override
    public double calculateDiscount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Amount must be finite and non-negative");
        }
        return Math.min(discount, amount);
    }
}
