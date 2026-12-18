package com.iams.infrastructure.jpa;

import com.iams.application.port.AssetCategoryRepository;
import com.iams.infrastructure.jpa.repository.SpringDataAssetCategoryRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Profile("mysql")
@Transactional(readOnly = true)
public class JpaAssetCategoryRepository implements AssetCategoryRepository {

    private final SpringDataAssetCategoryRepository repository;

    public JpaAssetCategoryRepository(
            SpringDataAssetCategoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<String> findCanonicalName(String categoryName) {
        if (categoryName == null) {
            return Optional.empty();
        }
        return repository.findByCategoryName(categoryName)
                .map(category -> category.getCategoryName());
    }

    @Override
    public List<String> findAllCanonicalNames() {
        return repository.findAll().stream()
                .map(category -> category.getCategoryName())
                .toList();
    }
}
