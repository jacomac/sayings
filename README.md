# European Sayings

An Angular 21 frontend, Java 21 / Spring Boot REST API, and PostgreSQL 17 database.
This repository is self-contained: all modern application code, tests,
configuration, and converted seed data live here. The original PHP app and
MySQL dump remain separately in the sibling `sayings-legacy` folder and are
not needed to build or run this version.

## Run with Docker

Install Docker Desktop with Linux containers enabled.

```powershell
Set-Location C:\konrad\projects\sayings
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
# Before the first database start, choose a local password in .env.
docker compose up --build -d
```

Open http://localhost:8080. Angular and `/api` share the same origin through
Nginx. PostgreSQL is available locally on port 5433; the API is only exposed
through Nginx. Override `APP_PORT` or `POSTGRES_PORT` in `.env` if needed.
Image builds require access to Docker Hub, Maven Central, and npm.

For an already-initialized volume, keep the existing database password.
Changing `POSTGRES_PASSWORD` in `.env` alone does not change the PostgreSQL
role's password; update the role as well if rotating credentials.

```powershell
docker compose logs backend
docker compose stop
docker compose start
```

The named `sayings-data` volume preserves contributions across restarts and
container rebuilds. `docker compose down` retains the data; **do not use
`docker compose down -v` unless you intend to delete the database**.

Flyway runs the schema and seed migrations automatically when the backend starts.
It records completed migrations, so restarting does not reinsert the seed data.

## Local development

Requirements: Java 21, Maven, Node.js 24, and Docker.
First create `.env` as above and start only PostgreSQL:

```powershell
docker compose up -d postgres
```

In one terminal:

```powershell
$env:DB_PASSWORD = 'your-password-from-.env'
Set-Location backend
mvn spring-boot:run
```

In a second terminal:

```powershell
Set-Location frontend
npm ci
npm start
```

Open http://localhost:4200. The Angular development proxy sends `/api` requests
to the Java service on port 8080. `.env` is consumed by Docker Compose, not
automatically by Maven; the API also accepts `DB_URL` and `DB_USERNAME`.

If a corporate network requires a Maven proxy, configure Maven's user settings.
The backend Dockerfile also accepts an optional BuildKit secret named
`maven_settings`, mounted only during dependency resolution and compilation:

```powershell
docker build --secret "id=maven_settings,src=$HOME\.m2\settings.xml" -t sayings-backend .\backend
docker compose up -d --no-build
```

Build the frontend image first if using `--no-build`. Docker's standard
`HTTP_PROXY` / `HTTPS_PROXY` build arguments can be supplied for npm if necessary.
Proxy settings and credentials should never be committed or baked into images.

## Data migration

The original `db_dump.sql` (in `..\sayings-legacy\erstelldaten`) contains 13
languages and nine sayings. Its full seed data is converted into
`backend/src/main/resources/db/migration/V2__legacy_seed.sql` in this repository.
Neither the legacy folder, a MySQL server, nor a runtime import is needed.

- Existing language and saying IDs are preserved, including gaps in saying IDs.
  The PostgreSQL identity sequence resumes above ID 17.
- HTML entities such as `&auml;` are decoded to Unicode. Apostrophes are converted
  from MySQL backslash escaping to PostgreSQL SQL escaping. Text is rendered as
  escaped Angular interpolation, never executable HTML.
- `sayings.language_type` has a **foreign key to `language_types.id`**.
  Unknown languages are rejected by both the API and PostgreSQL.
- Language ID 0 (`Other`) preserves the legacy contribution/search option.
  `Finish` is corrected to `Finnish` without changing ID 12.
- Language counts are computed from actual sayings rather than importing the
  obsolete `number_of_entries` counters, which are all zero in the dump.
- The PHP code uses `cross_connections`, but the supplied dump has no such table
  or seed rows. The new table stores undirected pairs once in ascending ID order,
  with foreign keys to both sayings and a constraint preventing self-links.
  No relationship data is invented.
- Contributor email addresses are preserved in PostgreSQL, but never returned in
  public API responses. Meaning remains optional for imported entries that lack it;
  new contributions must supply an explanation.
- Original text is unique case-insensitively. Contributions and their optional
  relation are saved in one transaction.

Migrations are versioned and intended for a fresh PostgreSQL database. If a newer
MySQL export exists, convert it in a new migration rather than replacing an
already-applied Flyway migration. Keep a backup of that export.

## Features

- Latest five contributions on the home page.
- Case-insensitive keyword search in original text and English translations,
  language filtering (including Other), alphabetical browsing, and pagination.
- Detail pages showing the original language, translation, explanation, and
  related sayings.
- Contributions with a private optional email and an optional existing saying ID.
  English entries automatically use the original text as their translation.
- Connect two existing sayings from a detail page. Connections appear on both
  pages and repeated connections are idempotent.
- Loading, empty, validation, and server-error states; URL-backed search filters.
- All Angular components use the `sayings` selector prefix and separate
  TypeScript, HTML, and SCSS files in the same component folder.

This is a local/community application, not a hardened public submission service.
The old PHP CAPTCHA, notification email, SOAP endpoint, and obsolete browser
toolbar integration are not carried forward. Before exposing anonymous writes
to the Internet, add suitable bot protection, rate limiting, moderation, TLS,
and a contributor-data retention policy.

## REST API

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/languages` | Language IDs, names, and current entry counts |
| GET | `/api/sayings?q=&languageId=2&page=0&size=10&sort=alphabetical` | Search/browse |
| GET | `/api/sayings?size=5&sort=latest` | Latest entries |
| GET | `/api/sayings/{id}` | Saying and related sayings |
| POST | `/api/sayings` | Create a saying, optionally with a relation |
| PUT | `/api/sayings/{id}/relations/{relatedId}` | Connect existing sayings |

Search returns `{ items, totalElements, page, size, totalPages }`, with zero-based
pages, page sizes 1–100, and `alphabetical` or `latest` sorting. Search wildcard
characters are treated literally. Details return `{ saying, relatedSayings }`.
Each saying includes `id`, `originalText`, `translatedText`, `language`, and
`meaning`; no contributor email field is exposed.

Example contribution:

```json
{
  "originalText": "Every cloud has a silver lining.",
  "translatedText": null,
  "languageId": 1,
  "meaning": "Even difficult situations can have a positive aspect.",
  "email": null,
  "relatedSayingId": 1
}
```

Original text: 11–499 characters (11–255 for English). Non-English translation:
11–255 characters. Meaning: 21–64999 characters. Optional email: valid address,
at most 244 characters. Fields are trimmed before validation.

POST returns `201 Created` with a `Location` header and the new detail response.
PUT returns `204 No Content`. Invalid input returns `400`, missing sayings `404`,
and duplicate sayings `409`, with Problem Detail JSON.

## Validation

```powershell
Set-Location backend
mvn test
# Integration tests start a disposable PostgreSQL container; Docker must be running.
```

```powershell
Set-Location frontend
npm ci
npm test
npm run typecheck
npm run build
```
