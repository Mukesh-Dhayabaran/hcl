package com.hcl.assignment10;

import com.hcl.assignment10.checkout.CheckoutService;
import com.hcl.assignment10.discount.DiscountStrategy;
import com.hcl.assignment10.discount.FixedAmountDiscountStrategy;
import com.hcl.assignment10.discount.PercentageDiscountStrategy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CheckoutServiceTest {
    @Test
    void percentageDiscountCalculatesCorrectly() {
        assertEquals(20.0, new PercentageDiscountStrategy(20).calculateDiscount(100), 0.0001);
    }

    @Test
    void fixedDiscountCalculatesCorrectly() {
        assertEquals(15.0, new FixedAmountDiscountStrategy(15).calculateDiscount(100), 0.0001);
    }

    @Test
    void sameCheckoutServiceAcceptsEitherStrategy() {
        assertEquals(90.0, new CheckoutService(new PercentageDiscountStrategy(10)).calculateTotal(100), 0.0001);
        assertEquals(85.0, new CheckoutService(new FixedAmountDiscountStrategy(15)).calculateTotal(100), 0.0001);
    }

    @Test
    void discountCannotExceedOrderAmount() {
        assertEquals(5.0, new CheckoutService(new FixedAmountDiscountStrategy(50)).calculateDiscount(5), 0.0001);
        assertEquals(0.0, new CheckoutService(new FixedAmountDiscountStrategy(50)).calculateTotal(0), 0.0001);
    }

    @Test
    void rejectsInvalidAmountsAndStrategyConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscountStrategy(101));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscountStrategy(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new FixedAmountDiscountStrategy(-1));
        assertThrows(IllegalArgumentException.class,
                () -> new CheckoutService(new FixedAmountDiscountStrategy(1)).calculateDiscount(Double.POSITIVE_INFINITY));
        DiscountStrategy invalidStrategy = amount -> Double.NaN;
        assertThrows(IllegalArgumentException.class, () -> new CheckoutService(invalidStrategy).calculateDiscount(10));
    }
}
