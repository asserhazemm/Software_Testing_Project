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
│   └── test/
│       ├── java/banking/            JUnit 5 test suites (one package for access)
│       └── java/ui/                 Section C Selenium + JUnit 5 UI tests (tag: ui)
├── pages/                           login.html, dashboard.html, admin.html
├── deliverables/
│   ├── section-a-black-box/         EP, BVA, black-box test case tables
│   ├── section-b-white-box/         CFGs, coverage annotations, JaCoCo report
│   ├── section-c-ui-testing/        UI test tables, execution log, bug list + screenshots
│   ├── section-d-state-based/       Transition matrix (20 cells) and tests
│   ├── section-e-tdd/               Test plan, stub, implementation, TDD narrative
│   ├── report/                      Final merged report
│   └── presentation/                Slides or infographic
├── pom.xml                          Maven build (JUnit 5, Mockito, JaCoCo, Selenium for UI tests)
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

### UI tests (Section C)

The UI tests use Selenium 4.33.0 + JUnit 5 against the pages in `pages/` (headless Chrome, no application changes needed). They are tagged `ui`, so the normal `mvn test` skips them. Run them:

```bash
# all 71 UI tests (63 pass, 8 fail on purpose to demonstrate the logged UI bugs)
mvn -B -Pui-tests -Dtest="*UiTest" test

# one class
mvn -B -Pui-tests -Dtest=LoginUiTest test
```

In IntelliJ: open the project, go to `src/test/java/ui` and right-click a test class (or the `ui` package) → **Run**. Requirements: JDK 17+, Google Chrome; Selenium Manager downloads ChromeDriver automatically on the first run. See `deliverables/section-c-ui-testing/Section_C_UI_Testing_Report.md` for the test tables, execution log and bug list.


## Shared conventions

- **Package:** `banking`
- **Test frameworks:** JUnit 5 (Jupiter), Mockito, JaCoCo
- **Test ID prefixes:** `BB` (black-box), `WB` (white-box), `MUT` (mutation), `ST` (state), `UI`, `INT` (integration), `TDD`
- **Test case table columns:** ID, Precondition, Input, Expected, Actual, Pass/Fail
- **Bug log columns:** number, description, spec rule, reproduction steps, found by


