package com.example.springbootfundamentals.repository;

import org.springframework.stereotype.Repository;

@Repository
public class InMemoryGreetingRepository implements GreetingRepository {

    @Override
    public String defaultRecipient() {
        return "world";
    }
}
