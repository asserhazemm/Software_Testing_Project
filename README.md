# Software Testing Term Project — Banking System

**Course:** Software Testing Validation and Verification (CSE341, CSE338, CSE225)
**Term:** Fall 2026
**Instructor:** Dr. Islam El-Maddah

A team project that designs and executes black-box, white-box, mutation, UI, state-based, integration, and TDD tests for a simplified banking system.

---

## Repository layout

```
.
├── docs/
│   └── guidelines/                  Original assignment PDFs
├── src/
│   ├── main/java/banking/           Provided system under test
│   │   └── BankingSystemCodePackage.java
│   └── test/java/banking/           JUnit 5 test suites (one package for access)
├── pages/                           login.html, dashboard.html, admin.html
├── deliverables/
│   ├── section-a-black-box/         EP, BVA, black-box test case tables
│   ├── section-b-white-box/         CFGs, coverage annotations, JaCoCo report
│   ├── section-c-ui-testing/        UI test tables, execution log, bug list + screenshots
│   ├── section-d-state-based/       Transition matrix (20 cells) and tests
│   ├── section-e-tdd/               Test plan, stub, implementation, TDD narrative
│   ├── report/                      Final merged report
│   └── presentation/                Slides or infographic
├── pom.xml                          Maven build (JUnit 5, Mockito, JaCoCo)
└── README.md
```

## Provided materials

The original artifacts from the instructor are kept unchanged:

| File | Location |
|---|---|
| Project guidelines (GUI specs, state diagram, TDD rule) | `docs/guidelines/Software_Testing_Term_Project_Guidelines_Fall_2026.pdf` |
| Term project brief (scope, deliverables, rubric) | `docs/guidelines/Term_Project_Fall_2026.pdf` |
| Java source package (`Account`, `AccountService`, `ClientController`, `TransactionProcessor`) | `src/main/java/banking/BankingSystemCodePackage.java` |

> The code is packaged as `banking` and classes are package-private. Test classes must therefore also live in package `banking` (`src/test/java/banking/`).

> **Version note:** the sample `Account` class inside the brief PDF has a different constructor from the provided `BankingSystemCodePackage.java` (no account number, no zero/negative check in `withdraw`). The provided package in `src/main/java/banking/` is the authoritative version to test. Record this as an assumption in the report.

## Build and test

Requirements: JDK 17+ and Maven 3.9+.

```bash
mvn compile        # compile the provided source
mvn test           # run all JUnit 5 tests and generate the JaCoCo report
mvn test jacoco:report
```

Coverage report output: `target/site/jacoco/index.html` (open in a browser, or print to PDF for the deliverable).

## Graded components

| Component | Weight | Folder / artifact |
|---|---|---|
| Black & white box tests | 15% | `deliverables/section-a-black-box/`, `deliverables/section-b-white-box/`, `src/test/java/banking/` |
| Mutation testing | 10% | `deliverables/section-a-black-box/` (mutant and results tables) |
| UI testing | 15% | `pages/`, `deliverables/section-c-ui-testing/` |
| State-based testing | 20% | `deliverables/section-d-state-based/` |
| TDD implementation | 25% | `deliverables/section-e-tdd/` |
| Documentation & creativity | 15% | `deliverables/report/`, `deliverables/presentation/` |

## Shared conventions

- **Package:** `banking`
- **Test frameworks:** JUnit 5 (Jupiter), Mockito, JaCoCo
- **Test ID prefixes:** `BB` (black-box), `WB` (white-box), `MUT` (mutation), `ST` (state), `UI`, `INT` (integration), `TDD`
- **Test case table columns:** ID, Precondition, Input, Expected, Actual, Pass/Fail
- **Bug log columns:** number, description, spec rule, reproduction steps, found by

## Documentation checklist

- [ ] Section A black-box tables (EP + BVA) and test cases
- [ ] Mutation mutants, kill results, and mutation score
- [ ] Section B CFGs, coverage-annotated tests, JaCoCo report
- [ ] Integration tests and controller/mock tests
- [ ] `login.html`, `dashboard.html`, `admin.html`
- [ ] Section C UI test cases, execution log, bug list with screenshots
- [ ] Section D 20-cell state transition matrix and tests
- [ ] Section E credit score TDD test plan, stub, implementation, narrative
- [ ] Final report assembled
- [ ] Slides / infographic ready
