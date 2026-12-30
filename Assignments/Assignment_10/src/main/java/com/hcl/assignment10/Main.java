package com.hcl.assignment10;

import com.hcl.assignment10.checkout.CheckoutService;
import com.hcl.assignment10.discount.FixedAmountDiscountStrategy;
import com.hcl.assignment10.discount.PercentageDiscountStrategy;
import com.hcl.assignment10.model.User;
import com.hcl.assignment10.model.UserProfile;
import com.hcl.assignment10.notification.ConsoleEmailSender;
import com.hcl.assignment10.notification.NotificationSenderFactory;
import com.hcl.assignment10.notification.NotificationType;
import com.hcl.assignment10.notification.sms.SimulatedLegacySmsGateway;
import com.hcl.assignment10.registration.UserRegistrationService;
import com.hcl.assignment10.repository.InMemoryUserRepository;
import com.hcl.assignment10.validation.DefaultUserValidator;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        var profile = new UserProfile.Builder("Asha Kumar", "asha@example.com")
                .phoneNumber("+91-90000-00000")
                .address("Chennai")
                .build();
        System.out.printf("Profile built for %s (%s)%n", profile.name(), profile.email());

        var registrationService = new UserRegistrationService(
                new DefaultUserValidator(),
                new InMemoryUserRepository(),
                new ConsoleEmailSender());
        registrationService.register(new User(profile.name(), profile.email()));

        var notificationFactory = new NotificationSenderFactory(new SimulatedLegacySmsGateway());
        notificationFactory.create(NotificationType.EMAIL)
                .send(profile.email(), "Your account is ready.");
        notificationFactory.create(NotificationType.SMS)
                .send(profile.phoneNumber(), "Welcome!");

        double amount = 100.0;
        var percentageCheckout = new CheckoutService(new PercentageDiscountStrategy(10));
        var fixedCheckout = new CheckoutService(new FixedAmountDiscountStrategy(15));
        System.out.printf("10%% discount: %.2f; total: %.2f%n",
                percentageCheckout.calculateDiscount(amount), percentageCheckout.calculateTotal(amount));
        System.out.printf("Fixed discount: %.2f; total: %.2f%n",
                fixedCheckout.calculateDiscount(amount), fixedCheckout.calculateTotal(amount));
    }
}
