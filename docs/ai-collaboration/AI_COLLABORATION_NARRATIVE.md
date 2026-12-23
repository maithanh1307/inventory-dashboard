# AI Collaboration Narrative (detailed)

Summary version: see the "AI Collaboration Narrative" section of the README.
This file keeps the longer log. **Edit it so it reflects what you really did and thought; use your own words in the video.**

## 1. Roles

| Me | The AI assistant (Claude) |
|----|---------------------------|
| Chose the scenario and the layer (backend) | Analysed the PDF and proposed requirements, edge cases, schema, architecture, roadmap |
| Set the rules: analysis first, simple code, no unnecessary libraries, follow the agreed architecture | Wrote code and tests stage by stage, explained each step |
| Ran every build, test and the application | Could not run my environment, so its code was unverified until I ran it |
| Decided every open question | Offered options and defaults |
| Reported errors with the full log | Diagnosed and fixed them |

## 2. Process

| Stage | Prompt pattern | My review |
|-------|----------------|-----------|
| Analysis | "Do not write code. Act as senior business analyst and software architect. Do phases 1 to 8." | Read the assumptions and open questions, accepted the defaults, noted the departures later |
| Structure | "Create the project structure from the architecture, structure only" | Checked package-by-feature and test layout |
| Stage 1 to 5 | "Implement stage N step by step: explain, keep it simple, follow the architecture, no unnecessary libraries" | Compiled, ran tests and the app, pasted failures back |
| Stage 6 to 8 | "Testing, Docker, documentation" | Ran coverage, smoke test, Compose stack |

## 3. Log of AI mistakes and how they were caught

| # | Problem | Detection | Resolution |
|---|---------|-----------|------------|
| 1 | Generated for Spring Boot 3.3 while the project uses Spring Boot 4.2 | App startup: Hibernate "missing table" because Flyway never ran | Replaced `flyway-core` by `spring-boot-starter-flyway` |
| 2 | Test setup from Boot 3 / Testcontainers 1.x | Compilation of the integration tests | Testcontainers 2 module name and container class |
| 3 | IDE "create constructor" stubs with empty bodies (entities with all fields null) | `createdAt` null violation in the first repository test | Real constructors that assign every field |
| 4 | `Dealership.zoneId()` generated as `return null` | `NullPointerException` in the query-count test | Implemented with `ZoneId.of(timezone)`; added a unit test |
| 5 | Entity drifted from the design (`@ManyToOne`, builder, setters) | Compile error and design review | Restored plain ids, one constructor, no setters on the append-only entity |
| 6 | Author name taken from the request body | Security review while adding the role check | Header identity; test shows a forged body value is ignored |
| 7 | MySQL cannot enforce "stock-in date not in the future" in a CHECK | Reading the MySQL rules while writing the migration | Rule in the service; tested with a future-dated vehicle |
| 8 | Spring's own errors had no `errorCode` | Listed as a known gap in stage 4 | Fixed in stage 6 with tests |

## 4. What I would tell another engineer

- Tell the AI the *rules of the game* once (simple, no extra libraries, follow the architecture) and repeat them for each stage.
- Make it write the tests for the business rule first-class: the 89/90/91 boundary test caught more than any review.
- Paste complete error logs, not summaries.
- Check generated stubs. An empty constructor compiles and passes review at a glance.
- Keep a list of assumptions; the AI will happily invent requirements if you let it.
