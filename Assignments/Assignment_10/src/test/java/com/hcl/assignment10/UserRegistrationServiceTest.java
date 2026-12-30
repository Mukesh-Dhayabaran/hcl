package com.hcl.assignment10;

import com.hcl.assignment10.model.User;
import com.hcl.assignment10.notification.EmailSender;
import com.hcl.assignment10.registration.UserRegistrationService;
import com.hcl.assignment10.repository.DuplicateEmailException;
import com.hcl.assignment10.repository.InMemoryUserRepository;
import com.hcl.assignment10.repository.UserRepository;
import com.hcl.assignment10.validation.DefaultUserValidator;
import com.hcl.assignment10.validation.InvalidUserException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserRegistrationServiceTest {
    private static final User VALID_USER = new User("Asha", "asha@example.com");

    @Test
    void validRegistrationPersistsThenNotifies() {
        List<String> events = new ArrayList<>();
        InMemoryUserRepository storage = new InMemoryUserRepository();
        UserRepository repository = new UserRepository() {
            @Override
            public void save(User user) {
                storage.save(user);
                events.add("saved");
            }

            @Override
            public java.util.Optional<User> findByEmail(String email) {
                return storage.findByEmail(email);
            }
        };
        EmailSender sender = user -> events.add("emailed");
        var service = new UserRegistrationService(new DefaultUserValidator(), repository, sender);

        assertEquals(VALID_USER, service.register(VALID_USER));
        assertEquals(List.of("saved", "emailed"), events);
        assertEquals(VALID_USER, repository.findByEmail(VALID_USER.email()).orElseThrow());
    }

    @Test
    void invalidUserIsRejectedAndDoesNotNotify() {
        List<User> notifications = new ArrayList<>();
        var service = new UserRegistrationService(
                new DefaultUserValidator(), new InMemoryUserRepository(), notifications::add);

        assertThrows(InvalidUserException.class,
                () -> service.register(new User(" ", "not-an-email")));
        assertTrue(notifications.isEmpty());
    }

    @Test
    void duplicateEmailIsRejectedWithoutSecondNotification() {
        var repository = new InMemoryUserRepository();
        List<User> notifications = new ArrayList<>();
        var service = new UserRegistrationService(new DefaultUserValidator(), repository, notifications::add);
        service.register(VALID_USER);

        assertThrows(DuplicateEmailException.class,
                () -> service.register(new User("Asha Two", "ASHA@example.com")));
        assertEquals(1, notifications.size());
    }

    @Test
    void repositoryIsInvokedOnlyAfterValidation() {
        List<User> saved = new ArrayList<>();
        UserRepository repository = new UserRepository() {
            @Override
            public void save(User user) {
                saved.add(user);
            }

            @Override
            public java.util.Optional<User> findByEmail(String email) {
                return java.util.Optional.empty();
            }
        };
        var service = new UserRegistrationService(new DefaultUserValidator(), repository, user -> { });

        assertThrows(InvalidUserException.class, () -> service.register(null));
        assertTrue(saved.isEmpty());
        service.register(VALID_USER);
        assertEquals(List.of(VALID_USER), saved);
    }
}
