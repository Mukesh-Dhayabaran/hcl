package com.hcl.assignment10;

import com.hcl.assignment10.model.User;
import com.hcl.assignment10.model.UserProfile;
import com.hcl.assignment10.notification.EmailNotificationSender;
import com.hcl.assignment10.notification.NotificationSender;
import com.hcl.assignment10.notification.NotificationSenderFactory;
import com.hcl.assignment10.notification.NotificationType;
import com.hcl.assignment10.notification.sms.LegacySmsGateway;
import com.hcl.assignment10.notification.sms.LegacySmsGatewayAdapter;
import com.hcl.assignment10.repository.DuplicateEmailException;
import com.hcl.assignment10.repository.InMemoryUserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PatternsTest {
    @Test
    void factoryCreatesExpectedNotificationSenders() {
        var factory = new NotificationSenderFactory((number, text) -> { });
        assertInstanceOf(EmailNotificationSender.class, factory.create(NotificationType.EMAIL));
        assertInstanceOf(LegacySmsGatewayAdapter.class, factory.create(NotificationType.SMS));
    }

    @Test
    void adapterMapsApplicationNotificationToLegacyGatewayApi() {
        String[] received = new String[2];
        LegacySmsGateway gateway = (mobileNumber, textContent) -> {
            received[0] = mobileNumber;
            received[1] = textContent;
        };
        NotificationSender sender = new LegacySmsGatewayAdapter(gateway);

        sender.send("+1-555-0100", "Order shipped");

        assertArrayEquals(new String[]{"+1-555-0100", "Order shipped"}, received);
    }

    @Test
    void repositorySavesAndRetrievesAndRejectsDuplicateEmail() {
        var repository = new InMemoryUserRepository();
        var user = new User("Asha", "asha@example.com");

        repository.save(user);

        assertEquals(user, repository.findByEmail("ASHA@example.com").orElseThrow());
        assertTrue(repository.findByEmail("missing@example.com").isEmpty());
        assertThrows(DuplicateEmailException.class,
                () -> repository.save(new User("Other", "ASHA@example.com")));
    }

    @Test
    void builderCreatesProfileWithRequiredAndOptionalFields() {
        var profile = new UserProfile.Builder("Asha", "asha@example.com")
                .phoneNumber(" 555-0100 ")
                .address("Chennai")
                .build();

        assertEquals("Asha", profile.name());
        assertEquals("asha@example.com", profile.email());
        assertEquals("555-0100", profile.phoneNumber());
        assertEquals("Chennai", profile.address());
        assertNull(new UserProfile.Builder("Asha", "asha@example.com").build().phoneNumber());
    }

    @Test
    void builderRejectsMissingRequiredInformation() {
        assertThrows(IllegalArgumentException.class, () -> new UserProfile.Builder(" ", "a@example.com"));
        assertThrows(IllegalArgumentException.class, () -> new UserProfile.Builder("Asha", null));
    }
}
