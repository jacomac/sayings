# European Sayings

An Angular 21 frontend, Java 21 / Spring Boot REST API, and PostgreSQL 17 database.
This repository is self-contained: all modern application code, tests,
configuration, and converted seed data live here. The original PHP app and
MySQL dump remain separately in the sibling `sayings-legacy` folder and are
not needed to build or run this version.

## Run with Docker

Install Docker Engine with the Compose plugin (or Docker Desktop with Linux containers).
All command examples below use Bash.

```bash
cd /path/to/sayings
[ -f .env ] || cp .env.example .env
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

```bash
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

```bash
docker compose up -d postgres
```

In one terminal:

```bash
export DB_PASSWORD='your-password-from-.env'
cd backend
mvn spring-boot:run
```

In a second terminal:

```bash
cd frontend
npm ci
npm start
```

Open http://localhost:4200. The Angular development proxy sends `/api` requests
to the Java service on port 8080. `.env` is consumed by Docker Compose, not
automatically by Maven; the API also accepts `DB_URL` and `DB_USERNAME`.

### If Docker Hub times out

If Compose reports `context deadline exceeded` fetching image metadata, the
build stopped before Spring Boot started. Check Docker Desktop's proxy settings
and VPN/network access. Retry `docker pull eclipse-temurin:21-jre-alpine` to
test Docker Engine connectivity independently of the application.

With PostgreSQL's image and Maven dependencies already cached, run just
PostgreSQL in Docker and the API locally. From the repository root, with
`JAVA_HOME` pointing to JDK 21:

```bash
docker compose up -d --no-build --pull never --wait postgres
cd backend
read -rsp 'POSTGRES_PASSWORD from .env: ' DB_PASSWORD
echo
export DB_PASSWORD
mvn -o -DskipTests package && "$JAVA_HOME/bin/java" -Djava.awt.headless=true \
  -jar target/sayings-api-1.0.0.jar --server.address=127.0.0.1
```

Check http://127.0.0.1:8080/api/languages. Stop the local API with Ctrl+C
before starting the full Compose stack, since Nginx also uses port 8080.

If a corporate network requires a Maven proxy, configure Maven's user settings.
The backend Dockerfile also accepts an optional BuildKit secret named
`maven_settings`, mounted only during dependency resolution and compilation:

```bash
docker build --secret "id=maven_settings,src=$HOME/.m2/settings.xml" -t sayings-backend ./backend
docker compose up -d --no-build
```

Build the frontend image first if using `--no-build`. Docker's standard
`HTTP_PROXY` / `HTTPS_PROXY` build arguments can be supplied for npm if necessary.
Proxy settings and credentials should never be committed or baked into images.

## Data migration

The original `db_dump.sql` (in `../sayings-legacy/erstelldaten`) contains 13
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
  V2 does not invent legacy relationship data.
- Contributor email addresses are preserved in PostgreSQL, but never returned in
  public API responses. Meaning remains optional for imported entries that lack it;
  new contributions must supply an explanation.
- Original text is unique case-insensitively. Contributions and their optional
  relation are saved in one transaction.

### EU language and proverb expansion

`V3__eu_official_languages.sql` adds the twelve missing languages from the
[EU's 24 official languages](https://european-union.europa.eu/principles-countries-history/languages_en).
Existing language IDs, Norwegian, and Other are retained.

`V4__eu_proverbs_and_connections.sql` selects ten traditional proverbs or sayings
for each official language: 240 entries, with literal English glosses and
explanations. V4 brings the collection to 249 sayings including the nine original
entries. Regional wording can vary; the glosses and meaning groupings are
editorial, not claims of shared historical origins or word-for-word equivalence.

`V5__correct_legacy_catalan.sql` adds Catalan (ID 26) and corrects the language
of legacy sayings 7, `Ja has begut oli`, and 8, `N'hi ha per llogar cadires`.
The Catalan dictionary attests these expressions under
[oli](https://www.diccionari.cat/GDLC/oli) and
[cadira](https://www.diccionari.cat/GDLC/cadira).
Their text, IDs, contributor metadata, and connections are unchanged. Corrections
are guarded by the original ID, text, and Spanish assignment, so edited legacy
rows are not overwritten. The other original language assignments are retained;
`Cantamanyanas` remains Spanish, not Catalan. This migration does not silently
rewrite its spelling, translation, or meaning.

`V6__additional_multilingual_sayings.sql` adds twenty further entries for each
of the **26 named languages**: the 24 official EU languages plus Norwegian
(Bokmål wording) and Catalan. `Other` is excluded. This adds 520 entries and brings
a fresh database to 769 sayings at V6.
These include traditional proverbs and idiomatic sayings, with English glosses,
editorial explanations, and cross-language meaning links. Selected counterparts
from V4 connect the two expansions as well.

`V7__multilingual_idioms.sql` adds **50 more sayings and idioms per named
language** (1,300 in total). A fresh database now has **2,069 sayings**:
80 curated entries per official EU language, 70 each for Norwegian (Bokmål)
and Catalan, and the nine original entries. For example, the English expression
“Make a mountain out of a molehill” is linked to the German “Aus einer Mücke
einen Elefanten machen” (make an elephant out of a mosquito). Both describe
exaggeration.

For example, the English apple falling near its tree, the Portuguese fish's child
knowing how to swim, and the Catalan swarm resembling its hive express family
resemblance through different metaphors. Maltese oil rising to the surface and
Spanish lies having short legs express the eventual discovery of the truth.

Reference checks for wording and meaning include
[Irish proverbs](https://en.wiktionary.org/wiki/Category:Irish_proverbs),
[Daltaí's Irish proverb collection](https://daltai.com/proverbs/),
[Maltese proverbs](https://en.wikiquote.org/wiki/Maltese_proverbs), and
[Maltese dictionary entries](https://en.wiktionary.org/wiki/Category:Maltese_proverbs).
These are reference aids, not independent historical verification of every
entry. Native-speaker review is advisable before treating the multilingual
collection as an authoritative linguistic resource.

Counterparts are linked by meaning across languages, including different metaphors:

- Making hay while the sun shines (English) and forging hot iron (German):
  take advantage of an opportunity.
- A bird building its nest little by little (French), drops hollowing a stone
  (German), and a hen filling its crop grain by grain (Portuguese):
  repeated small efforts accumulate.
- Many hands making light work (English), a united group lifting a mountain
  (Bulgarian), and many geese defeating a pig (Hungarian):
  strength through cooperation.
- Judging a book by its cover (English), a habit not making a monk (French),
  and not everything shining being gold (German): appearances can mislead.

Flyway applies the new migrations automatically on the next backend startup.
Rebuild/restart the backend to include the new migration files; do not execute
them manually in DBeaver outside Flyway. Existing matching contributions are
reused without changing their translation, meaning, email, or ID; unrelated
sayings and existing connections are retained. New IDs come from the database
identity sequence, and connections are stored once in ascending ID order.
V6 and V7 validate exactly 20 and 50 mapped entries respectively per named
language. An existing matching contribution counts as that entry rather than
being duplicated, so an upgraded database's total also depends on existing
contributions.
The scripts deliberately fail on a same-text/different-language conflict with
the existing global original-text uniqueness rule instead of silently losing data.

For the Docker deployment, from the repository root:

```bash
docker compose up -d --build backend
docker compose logs backend
```

Migrations are versioned and support fresh databases and upgrades of the existing
Flyway-managed PostgreSQL database. If a newer
MySQL export exists, convert it in a new migration rather than replacing an
already-applied Flyway migration. Keep a backup of that export.

## Features

- Latest five contributions on the home page.
- Case-insensitive keyword search in original text and English translations,
  multi-language filtering (including Other), alphabetical browsing, and pagination.
- Select one or more languages and press Search. Clear the selection to include
  all languages. On detail pages, the language filter narrows related cards
  immediately. A card's language label opens a search for that language.
  Simplified flags are local visual cues, not restrictions on where a language
  is spoken. Other uses a globe.
- Detail pages showing the original language, translation, explanation, and
  related sayings.
- Contributions with a private optional email and an optional existing saying ID.
  English entries automatically use the original text as their translation.
- Connect two existing sayings from a detail page. Connections appear on both
  pages and repeated connections are idempotent.
- Loading, empty, validation, and server-error states; URL-backed search filters.
- Angular Material 3 cards, fields, selects, buttons, and pagination, with
  single-column phone layouts, two-column tablet layouts, and three-column
  desktop layouts. Controls have at least 48-pixel touch targets, visible keyboard
  focus, and reduced-motion support. Fonts and icons do not require external services.
- Self-hosted image CAPTCHA on contributions and connections between existing sayings.
- All Angular components use the `sayings` selector prefix and separate
  TypeScript, HTML, and SCSS files in the same component folder.

The old notification email, SOAP endpoint, and obsolete browser toolbar integration
are not carried forward.

## Spam protection and SQL safety

The Java backend generates a six-character PNG CAPTCHA using `SecureRandom`,
Java2D, and ImageIO; no CAPTCHA vendor, account, API key, or outbound request is
needed. The image uses rotated characters and light background noise. Users can
request a new image without losing their saying. Answers are case-insensitive.

- `GET /api/captcha` returns an opaque random ID, `imageBase64`, and `expiresAt`,
  with `Cache-Control: no-store`. The answer is never returned as text.
- Server-side state contains only an answer hash and expiration. Challenges
  expire after five minutes and are consumed atomically on verification,
  including incorrect answers. Reuse and concurrent replay are rejected.
- Both anonymous write endpoints require verification. A missing, wrong, expired,
  or reused challenge cannot save a saying or relation. The UI fetches a new
  image after a failed submission.
- The challenge store is bounded to 1000 entries. Production Nginx additionally
  limits image requests to 20 per minute and writes to 5 per minute per client IP,
  with a small burst allowance; excess requests return HTTP 429.
- Challenges are kept in memory: restarting the API invalidates existing images.
  The default deployment uses one API instance. Multiple replicas would need a
  shared atomic challenge store or sticky routing.

CAPTCHA is a deterrent, not a guarantee against sophisticated OCR or human-assisted
bots. This visual challenge currently has no audio alternative. For an Internet
deployment, also use TLS, moderation, monitoring, and a contributor-data retention
policy. Configure real client-IP handling and rate limits appropriately if placing
another trusted proxy in front of Nginx. Keep the API private behind Nginx; its
native development endpoint does not apply Nginx rate limits.

All user-supplied query text, contribution fields, IDs, language filters, limits,
and offsets are passed as JDBC bound parameters. SQL fragments are selected only
from application-owned strings; sorting is allowlisted. Do not interpolate user
input into SQL when adding endpoints. Integration tests submit SQL injection
payloads through both searches and contributions and verify that PostgreSQL
treats them as literal values without altering tables. Foreign keys and unique
constraints remain enforced in the database. Angular renders saying text as
escaped interpolation, not HTML.

## REST API

| Method | Path                                                            | Purpose                                       |
| ------ | --------------------------------------------------------------- | --------------------------------------------- |
| GET    | `/api/languages`                                                | Language IDs, names, and current entry counts |
| GET    | `/api/captcha`                                                  | New self-hosted verification image            |
| GET    | `/api/sayings?q=&languageId=2&page=0&size=10&sort=alphabetical` | Search/browse                                 |
| GET    | `/api/sayings?size=5&sort=latest`                               | Latest entries                                |
| GET    | `/api/sayings/{id}`                                             | Saying and related sayings                    |
| POST   | `/api/sayings`                                                  | Create a saying, optionally with a relation   |
| PUT    | `/api/sayings/{id}/relations/{relatedId}`                       | Connect existing sayings                      |

Search returns `{ items, totalElements, page, size, totalPages }`, with zero-based
pages, page sizes 1–100, and `alphabetical` or `latest` sorting. Search wildcard
characters are treated literally. Repeat `languageId` to match any selected
language, e.g. `/api/sayings?languageId=2&languageId=26` for German or Catalan.
Omit it to include all languages. Details return `{ saying, relatedSayings }`.
Each saying includes `id`, `originalText`, `translatedText`, `language`, and
`meaning`; no contributor email field is exposed.

Example contribution:
First request `/api/captcha`, decode/view `imageBase64` as a PNG, and use that
challenge's ID and the characters visible in the image. The example answer below
is illustrative; it is not a fixed bypass.

```json
{
  "originalText": "Every cloud has a silver lining.",
  "translatedText": null,
  "languageId": 1,
  "meaning": "Even difficult situations can have a positive aspect.",
  "email": null,
  "relatedSayingId": 1,
  "captcha": {
    "id": "replace-with-the-issued-challenge-id",
    "answer": "ABC234"
  }
}
```

Original text: 11–499 characters (11–255 for English). Non-English translation:
11–255 characters. Meaning: 21–64999 characters. Optional email: valid address,
at most 244 characters. Fields are trimmed before validation.

POST returns `201 Created` with a `Location` header and the new detail response.
PUT returns `204 No Content`. Invalid input returns `400`, missing sayings `404`,
and duplicate sayings `409`, with Problem Detail JSON. CAPTCHA failures also return
`400`; capacity or Nginx rate limits return `429`.

PUT requires a JSON body containing a fresh CAPTCHA solution:

```bash
curl --fail-with-body -X PUT http://localhost:8080/api/sayings/1/relations/3 \
  -H 'Content-Type: application/json' \
  -d '{"id":"replace-with-the-issued-challenge-id","answer":"ABC234"}'
```

## Validation

```bash
cd backend
mvn test
# Integration tests start a disposable PostgreSQL container; Docker must be running.
```

```bash
cd frontend
npm ci
npm test
npm run typecheck
npm run build
```
