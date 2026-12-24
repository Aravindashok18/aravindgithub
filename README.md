# Live demo for transaction-ledger-api

This branch holds the page at https://aravindashok18.github.io/aravindgithub/.
The Java project itself is on the `main` branch.

`ledger.js` is the project's own controllers, services, entities, DTOs, repositories
and exception handler, compiled to JavaScript with [GWT](https://www.gwtproject.org/)
2.12.2 without changes. `source/` holds what the demo adds:

| Folder | What it is |
|---|---|
| `source/src` | In-memory store with commit, rollback and a version check; repository implementations; request routing |
| `source/stubs` | Minimal versions of the Spring and Jakarta types the project imports |
| `source/jre` | The few JDK classes GWT doesn't ship, such as `java.time.Instant` |
| `source/web` | The page itself |

To rebuild, download GWT 2.12.2, check out `main` somewhere, then:

```bash
python3 source/snippets.py <main>/src/main/java source/web/snippets.js
source/build.sh <gwt-2.12.2> <main>/src/main/java source/web
```

Fonts: IBM Plex Sans and IBM Plex Mono, SIL Open Font License (`fonts/OFL.txt`).
