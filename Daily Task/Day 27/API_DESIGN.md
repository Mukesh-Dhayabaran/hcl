# School Library – REST API Design

## 1. Overview

This document describes the REST API design for a School Library Management System.

The API allows students and librarians to manage books, students, and borrowing records.

## 2. Base URL

```text
http://localhost:8080/api
```

## 3. API Resources

The main resources are:

| Resource   | Description                              |
|------------|------------------------------------------|
| Books      | Stores library book information          |
| Students   | Stores student information               |
| Borrowings | Stores book borrowing and return records |

## 4. API Design Table

| No. | Operation                    | HTTP Method | Endpoint                    | Success Status |
|----:|------------------------------|-------------|-----------------------------|---------------:|
|   1 | Get all books                | GET         | `/books`                    |            200 |
|   2 | Get book by ID               | GET         | `/books/{id}`               |            200 |
|   3 | Add a book                   | POST        | `/books`                    |            201 |
|   4 | Update complete book details | PUT         | `/books/{id}`               |            200 |
|   5 | Update book availability     | PATCH       | `/books/{id}/availability`  |            200 |
|   6 | Delete a book                | DELETE      | `/books/{id}`               |            204 |
|   7 | Get all students             | GET         | `/students`                 |            200 |
|   8 | Get student by ID            | GET         | `/students/{id}`            |            200 |
|   9 | Register a student           | POST        | `/students`                 |            201 |
|  10 | Update student details       | PUT         | `/students/{id}`            |            200 |
|  11 | Borrow a book                | POST        | `/borrowings`               |            201 |
|  12 | Return a borrowed book       | PATCH       | `/borrowings/{id}/return`   |            200 |
|  13 | Get borrowing history        | GET         | `/students/{id}/borrowings` |            200 |
|  14 | Get all borrowing records    | GET         | `/borrowings`               |            200 |

## 5. Sample API Requests

### 5.1 Get All Books

**Request**

```http
GET /api/books
```

**Success Response – 200 OK**

```json
[
  {
    "id": 101,
    "title": "Java Programming",
    "author": "James Gosling",
    "availableCopies": 5
  },
  {
    "id": 102,
    "title": "Database Management",
    "author": "Abraham Silberschatz",
    "availableCopies": 3
  }
]
```

### 5.2 Get Book by ID

**Request**

```http
GET /api/books/101
```

**Success Response – 200 OK**

```json
{
  "id": 101,
  "title": "Java Programming",
  "author": "James Gosling",
  "availableCopies": 5
}
```

### 5.3 Add a New Book

**Request**

```http
POST /api/books
Content-Type: application/json
```

**Request Body**

```json
{
  "title": "Spring Boot",
  "author": "Craig Walls",
  "availableCopies": 4
}
```

**Success Response – 201 Created**

```json
{
  "id": 103,
  "title": "Spring Boot",
  "author": "Craig Walls",
  "availableCopies": 4
}
```

### 5.4 Update Book Details

**Request**

```http
PUT /api/books/101
Content-Type: application/json
```

**Request Body**

```json
{
  "title": "Advanced Java",
  "author": "James Gosling",
  "availableCopies": 6
}
```

**Success Response – 200 OK**

```json
{
  "id": 101,
  "title": "Advanced Java",
  "author": "James Gosling",
  "availableCopies": 6
}
```

### 5.5 Delete a Book

**Request**

```http
DELETE /api/books/101
```

**Success Response – 204 No Content**

No response body is returned.

### 5.6 Borrow a Book

**Request**

```http
POST /api/borrowings
Content-Type: application/json
```

**Request Body**

```json
{
  "studentId": 1,
  "bookId": 101
}
```

**Success Response – 201 Created**

```json
{
  "id": 501,
  "studentId": 1,
  "bookId": 101,
  "status": "BORROWED"
}
```

### 5.7 Return a Borrowed Book

**Request**

```http
PATCH /api/borrowings/501/return
```

**Success Response – 200 OK**

```json
{
  "id": 501,
  "studentId": 1,
  "bookId": 101,
  "status": "RETURNED"
}
```

## 6. Filtering and Searching

Query parameters can be used to filter and search resources.

| Requirement      | Endpoint                |
|------------------|-------------------------|
| Search by author | `/books?author=James`   |
| Search by title  | `/books?title=Java`     |
| Available books  | `/books?available=true` |
| Pagination       | `/books?page=0&size=10` |

## 7. Design Rules Followed

- Used nouns instead of action verbs.
- Used plural resource names.
- Used HTTP methods for CRUD operations.
- Used resource IDs to identify individual records.
- Used query parameters for filtering.
- Used suitable success status codes.

**Note:** These endpoints represent the proposed API design. They are documentation examples, not implemented application routes.