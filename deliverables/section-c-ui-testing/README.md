# Section C — UI Testing (Member 4)

| File / folder | What it is |
|---|---|
| [Section_C_UI_Testing_Report.md](Section_C_UI_Testing_Report.md) | Main report: summary, environment, approach, requirement traceability, manual checklist, all 71 automated test cases, execution log, how to run, assumptions and limitations |
| [UI_Bug_List.md](UI_Bug_List.md) | Bullet-format UI bug list with screenshots and notes: `UI-B01` to `UI-B04`, plus UX observations `UX-05` to `UX-09`, accessibility note and code-review notes |
| `screenshots/bugs/` | Screenshots proving each bug (9 images) |
| `screenshots/passes/` | Screenshots of key verified states (12 images) |
| `screenshots/ux/` | Screenshots for the manual/exploratory checklist observations (8 images) |
| [../presentation/Section C - UI Testing.pptx](../presentation/Section%20C%20-%20UI%20Testing.pptx) | Section C slides (Member 4), same style as Member A's slides; ready to merge into the final team deck |

## Automated suite

- Location: [`src/test/java/ui/`](../../src/test/java/ui) — `LoginUiTest` (16), `DashboardUiTest` (31), `AdminUiTest` (13), `AccessControlUiTest` (5), `EndToEndUiTest` (6); helpers `UiTestBase`, `PagesServer`.
- Result: **71 tests — 63 pass, 8 fail on purpose** (0 errors, 0 skipped). The 8 failures are `UI-D-12`, `UI-D-13`, `UI-D-14` → `UI-B03` / `UI-B04`, and `UI-S-01` to `UI-S-05` → `UI-B01` / `UI-B02`.
- Run in IntelliJ: open the repository root, right-click `src/test/java/ui` (or a class) → **Run**. No setup needed.
- Run with Maven (from the repository root): `mvn -B -Pui-tests "-Dtest=*UiTest" test` (PowerShell). The normal `mvn test` skips these tests because they are tagged `ui`.

## Findings at a glance

| ID | Severity | Summary |
|---|---|---|
| `UI-B01` | High | No login/role gate: pages open without login, a Client can open the Admin Console, any client ID can take the Administrator role |
| `UI-B02` | High | `?account=ACC-XXXX` overrides the signed-in client's account |
| `UI-B03` | Medium | Sub-cent amount `0.001` accepted as a `$0.00` deposit |
| `UI-B04` | Low | Hex (`0x64`) and scientific (`1e2`) literals accepted as `$100.00` deposits |
| `UX-05` to `UX-09` | Observations | Stale errors after editing; ambiguous withdrawal message; `1,000` rejected; mobile layout overflow on dashboard/admin; Reset Demo Data has no confirmation |
