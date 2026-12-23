package com.example.booksapi.service;

import com.example.booksapi.entity.AuthorEntity;
import com.example.booksapi.exception.AuthorNotFoundException;
import com.example.booksapi.model.AuthorRequest;
import com.example.booksapi.repository.AuthorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private AuthorService authorService;

    @Test
    void createTrimsAuthorFieldsBeforePersistence() {
        when(authorRepository.save(any(AuthorEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authorService.create(new AuthorRequest("  Ursula  ", " USA "));

        ArgumentCaptor<AuthorEntity> captor = ArgumentCaptor.forClass(AuthorEntity.class);
        verify(authorRepository).save(captor.capture());
        assertEquals("Ursula", captor.getValue().getName());
        assertEquals("USA", captor.getValue().getCountry());
    }

    @Test
    void paginationAppliesRequestedSortAndDeterministicIdTieBreaker() {
        when(authorRepository.findAll(any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(new AuthorEntity("Ursula", "USA")),
                        invocation.getArgument(0), 1));

        authorService.getAuthors(0, 10, "name", "DESC");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(authorRepository).findAll(captor.capture());
        assertEquals("DESC", captor.getValue().getSort().getOrderFor("name").getDirection().name());
        assertEquals("ASC", captor.getValue().getSort().getOrderFor("id").getDirection().name());
    }

    @Test
    void rejectsUnsupportedSortField() {
        assertThrows(IllegalArgumentException.class, () -> authorService.getAuthors(0, 10, "books", "ASC"));
    }

    @Test
    void updateAndDeleteMissingAuthorsReturnNotFound() {
        when(authorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(AuthorNotFoundException.class,
                () -> authorService.update(99L, new AuthorRequest("Missing", "Nowhere")));
        assertThrows(AuthorNotFoundException.class, () -> authorService.delete(99L));
    }
}
