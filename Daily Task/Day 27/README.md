# Day 27 – REST API Design Principles

## 1. Objective

The objective of this task is to understand REST API design principles by designing APIs for a School Library Management System.

The task focuses on:
- Identifying API resources.
- Designing RESTful URLs.
- Selecting appropriate HTTP methods.
- Understanding HTTP status codes.
- Identifying and correcting poorly designed API endpoints.

**Deliverable:** API Design Documentation

## 2. Project Scenario

Design a REST API for a School Library Management System.

The system should support the following operations:

- View all books.
- View book details.
- Add new books.
- Update book information.
- Delete books.
- View students.
- Borrow books.
- Return books.
- View borrowing history.

## 3. Technologies and Concepts

- REST API
- HTTP Methods
- HTTP Status Codes
- Resource-based URL Naming
- API Design Principles
- JSON

## 4. REST API Design Principles

1. Use nouns instead of verbs in endpoint URLs.
2. Use plural resource names such as `/books` and `/students`.
3. Use HTTP methods to identify operations.
4. Use resource IDs to access individual records.
5. Use lowercase letters in URLs.
6. Use hyphens to separate multiple words when necessary.
7. Use query parameters for filtering and searching.
8. Return appropriate HTTP status codes.

## 5. Base URL

```text
http://localhost:8080/api
```

## 6. Example API Requests

Get all books:

```http
GET /api/books
```

Get a particular book:

```http
GET /api/books/101
```

Add a new book:

```http
POST /api/books
```

Delete a book:

```http
DELETE /api/books/101
```

## 7. Learning Outcomes

After completing this task, I understood:

- How REST APIs are designed.
- How to identify resources and create endpoints.
- The difference between GET, POST, PUT, PATCH, and DELETE.
- How to select appropriate HTTP status codes.
- How to identify and correct badly designed endpoints.
- Why consistent URL naming conventions are important.

## 8. Conclusion

Successfully completed the REST API Design Review for a School Library Management System.

Designed resource-based endpoints, selected suitable HTTP methods and status codes, and reviewed 10 poorly designed endpoints with their corrected RESTful alternatives.

**Task Status:** Completed