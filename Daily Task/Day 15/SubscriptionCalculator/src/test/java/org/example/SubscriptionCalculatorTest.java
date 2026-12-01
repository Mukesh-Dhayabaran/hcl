package org.example;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubscriptionCalculatorTest {
    private static final LocalDate START = LocalDate.of(2026, 10, 15);
    private static final LocalDate EXPIRY = LocalDate.of(2026, 12, 15);

    @Test
    void calculatesExpiryDateFromPeriod() {
        assertEquals(EXPIRY, subscription(7).expiryDate());
    }

    @Test
    void calculatesSignedDaysRemaining() {
        assertEquals(14, SubscriptionCalculator.daysRemaining(
                subscription(7), LocalDate.of(2026, 12, 1)));
    }

    @Test
    void calculatesZeroDaysRemainingOnExpiryDate() {
        assertEquals(0, SubscriptionCalculator.daysRemaining(subscription(7), EXPIRY));
    }

    @Test
    void reportsExpiredSubscriptions() {
        Subscription subscription = subscription(7);
        LocalDate afterGrace = LocalDate.of(2026, 12, 23);

        assertEquals(-8, SubscriptionCalculator.daysRemaining(subscription, afterGrace));
        assertEquals(SubscriptionStatus.GRACE_PERIOD_ENDED,
                SubscriptionCalculator.status(subscription, afterGrace));
        assertEquals(SubscriptionStatus.EXPIRED,
                SubscriptionCalculator.status(subscription(0), EXPIRY.plusDays(1)));
    }

    @Test
    void calculatesGracePeriodEndAndInclusiveBoundary() {
        Subscription subscription = subscription(7);

        assertEquals(LocalDate.of(2026, 12, 22),
                SubscriptionCalculator.gracePeriodEndDate(subscription));
        assertFalse(SubscriptionCalculator.isWithinGracePeriod(subscription, EXPIRY));
        assertTrue(SubscriptionCalculator.isWithinGracePeriod(
                subscription, EXPIRY.plusDays(1)));
        assertTrue(SubscriptionCalculator.isWithinGracePeriod(
                subscription, SubscriptionCalculator.gracePeriodEndDate(subscription)));
        assertFalse(SubscriptionCalculator.isWithinGracePeriod(
                subscription, SubscriptionCalculator.gracePeriodEndDate(subscription).plusDays(1)));
    }

    @Test
    void identifiesActiveExpiringAndGraceStatuses() {
        Subscription subscription = subscription(7);

        assertEquals(SubscriptionStatus.ACTIVE,
                SubscriptionCalculator.status(subscription, LocalDate.of(2026, 12, 1)));
        assertEquals(SubscriptionStatus.EXPIRING,
                SubscriptionCalculator.status(subscription, LocalDate.of(2026, 12, 10)));
        assertEquals(SubscriptionStatus.IN_GRACE_PERIOD,
                SubscriptionCalculator.status(subscription, EXPIRY.plusDays(1)));
        assertEquals(SubscriptionStatus.GRACE_PERIOD_ENDED,
                SubscriptionCalculator.status(subscription, EXPIRY.plusDays(8)));
    }

    @Test
    void remainsInGracePeriodOnFinalGraceDate() {
        Subscription subscription = subscription(7);
        LocalDate finalGraceDate = SubscriptionCalculator.gracePeriodEndDate(subscription);

        assertEquals(SubscriptionStatus.IN_GRACE_PERIOD,
                SubscriptionCalculator.status(subscription, finalGraceDate));
    }

    @Test
    void convertsIstToUtcWithoutChangingTheInstant() {
        ZonedDateTime ist = LocalDateTime.of(2026, 12, 1, 10, 0)
                .atZone(ZoneId.of("Asia/Kolkata"));
        ZonedDateTime utc = SubscriptionCalculator.convertToUtc(ist);

        assertEquals(ZoneId.of("UTC"), utc.getZone());
        assertEquals(ist.toInstant(), utc.toInstant());
    }

    @Test
    void findsExistingSubscription() {
        Subscription expected = subscription(7);
        SubscriptionLookupService lookup = lookupWith(expected);

        assertEquals(Optional.of(expected), lookup.findById(expected.id()));
    }

    @Test
    void representsMissingAndInvalidIdsAsEmpty() {
        SubscriptionLookupService lookup = lookupWith(subscription(7));

        assertTrue(lookup.findById("missing").isEmpty());
        assertTrue(lookup.findById(null).isEmpty());
        assertTrue(lookup.findById(" ").isEmpty());
    }

    @Test
    void mapAndFlatMapTransformLookupResults() {
        Subscription subscription = subscription(7);
        SubscriptionLookupService lookup = lookupWith(subscription);

        assertEquals(Optional.of(EXPIRY),
                lookup.findById(subscription.id()).map(Subscription::expiryDate));
        assertEquals(Optional.of(subscription),
                lookup.findById(subscription.id()).flatMap(found -> lookup.findById(found.id())));
    }

    @Test
    void directAndLazyFallbacksBehaveAsExpected() {
        Subscription fallback = subscription(0);
        SubscriptionLookupService lookup = lookupWith(subscription(7));
        AtomicBoolean supplierCalled = new AtomicBoolean(false);

        assertSame(fallback, lookup.findById("missing").orElse(fallback));
        assertEquals(fallback, lookup.findById("missing").orElseGet(() -> {
            supplierCalled.set(true);
            return fallback;
        }));
        assertTrue(supplierCalled.get());

        supplierCalled.set(false);
        assertSame(fallback, lookupWith(fallback).findById(fallback.id()).orElseGet(() -> {
            supplierCalled.set(true);
            return subscription(0);
        }));
        assertFalse(supplierCalled.get());
    }

    @Test
    void throwsMeaningfulCustomExceptionForMissingSubscription() {
        SubscriptionLookupService lookup = lookupWith(subscription(7));

        SubscriptionNotFoundException exception = assertThrows(
                SubscriptionNotFoundException.class,
                () -> lookup.findById("SUB-404")
                        .orElseThrow(() -> new SubscriptionNotFoundException("SUB-404")));

        assertEquals("Subscription not found: SUB-404", exception.getMessage());
    }

    @Test
    void rejectsInvalidSubscriptionValuesAndDuplicateIds() {
        assertThrows(IllegalArgumentException.class,
                () -> new Subscription(" ", START, Period.ofMonths(1), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Subscription("SUB", START, Period.ofDays(-1), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Subscription("SUB", START, Period.ofDays(1), -1));
        assertThrows(IllegalArgumentException.class,
                () -> lookupWith(subscription(7), subscription(7)));
    }

    private static Subscription subscription(int gracePeriodDays) {
        return new Subscription("SUB-100", START, Period.ofMonths(2), gracePeriodDays);
    }

    private static SubscriptionLookupService lookupWith(Subscription... subscriptions) {
        return new SubscriptionLookupService(List.of(subscriptions));
    }
}
