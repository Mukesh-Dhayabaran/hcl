package org.example;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class SubscriptionLookupService {
    private final Map<String, Subscription> subscriptions;

    public SubscriptionLookupService(Collection<Subscription> subscriptions) {
        Map<String, Subscription> byId = new HashMap<>();
        for (Subscription subscription : subscriptions) {
            if (byId.putIfAbsent(subscription.id(), subscription) != null) {
                throw new IllegalArgumentException("Duplicate subscription ID: " + subscription.id());
            }
        }
        this.subscriptions = Map.copyOf(byId);
    }

    public Optional<Subscription> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(subscriptions.get(id));
    }
}
