package com.hcl.assignment10.model;

public final class UserProfile {
    private final String name;
    private final String email;
    private final String phoneNumber;
    private final String address;

    private UserProfile(Builder builder) {
        this.name = builder.name;
        this.email = builder.email;
        this.phoneNumber = builder.phoneNumber;
        this.address = builder.address;
    }

    public String name() {
        return name;
    }

    public String email() {
        return email;
    }

    public String phoneNumber() {
        return phoneNumber;
    }

    public String address() {
        return address;
    }

    public static final class Builder {
        private final String name;
        private final String email;
        private String phoneNumber;
        private String address;

        public Builder(String name, String email) {
            this.name = requireText(name, "name");
            this.email = requireText(email, "email");
        }

        public Builder phoneNumber(String phoneNumber) {
            this.phoneNumber = optionalText(phoneNumber, "phoneNumber");
            return this;
        }

        public Builder address(String address) {
            this.address = optionalText(address, "address");
            return this;
        }

        public UserProfile build() {
            return new UserProfile(this);
        }

        private static String requireText(String value, String field) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(field + " is required");
            }
            return value.trim();
        }

        private static String optionalText(String value, String field) {
            if (value != null && value.isBlank()) {
                throw new IllegalArgumentException(field + " cannot be blank");
            }
            return value == null ? null : value.trim();
        }
    }
}
