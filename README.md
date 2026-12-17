# Classifieds listings API — TP1

REST micro-service for classified ads: sellers register, publish listings,
and manage their own; visitors browse active listings. Spring Boot 4.1.1,
Java 27, PostgreSQL 16, Liquibase.

The statement is in [`exercise.md`](exercise.md), the copy-pasteable checks in
[`docs/verification.md`](docs/verification.md).

## Status

| Step | | Bruno folder |
|---|---|---|
| 1 · Accounts | done | 12/12 |
| 2a-2e · Create, read, update, delete, search | done | 9/9 · 6/6 · 8/8 · 4/4 · 11/11 |
| 3 · Access rules | done | 32/32 |
| 5 · V2 columns | done | 4/4 |
| 6a · Versioning | done | 15/15 |
| 6b · V2 contract | done | 18/18 |
| 8 · Metrics | done | 8/8 |
| 4 · JSON + XML (bonus) | not done | — |
| 7 · Geolocation (bonus) | not done | — |
| 9 · Distance search (bonus) | not done | — |

`mvn clean verify` is green.

---

## TP IA — MCP server

The API is also an MCP server (revision 2026-07-28, Spring AI 2.1,
`protocol: MODERN`) on `POST http://localhost:8080/mcp`, same port, same
HTTP Basic auth. Code: package `com.app.listings.ai.tools`.

| Tool | Arguments | Does |
|---|---|---|
| `get_listing` | `id` | one listing, same body as `GET /listings/{id}` |
| `list_listings` | `category`, `maxPrice` (both optional) | up to 100 listings, same rules as `GET /listings` |
| `change_listing_price` | `id`, `newPrice` | changes the price of one of the caller's listings |

The tools call `ListingService`, never the repository: hidden listings,
ownership and validation are the TP1 rules. Failures come back as tool errors
(`isError: true`) whose text starts with the status:

```
OK new price 320.00 for listing 1      alice, her listing
403 You do not own listing 1           bob, alice's listing
404 Listing 99999 not found            unknown id
422 newPrice must be greater than 0    newPrice <= 0
```

| Bruno folder (`middleware-ia-tp/bruno`) | |
|---|---|
| Step 1 - MCP server | 6/6 |
| Step 2 - Read tools | 15/15 (with setup) |
| Step 4 - Write tool and ownership | 11/11 |
| Step 5-6 (bonus, Gemini) | not done |

### Client transcript (Antigravity)

Antigravity (app, Gemini model), with the server of
`middleware-ia-tp/client/mcp-client.json`: `http://localhost:8080/mcp`, Basic
auth as `alice@test.org`. The agent runs in an empty folder, so the only way
it has to reach the data is our tools.

**Read** — *"what do you have in sports under 500?"*. The agent picks
`list_listings` by itself and fills `{"category": "SPORTS", "maxPrice": 500}`;
Antigravity asks before calling the MCP tool:

![read: the tool call](docs/img/read-tool-call.png)

The answer is built from the tool result: 22 listings, listing 1 at 330.00.

![read: the answer](docs/img/read-answer.png)

![read: the listings](docs/img/read-answer-table.png)

The REST API gives the same thing: `GET /listings?category=SPORTS&maxPrice=500`
returns `totalElements: 22`, with the same 22 ids.

**Same listing from the REST API**, `GET /listings/1`, before the write:

![GET /listings/1 before](docs/img/get-before.png)

**Write** — *"change the price of my listing 1 to 320"*. The agent calls
`change_listing_price` as alice, the owner, then reads the listing back with
`get_listing` to check the new price:

![write: the tool call and the answer](docs/img/write.png)

`GET /listings/1` after the write: the new price is in the database.

![GET /listings/1 after](docs/img/get-after.png)

### Decision log

- **Basic auth on `/mcp`** — a tool acts on behalf of a seller. The route stays under TP1's `anyRequest().authenticated()`, so the Basic credential the client sends is the identity the write tool checks ownership against. An open route would let any AI client change any price.
- **Spring AI ≠ the Gemini call** — they go in opposite directions. Spring AI's MCP server lets an AI call *our* code (we expose tools); the Gemini SDK (bonus) is *our* code calling an AI. Two independent libraries.
- **Status-prefixed tool errors** — a failed tool call is still an HTTP 200 JSON-RPC response; the model only reads the text. The tool puts `404` / `403` / `422` first (`AiErrorMapper` for the two TP1 exceptions, the tool itself for a bad price) so the model can tell "does not exist" from "not yours" from "bad input", and say it to the user. The rule stays in the service; the mapper only changes the wording.
- **Read tools return the V1 DTO** — same fields as the REST `GET`, nothing private. `@JsonInclude(NON_NULL)` on it because Spring AI serializes with its own mapper, which ignores `spring.jackson.default-property-inclusion`.
- **The write tool reuses `ListingService.update`** — it sends back the current title, description and category with the new price, so the 404 (visibility) and 403 (owner) checks are exactly the REST ones.
- **Gemini key in the environment only** — a key in the code, `application.yml` or the git history is public for good once pushed. The compose would pass a reference, `${GEMINI_API_KEY:-}`, never the value. (Bonus not done: no key is used.)

---

## Run

```bash
docker compose up -d --build         # API on :8080, PostgreSQL on :5435, Adminer on :8082
docker compose ps                    # wait for "healthy"
curl -fsS http://localhost:8080/actuator/health
```

Then, in Bruno (collection `bruno/`, environment `local`), run
`Setup - accounts` once: it creates `alice@test.org` and `bob@test.org`
(password `secret123`), used in the examples below.

- After a Java change: `docker compose up -d --build listings-api`.
- Logs: `docker compose logs -f listings-api`.
- Stop: `docker compose down`. Wipe the database: `docker compose down -v`.

To run from the IDE instead (JDK 27 + Maven 3.9+):
`docker compose up -d listings-postgres` then `mvn spring-boot:run`.

---

## Endpoints

Authentication is HTTP Basic (email + password), no session. Errors are
problem details (`application/problem+json`).

| Method | Path | Auth | Success | Errors |
|---|---|---|---|---|
| POST | `/auth/register` | public | 201 | 409, 422 |
| GET | `/auth/me` | Basic | 200 | 401 |
| POST | `/listings` | Basic | 201 + `Location` | 400, 401, 422 |
| GET | `/listings` | public | 200, one page | 400 |
| GET | `/listings/{id}` | public | 200 | 400, 404 |
| PUT | `/listings/{id}` | Basic, owner | 200 | 400, 401, 403, 404, 422 |
| DELETE | `/listings/{id}` | Basic, owner | 204 | 401, 403, 404 |

Categories: `ELECTRONICS`, `FURNITURE`, `CLOTHING`, `BOOKS`, `VEHICLES`,
`SPORTS`, `HOUSEHOLD`, `GARDEN`, `OTHER`.

### Register

```bash
curl -X POST http://localhost:8080/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"carol@test.org","username":"Carol","password":"secret123"}'
```
```json
{"email":"carol@test.org","id":6,"registrationDate":"2026-12-16T23:52:14.933323Z","role":"SELLER","username":"Carol"}
```

### Current account

```bash
curl -u alice@test.org:secret123 http://localhost:8080/auth/me
```
```json
{"email":"alice@test.org","id":1,"registrationDate":"2026-12-16T23:45:43.869262Z","role":"SELLER","username":"alice"}
```

### Create a listing

```bash
curl -i -u alice@test.org:secret123 -X POST http://localhost:8080/listings \
  -H 'Content-Type: application/json' \
  -d '{"title":"Road bike","description":"Good condition","price":350,"category":"SPORTS"}'
```
```
HTTP/1.1 201
Location: http://localhost:8080/listings/23

{"category":"SPORTS","creationDate":"2026-12-16T23:52:25.246543Z","description":"Good condition","id":23,"price":350,"title":"Road bike"}
```

Optional field `active` (`false` hides the listing).

### Read a listing

```bash
curl http://localhost:8080/listings/23
```
```json
{"category":"SPORTS","creationDate":"2026-12-16T23:52:25.246543Z","description":"Good condition","id":23,"price":350.00,"title":"Road bike"}
```

### Search

`category` and `maxPrice` (inclusive) are optional and combine; `page` and
`size` page the result (default size 20).

```bash
curl 'http://localhost:8080/listings?category=SPORTS&maxPrice=400&page=0&size=2'
```
```json
{"content":[{"category":"SPORTS","creationDate":"2026-12-16T23:45:49.043055Z","description":"road bike","id":1,"price":350.00,"title":"Bike"},
            {"category":"SPORTS","creationDate":"2026-12-16T23:46:00.150157Z","id":5,"price":120.00,"title":"Skateboard"}],
 "page":{"size":2,"number":0,"totalElements":12,"totalPages":6}}
```

### Update

`PUT` replaces `title`, `description`, `price`, `category`. `active` is
changed only when sent.

```bash
curl -u alice@test.org:secret123 -X PUT http://localhost:8080/listings/23 \
  -H 'Content-Type: application/json' \
  -d '{"title":"Road bike","price":340,"category":"SPORTS"}'
```
```json
{"category":"SPORTS","creationDate":"2026-12-16T23:52:25.246543Z","id":23,"price":340,"title":"Road bike"}
```

### Delete

```bash
curl -i -u alice@test.org:secret123 -X DELETE http://localhost:8080/listings/23
# HTTP/1.1 204
```

### Errors

```bash
# someone else's listing -> 403
curl -u bob@test.org:secret123 -X DELETE http://localhost:8080/listings/23
```
```json
{"detail":"You do not own listing 23","instance":"/listings/23","status":403,"title":"Forbidden"}
```
```bash
# invalid fields -> 422, one entry per field
curl -u alice@test.org:secret123 -X POST http://localhost:8080/listings \
  -H 'Content-Type: application/json' -d '{"title":"","price":0}'
```
```json
{"detail":"Invalid request content","instance":"/listings","status":422,"title":"Unprocessable Content",
 "fields":{"category":"category is required","price":"price must be greater than zero","title":"title is required"}}
```

Unknown id → 404, non-numeric id or unknown category → 400.

### Who sees what

| Caller | list | read active | read hidden | create | update / delete own | update / delete other's |
|---|---|---|---|---|---|---|
| anonymous | 200 | 200 | 404 | 401 | — | 401 |
| seller, not owner | 200 | 200 | 404 | 201 | — | 403 (404 if hidden) |
| seller, owner | 200 | 200 | 200 | 201 | 200 / 204 | — |

Hidden listings (`active = false`) are left out of the list, except for their
owner.

---

## Versioning

The version is chosen with the query parameter `version`:

| Request | Version |
|---|---|
| no parameter, `?version=1`, `V1`, `v1` | V1 |
| `?version=2`, `V2`, `v2` | V2 |
| `?version=V99` | 400 with `"availableVersions":["V1","V2"]` |

V1 is deprecated. Every V1 response carries:

```
Deprecation: @1767225600
Sunset: Fri, 1 Jan 2027 00:00:00 GMT
```

V2 adds fields. `negotiable` is public; `active` and the address are shown to
the owner only:

| Field | V1 | V2, anonymous / other | V2, owner |
|---|:-:|:-:|:-:|
| `id`, `title`, `description`, `price`, `category`, `creationDate` | ✓ | ✓ | ✓ |
| `negotiable` | | ✓ | ✓ |
| `active`, `streetAddress`, `city`, `postalCode`, `country`, `latitude`, `longitude` | | | ✓ |

```bash
curl -u alice@test.org:secret123 -X PUT 'http://localhost:8080/listings/23?version=2' \
  -H 'Content-Type: application/json' \
  -d '{"title":"Road bike","price":340,"category":"SPORTS","negotiable":true,"streetAddress":"10 Rue de Rivoli","city":"Paris","postalCode":"75004","country":"France"}'
```
```json
{"active":true,"category":"SPORTS","city":"Paris","country":"France","creationDate":"2026-12-16T23:52:25.246543Z","id":23,
 "negotiable":true,"postalCode":"75004","price":340,"streetAddress":"10 Rue de Rivoli","title":"Road bike"}
```
```bash
curl 'http://localhost:8080/listings/23?version=V2'     # anonymous
```
```json
{"category":"SPORTS","creationDate":"2026-12-16T23:52:25.246543Z","id":23,"negotiable":true,"price":340.00,"title":"Road bike"}
```

A V1 `PUT` never touches the V2 columns. A V2 `PUT` updates the V2 fields it
sends and leaves the absent ones unchanged.

OpenAPI, one document per version:
<http://localhost:8080/v3/api-docs/listings-v1> ("Listings API V1") and
<http://localhost:8080/v3/api-docs/listings-v2> ("Listings API V2"), also in
Swagger UI (<http://localhost:8080/swagger-ui.html>, *Select a definition*).

---

## GPS enrichment

Not implemented (Step 7 is a bonus). `latitude` and `longitude` are stored as
sent in a V2 request.

---

## Metrics

The counter `listings.creations` counts successful creations (201, V1 or V2).
It is registered at startup, so it reads `0.0` before the first creation;
401, 400 and 422 do not count.

```bash
curl http://localhost:8080/actuator/metrics/listings.creations
```
```json
{"availableTags":[{"tag":"application","values":["listings"]}],"description":"Successful listing creations",
 "measurements":[{"statistic":"COUNT","value":22.0}],"name":"listings.creations"}
```

---

## Technical choices

- **Layers**: the controllers only translate HTTP; ownership, visibility and defaults are in `ListingServiceImpl`.
- **DTOs, not entities, in the JSON**: the client cannot set `id`, `owner` or `creationDate`, and V1 and V2 can differ.
- **Validation** by Jakarta annotations on the request DTO, `@Valid` on the controller: 422 before our code runs.
- **Domain exception** `ResourceNotFoundException` without HTTP in it; `GlobalExceptionHandler` maps it to 404, and `AccessDeniedException` to 403.
- **Security chain** decides who may call (public GET, `SELLER` for writes); the **service** decides who may touch a given listing, because only it has the owner.
- **404, not 403, on a hidden listing** of someone else: a non-owner does not learn it exists.
- **Stateless** sessions: Basic sends the credentials on every request, so no `JSESSIONID`.
- **One JPQL query** for the search, with `(:param is null or ...)` per optional filter and `active = true or owner = caller` for visibility; filtering and paging happen in SQL.
- **`VIA_DTO` page serialization**: stable `{content, page}` JSON shape.
- **`BigDecimal` / `NUMERIC(10,2)`** for prices; **enum stored by name** (`EnumType.STRING`), so reordering `Category` changes nothing.
- **`creationDate` truncated to microseconds**, the precision of PostgreSQL `TIMESTAMP`: the POST and GET bodies match.
- **Liquibase, additive only**: `v1.0.2-listing.yaml` (V1 columns, plus a foreign key `fk_listing_user` in its own changeSet), then `v1.1-v2-fields.yaml` (7 nullable V2 columns, so existing rows migrate).
- **Native API versioning** of Spring Framework 7 (query parameter, default 1, `StandardApiVersionDeprecationHandler`), one controller with each mapping declared for version 1 and 2.
- **V2 DTOs extend the V1 DTOs**; private fields are left `null` for non-owners and dropped by `non_null`.
- **OpenAPI groups** filtered on the `version` attribute of each mapping, since V1 and V2 share the same paths.
- **Counter** registered in the service constructor, incremented after `save`.

---

## Verification tools

- **Bruno** — open the folder `bruno/` (VS Code extension "Bruno" or the
  desktop app), select the environment `local`, run `Setup - accounts` once
  per fresh database, then the folder of a step. From a terminal:
  `cd bruno && npx @usebruno/cli run -r --env local`.
- **Adminer** —
  <http://localhost:8082/?pgsql=listings-postgres&username=listings&db=listings>,
  password `listings`.
- **Swagger UI** — <http://localhost:8080/swagger-ui.html>, *Authorize* with
  `alice@test.org` / `secret123`.
- **Applied changeSets** — <http://localhost:8080/actuator/liquibase>.

## Build & test

`mvn clean verify` compiles, runs `ListingsSmokeTest` (boots the full context,
needs the compose PostgreSQL), and packages the jar.

```bash
docker compose up -d listings-postgres
mvn clean verify
```

Without Java on the host:

```bash
docker compose up -d listings-postgres
docker run --rm --network middleware \
  -e DB_HOST=listings-postgres -e DB_PORT=5432 \
  -v "$PWD":/app -v listings-m2:/root/.m2 -w /app \
  maven:3-eclipse-temurin-27 mvn -B clean verify
```

## Dependencies added during the TP

None yet. Step 4 (bonus, XML) would add, in `<dependencies>`:

```xml
<dependency>
    <groupId>tools.jackson.dataformat</groupId>
    <artifactId>jackson-dataformat-xml</artifactId>
    <!-- version managed by the Spring Boot BOM -->
</dependency>
```

## Schema migrations

Managed by Liquibase (`ddl-auto: none`), applied in the order of
`db.changelog-master.yaml`:

| File | Content |
|---|---|
| `v1.0-init.yaml` | provided: `app_user.id`, `listing.id` |
| `v1.0.1-identity.yaml` | provided: identity columns of `app_user` |
| `v1.0.2-listing.yaml` | V1 columns of `listing`, foreign key to `app_user` |
| `v1.1-v2-fields.yaml` | V2 columns of `listing`, all nullable |

An applied changeSet is never edited: a fix goes in a new one.

## Project layout

```
src/main/java/com/app/listings
├── ListingsApplication.java
├── application/service/     ListingService(Impl), UserService(Impl)
├── config/                  SecurityConfig, ApiVersioningConfig, OpenApiConfig, OpenApiSecurityConfig
├── domain/
│   ├── Category, Role
│   ├── entity/              Listing, User
│   ├── exception/           ResourceNotFoundException, EmailAlreadyExistsException
│   └── repository/          ListingRepository, UserRepository
└── web/
    ├── advice/              GlobalExceptionHandler
    ├── controller/          AuthController, ListingController
    └── dto/                 Listing(V2)RequestDto, Listing(V2)ResponseDto, User*Dto
src/main/resources/db/changelog/   Liquibase changelogs
bruno/                             verification requests, one folder per step
```

This project is also the base of the TP2s: its `docker-compose.yml` creates the
shared `middleware` network.
