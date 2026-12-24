# Transaction Ledger and Reconciliation API

A double-entry ledger service built with Spring Boot: accounts, atomic
transfers, statement retrieval, and a daily reconciliation job that matches
internal ledger entries against an external statement feed.

**Live demo:** https://aravindashok18.github.io/aravindgithub/ runs this
project's Java classes in your browser (compiled with GWT, with an in-memory
store instead of MySQL).

## Stack

Java 21, Spring Boot 3.3, Spring Data JPA, MySQL (production) / H2 (local
dev and tests, in MySQL compatibility mode), JUnit 5 + Mockito.

## Running locally

No external database required — the default `h2` profile persists to a
local file (`./data/ledger.mv.db`).

```bash
./mvnw spring-boot:run
```

The API comes up on `http://localhost:8080`.

To point it at a real MySQL instance instead:

```bash
export DB_HOST=localhost DB_USER=ledger_user DB_PASSWORD=changeme DB_NAME=ledger_db
./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
```

## API

14 REST endpoints across four resources:

| Method | Path | Description |
|---|---|---|
| POST | `/api/accounts` | Create an account |
| GET | `/api/accounts` | List accounts |
| GET | `/api/accounts/{id}` | Get an account |
| PUT | `/api/accounts/{id}` | Update owner name / status |
| DELETE | `/api/accounts/{id}` | Close an account |
| GET | `/api/accounts/{id}/balance` | Current balance |
| GET | `/api/accounts/{id}/statement` | Paginated ledger entries in a date range |
| GET | `/api/accounts/{id}/statement/summary` | Total debits/credits in a date range |
| POST | `/api/transfers` | Create a transfer between two accounts |
| GET | `/api/transfers` | List transfers |
| GET | `/api/transfers/{id}` | Get a transfer |
| POST | `/api/reconciliation/runs` | Run reconciliation (`?strategy=NAIVE\|INDEXED_JOIN`) |
| GET | `/api/reconciliation/runs` | List reconciliation runs |
| GET | `/api/reconciliation/runs/{id}` | Get a reconciliation run |

## Atomicity

`TransferAttemptExecutor.attempt()` runs the debit and credit legs inside a
single `@Transactional` method. If the credit leg's precondition fails (e.g.
the destination account isn't active), the exception propagates out of the
method and Spring rolls the whole attempt back — the debit is never
committed. This is asserted directly in
[`TransferIntegrationTest`](src/test/java/com/aravind/ledger/service/TransferIntegrationTest.java#L107)
against a real H2 database (not a mock), because atomicity only means
something with a real transaction manager behind it.

Concurrent transfers hitting the same account are protected by JPA
optimistic locking (`@Version` on `Account`); `TransferService` retries a
conflicting attempt with a small random backoff. This is exercised with 10
real threads racing on one account in the same test class.

## Reconciliation performance

`ReconciliationService` supports two strategies over the same data:

- **NAIVE** — fetches all ledger credit entries, then does a separate
  `findByReferenceId` lookup per row (N+1 queries).
- **INDEXED_JOIN** — a single query with a left join between
  `ledger_entries` and `external_statement_records` on the indexed
  `transferId` / `referenceId` columns.

Run the benchmark yourself (seeds 10,000 rows, not part of the regular
`mvn test` run):

```bash
./mvnw test -DexcludedGroups= -Dtest=ReconciliationBenchmark
```

Measured on this machine (H2, single connection, 10,000-row batch):

```
Naive (N+1 per-row lookup):   15077 ms
Indexed single join:            21 ms
Speedup:                       718.0x
```

## Tests

```bash
./mvnw test
```

38 JUnit tests: Mockito-based unit tests for the service layer (including
negative-balance and insufficient-funds cases), `@SpringBootTest`
integration tests against a real H2 database for transfer atomicity and a
10-thread concurrent-transfer race, and `@WebMvcTest` controller tests.
