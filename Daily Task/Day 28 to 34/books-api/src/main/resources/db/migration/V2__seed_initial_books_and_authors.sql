INSERT INTO authors (id, name, country) VALUES
                                            (1, 'Robert C. Martin', 'USA'),
                                            (2, 'Joshua Bloch', 'USA'),
                                            (3, 'Craig Walls', 'USA'),
                                            (4, 'Andrew Hunt', 'USA');

INSERT INTO books (id, author_id, isbn, title, author, category, available_copies) VALUES
                                                                                       (1, 1, '978-0132350884', 'Clean Code', 'Robert C. Martin', 'Software Engineering', 5),
                                                                                       (2, 1, '978-0134494166', 'Clean Architecture', 'Robert C. Martin', 'Software Architecture', 4),
                                                                                       (3, 2, '978-0134685991', 'Effective Java', 'Joshua Bloch', 'Java', 3),
                                                                                       (4, 3, '978-1617294945', 'Spring in Action', 'Craig Walls', 'Spring Boot', 4),
                                                                                       (5, 4, '978-0201616224', 'The Pragmatic Programmer', 'Andrew Hunt', 'Software Engineering', 0);