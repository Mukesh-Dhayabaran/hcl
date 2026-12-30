package com.hcl.assignment10.checkout;

import com.hcl.assignment10.discount.DiscountStrategy;

import java.util.Objects;

public final class CheckoutService {
    private final DiscountStrategy discountStrategy;

    public CheckoutService(DiscountStrategy discountStrategy) {
        this.discountStrategy = Objects.requireNonNull(discountStrategy, "discountStrategy");
    }

    public double calculateDiscount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Amount must be finite and non-negative");
        }
        double discount = discountStrategy.calculateDiscount(amount);
        if (!Double.isFinite(discount) || discount < 0) {
            throw new IllegalArgumentException("Strategy must return a finite, non-negative discount");
        }
        return Math.min(amount, discount);
    }

    public double calculateTotal(double amount) {
        return amount - calculateDiscount(amount);
    }
}
