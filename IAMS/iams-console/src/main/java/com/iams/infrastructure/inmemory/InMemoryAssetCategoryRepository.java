package com.iams.infrastructure.inmemory;

import com.iams.application.port.AssetCategoryRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@Profile("in-memory")
public class InMemoryAssetCategoryRepository implements AssetCategoryRepository {

    private final List<String> categoryNames = List.of(
            "Laptop",
            "Desktop",
            "Monitor",
            "Keyboard",
            "Mouse",
            "Printer",
            "Scanner",
            "Docking Station",
            "Mobile Phone",
            "Tablet",
            "Server",
            "Network Switch",
            "Router",
            "Firewall",
            "Projector",
            "Webcam",
            "Headset",
            "UPS",
            "External Storage",
            "Access Point",
            "Conference System",
            "Barcode Scanner",
            "Smart Card Reader",
            "Label Printer",
            "Thin Client",
            "Peripheral"
    );

    private final Map<String, String> canonicalNames = categoryNames.stream()
            .collect(Collectors.toUnmodifiableMap(
                    name -> name.toLowerCase(Locale.ROOT),
                    Function.identity()
            ));

    @Override
    public Optional<String> findCanonicalName(String categoryName) {
        if (categoryName == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(
                canonicalNames.get(categoryName.toLowerCase(Locale.ROOT))
        );
    }

    @Override
    public List<String> findAllCanonicalNames() {
        return categoryNames;
    }
}
