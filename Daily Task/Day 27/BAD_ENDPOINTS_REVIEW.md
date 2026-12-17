# Review of 10 Badly Designed REST API Endpoints

## 1. Objective

The objective is to identify common REST API design mistakes and correct them using RESTful naming conventions and appropriate HTTP methods.

## 2. Endpoint Review

| No. | Bad Endpoint                       | Problem                                                     | Correct Endpoint              |
|----:|------------------------------------|-------------------------------------------------------------|-------------------------------|
|   1 | `GET /deleteBook?id=5`             | GET should not perform deletion                             | `DELETE /books/5`             |
|   2 | `GET /getAllBooks`                 | Unnecessary verb in URL                                     | `GET /books`                  |
|   3 | `POST /addNewBook`                 | Uses an action instead of a resource                        | `POST /books`                 |
|   4 | `GET /book?id=10`                  | Individual resource should use an ID path                   | `GET /books/10`               |
|   5 | `POST /updateBook?id=5`            | POST is not the appropriate choice for complete replacement | `PUT /books/5`                |
|   6 | `GET /getStudentDetails?id=2`      | Unnecessary action name                                     | `GET /students/2`             |
|   7 | `GET /borrowBook?student=1&book=5` | GET should not create borrowing records                     | `POST /borrowings`            |
|   8 | `POST /returnBook?id=10`           | Action-style URL and unsuitable method                      | `PATCH /borrowings/10/return` |
|   9 | `GET /books/5/delete`              | Operation is placed in URL instead of HTTP method           | `DELETE /books/5`             |
|  10 | `GET /books/5/update`              | GET should not update resource data                         | `PUT /books/5`                |

## 3. Explanation of Corrections

### Mistake 1: Using GET for deletion

Bad:

```http
GET /deleteBook?id=5
```

Correct:

```http
DELETE /books/5
```

Reason: GET is intended for retrieving data. DELETE represents resource deletion.

### Mistake 2: Using verbs in URLs

Bad:

```http
GET /getAllBooks
```

Correct:

```http
GET /books
```

Reason: The HTTP method already explains the operation. The URL should identify the resource.

### Mistake 3: Using action names for creation

Bad:

```http
POST /addNewBook
```

Correct:

```http
POST /books
```

Reason: POST to the books collection creates a new book.

### Mistake 4: Using query parameters for individual resources

Bad:

```http
GET /book?id=10
```

Correct:

```http
GET /books/10
```

Reason: A resource ID in the URL path clearly identifies an individual book.

### Mistake 5: Using POST for complete updates

Bad:

```http
POST /updateBook?id=5
```

Correct:

```http
PUT /books/5
```

Reason: PUT is used to replace the representation of a resource.

### Mistake 6: Using unnecessary action names

Bad:

```http
GET /getStudentDetails?id=2
```

Correct:

```http
GET /students/2
```

Reason: Use the resource name and its identifier.

### Mistake 7: Using GET to borrow a book

Bad:

```http
GET /borrowBook?student=1&book=5
```

Correct:

```http
POST /borrowings
```

Reason: Borrowing creates a new borrowing record and changes application state.

### Mistake 8: Using an action-style return endpoint

Bad:

```http
POST /returnBook?id=10
```

Correct:

```http
PATCH /borrowings/10/return
```

Reason: PATCH can represent a partial state change to an existing borrowing record.

### Mistake 9: Putting delete in the URL

Bad:

```http
GET /books/5/delete
```

Correct:

```http
DELETE /books/5
```

Reason: The HTTP method should represent deletion.

### Mistake 10: Using GET to update

Bad:

```http
GET /books/5/update
```

Correct:

```http
PUT /books/5
```

Reason: GET should retrieve data without changing server state. PUT performs a complete resource update.

## 4. Common Mistakes to Avoid

1. Avoid verbs such as `get`, `add`, `delete`, and `update` in resource URLs.
2. Never use GET for operations that change server data.
3. Use plural nouns for collections.
4. Use resource IDs to identify individual records.
5. Select HTTP methods according to the operation.

## 5. Conclusion

Reviewed 10 poorly designed API endpoints and corrected them using REST API naming conventions and appropriate HTTP methods.

This exercise helped understand how to design consistent, readable, and maintainable REST APIs.