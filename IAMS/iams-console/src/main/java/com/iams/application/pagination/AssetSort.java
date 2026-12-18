package com.iams.application.pagination;

public record AssetSort(Property property, Direction direction) {

    public enum Property {
        ID("id", false),
        ASSET_TAG("assetTag", true),
        NAME("name", true),
        CATEGORY("category", true),
        STATUS("status", false);

        private final String apiName;
        private final boolean ignoreCase;

        Property(String apiName, boolean ignoreCase) {
            this.apiName = apiName;
            this.ignoreCase = ignoreCase;
        }

        public String apiName() {
            return apiName;
        }

        public boolean ignoreCase() {
            return ignoreCase;
        }

        public static Property fromApiName(String apiName) {
            for (Property property : values()) {
                if (property.apiName.equals(apiName)) {
                    return property;
                }
            }
            throw new IllegalArgumentException("Unsupported asset sort property.");
        }
    }

    public enum Direction {
        ASC,
        DESC;

        public static Direction fromValue(String value) {
            return switch (value.toLowerCase(java.util.Locale.ROOT)) {
                case "asc" -> ASC;
                case "desc" -> DESC;
                default -> throw new IllegalArgumentException(
                        "Sort direction must be 'asc' or 'desc'."
                );
            };
        }
    }

    public AssetSort {
        if (property == null || direction == null) {
            throw new IllegalArgumentException(
                    "Sort property and direction are required."
            );
        }
    }
}
