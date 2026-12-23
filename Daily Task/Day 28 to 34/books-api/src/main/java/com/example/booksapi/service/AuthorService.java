package com.example.booksapi.service;

import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.exception.AuthorNotFoundException;
import com.example.booksapi.model.Author;
import com.example.booksapi.model.AuthorPageResponse;
import com.example.booksapi.model.AuthorRequest;
import com.example.booksapi.repository.AuthorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthorService {

    private final AuthorRepository authorRepository;

    public AuthorService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    public AuthorPageResponse getAuthors(int page, int size, String sortBy, String direction) {
        String property = switch (sortBy) {
            case "id", "name", "country" -> sortBy;
            default -> throw new IllegalArgumentException("Unsupported sortBy field: " + sortBy);
        };
        Sort sort = Sort.by(Sort.Direction.fromString(direction), property);
        if (!"id".equals(property)) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<AuthorEntity> results = authorRepository.findAll(pageable);
        return new AuthorPageResponse(
                results.getContent().stream().map(this::toAuthorDto).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isFirst(),
                results.isLast()
        );
    }

    public Author getAuthorById(Long authorId) {
        return authorRepository.findById(authorId)
                .map(this::toAuthorDto)
                .orElseThrow(() -> new AuthorNotFoundException(authorId));
    }

    @Transactional
    public Author create(AuthorRequest request) {
        AuthorEntity entity = new AuthorEntity(request.name().trim(), request.country().trim());
        return toAuthorDto(authorRepository.save(entity));
    }

    @Transactional
    public Author update(Long authorId, AuthorRequest request) {
        AuthorEntity entity = authorRepository.findById(authorId)
                .orElseThrow(() -> new AuthorNotFoundException(authorId));
        entity.setName(request.name().trim());
        entity.setCountry(request.country().trim());
        return toAuthorDto(authorRepository.save(entity));
    }

    @Transactional
    public void delete(Long authorId) {
        AuthorEntity entity = authorRepository.findById(authorId)
                .orElseThrow(() -> new AuthorNotFoundException(authorId));
        authorRepository.delete(entity);
    }

    private Author toAuthorDto(AuthorEntity entity) {
        return new Author(entity.getId(), entity.getName(), entity.getCountry());
    }
}
