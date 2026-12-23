# Campus Equipment Lending

Spring Boot Labs 02 and 03. A REST API for campus lending desks (profiles) and the physical equipment units each desk manages (listings). One desk owns many listings, and every listing belongs to one existing desk. Lab 03 adds full request validation, pagination and one JSON format for every error.

**Stack:** Java 17+, Spring Boot 4.1.2 (Web MVC, Data JPA, Validation), PostgreSQL, Maven wrapper.

## Setup

1. Create the database user and database once, for example in `psql`:

   ```sql
   CREATE USER campus_lending WITH PASSWORD 'choose-a-password';
   CREATE DATABASE campus_equipment_lending OWNER campus_lending;
   ```

2. Set the password as an environment variable. It is never stored in the repository.

   ```powershell
   $env:DB_PASSWORD="choose-a-password"
   ```

3. Start the application on http://localhost:8080. Hibernate creates the tables.

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

On macOS or Linux use `export DB_PASSWORD=...` and `./mvnw spring-boot:run`.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/campus_equipment_lending` |
| `DB_USERNAME` | `campus_lending` |
| `DB_PASSWORD` | empty |
| `SERVER_PORT` | `8080` |

## Structure

`controller` (HTTP only) -> `service` (rules, DTO mapping, transactions) -> `repository` (Spring Data JPA) -> `entity`. Request and response DTOs are in `dto`. Entities never leave the service layer. `exception` holds the custom exceptions and `GlobalExceptionHandler`.

`EquipmentItem.owner` is a `@ManyToOne` to `LendingDeskProfile`, stored as the `owner_id` foreign key. Tags are `@ElementCollection` tables.

## Endpoints

| Operation | Profiles `/api/profiles` | Listings `/api/listings` |
|---|---|---|
| Create (201) | `POST /api/profiles` | `POST /api/listings` |
| List | `GET /api/profiles` | `GET /api/listings` |
| Get by ID | `GET /api/profiles/{id}` | `GET /api/listings/{id}` |
| Replace | `PUT /api/profiles/{id}` | `PUT /api/listings/{id}` |
| Partial update | `PATCH /api/profiles/{id}` | `PATCH /api/listings/{id}` |
| Search by tag | `GET /api/profiles/search?tag=media` | `GET /api/listings/search?tag=camera` |
| Listings of one desk | | `GET /api/listings/by-owner/{ownerId}` |

The five collection routes (list, search and by-owner) accept `page` (default 0, minimum 0) and `size` (default 10, 1 to 100).

| Status | When |
|---|---|
| 200 / 201 | Successful read or update / successful create |
| 400 | Invalid or missing field, malformed JSON, invalid ID, `page`, `size` or `tag` |
| 404 | Unknown profile, listing or owner |
| 409 | Contact email already used by another profile |
| 405, 406, 415 | Unsupported method, response type or request type |
| 500 | Unexpected error. The cause is only in the server log |

### Examples

```http
POST /api/profiles
Content-Type: application/json

{
  "name": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "supportedCategories": ["media"]
}
```

Response `201`:

```json
{
  "id": 1,
  "name": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "supportedCategories": ["media"]
}
```

```http
POST /api/listings
Content-Type: application/json

{
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "equipmentCategories": ["camera"],
  "ownerId": 1
}
```

```http
PATCH /api/listings/1
Content-Type: application/json

{ "description": "Battery replaced" }
```

## Validation

Text is trimmed first, and the lengths apply to the trimmed value.

| Data | Rule |
|---|---|
| `name`, `assetName` | Required, 2 to 100 characters |
| `email` | Required, valid format, at most 254 characters |
| `equipmentSummary`, `description` | Required, 5 to 1000 characters |
| `supportedCategories`, `equipmentCategories` | Required array of 0 to 10 tags, each 1 to 40 characters |
| `ownerId`, path IDs | Positive whole number |
| `tag` query parameter | Required, 1 to 40 characters |

## Pagination

`GET /api/listings/search?tag=camera&page=0&size=2` returns:

```json
{
  "content": [
    {
      "id": 1,
      "assetName": "Camera CAM-014",
      "description": "Mirrorless camera kit with battery and bag",
      "equipmentCategories": ["camera"],
      "ownerId": 1
    }
  ],
  "page": 0,
  "size": 2,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

The database does the filtering, counting and paging, ordered by ID. A page after the last one is a 200 with empty `content` and the real totals. With no matches, `totalPages` is 0 and `first` and `last` are both true.

## Errors

Every error has the same four fields. `errors` maps a field or parameter to its message, and is `{}` for other errors.

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": { "email": "must be a well-formed email address" }
}
```

| Exception | Status |
|---|---|
| `LendingDeskProfileNotFoundException` (also for an unknown owner) | 404 |
| `EquipmentItemNotFoundException` | 404 |
| `DuplicateLendingDeskProfileEmailException` | 409 |
| `InvalidRequestException` | 400 |

## DTO decisions

| DTO | Fields |
|---|---|
| `LendingDeskProfileCreateRequest`, `LendingDeskProfileReplaceRequest` | `name`, `email`, `equipmentSummary`, `supportedCategories`, all required |
| `LendingDeskProfilePatchRequest` | the same fields, all optional |
| `LendingDeskProfileResponse` | `id` plus the fields above |
| `EquipmentItemCreateRequest`, `EquipmentItemReplaceRequest` | `assetName`, `description`, `equipmentCategories`, `ownerId`, all required |
| `EquipmentItemPatchRequest` | the same fields, all optional |
| `EquipmentItemResponse` | `id` plus the fields above |
| `LendingDeskProfilePageResponse`, `EquipmentItemPageResponse` | `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last` |
| `ErrorResponse` | `status`, `message`, `path`, `errors` |

- **IDs** are generated by the database. An `id` sent in a request body is ignored, and updates keep the stored ID.
- **Owner** is exposed only as `ownerId`, so responses cannot contain nested or recursive entities.
- **PUT** needs the full editable state. A missing field is a 400. A listing's `ownerId` is editable, so PUT and PATCH can move a unit to another existing desk.
- **PATCH** changes only the supplied fields, and `{}` changes nothing. An explicit `null` is a 400. `[]` clears the tags, and any other list replaces the old one. (In Lab 02 a `null` was ignored and `[]` was rejected.)
- **Contact emails** are trimmed and stored in lower case. The service checks for a duplicate first, and a unique constraint also protects against two simultaneous requests.
- **Tags** are trimmed, and duplicates that differ only by letter case are stored once. Search matches a complete tag in any letter case, so `cam` does not match `camera`. Responses list tags alphabetically.

## Verification

Automated: `.\mvnw.cmd test` runs 74 tests on in-memory H2, so it needs no PostgreSQL. Result: 74 passed. They cover the Lab 02 behaviour, every field rule with POST, PUT and PATCH, IDs and paging, all five paginated routes, and the error body. `UnexpectedErrorTests` simulates an unexpected exception to exercise `catchAll`.

Manual: run `postman/campus-equipment-lending.postman_collection.json` in order.

Checked against PostgreSQL 17.12 on 23 December 2026:

| Check | Result |
|---|---|
| Postman collection: 42 requests, 75 assertions | All passed |
| 12 simultaneous creates with the same email | 1 created, 11 conflicts |
| Tag search over 12 matches with `size=5` | 3 pages, in ID order, no repeats |
| Records after restarting the application | Identical |
| Request while the database is stopped | Safe 500, cause only in the server log |

## Out of scope

Loan requests, availability, staff decisions, pickups, returns and authentication are not part of these labs.
