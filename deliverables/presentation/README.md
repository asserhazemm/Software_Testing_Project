# Presentation deliverables

Final presentation material for *Designing and Executing Tests for a Banking System* (CSE341 / CSE338 / CSE225, Fall 2026).

| File | What it is |
|---|---|
| `Final Team Presentation.pptx` | Final team deck — 22 slides, 10 × 5.625 in, all sections A–E and all findings; speaker notes on every slide |
| `Testing_Infographic.pptx` | Editable source of the one-page poster (12 × 18 in) |
| `Testing_Infographic.png` | Exported poster — 2400 × 3600 px |
| `Testing_Infographic.pdf` | Exported poster — 1 page, 12 × 18 in |
| `Member A presentation.pptx` | Member 1's section A & mutation slides (kept for reference) |
| `Section C - UI Testing.pptx` | Member 4's Section C slide deck (kept for reference) |

## Final Team Presentation — slide map

| Slides | Content |
|---|---|
| 1–4 | Title · system under test · test strategy and tooling · results at a glance |
| 5–7 | Section A: black-box EP + BVA · bugs M1-01–M1-06 · mutation testing 7/7 |
| 8–9 | Section B: white-box testing and 100% JaCoCo coverage · integration testing and observations |
| 10–12 | Section C: UI approach and results · UI bugs and UX observations · evidence screenshots |
| 13–14 | Section D: lifecycle and 20-cell matrix · results and spec-vs-code findings |
| 15–16 | Section E: TDD Red → Green → Refactor · design choices, assumptions and lessons |
| 17–21 | All 12 findings · what the system gets right · assumptions and open questions · lessons learned · recommendations, reproducibility and artifacts |
| 22 | Thank you and points for discussion |

## Numbers used in the deck and poster

- 264 automated tests in 15 classes: 248 pass, 16 fail on purpose (8 in `AccountTest`, 8 in the UI suite).
- Per section: A black-box 39 · A mutation 10 · B white-box 76 + integration 11 · C UI 71 · D state-based 38 · E TDD 19.
- JaCoCo 100% over 5 classes: 403/403 instructions, 83/83 branches, 101/101 lines, 28/28 methods, 71/71 complexity.
- Mutation: 6/7 killed on the first run (85.7%); `MUT-07` was killed by adding `MUT-T10 withdraw(0)` → 7/7 (100%).
- 12 confirmed issues: 8 backend (`B1`–`B8`) + 4 UI (`UI-B01`–`UI-B04`) — 6 High, 2 Medium, 4 Low.
- Kept separate from the 12: UX-05–UX-09 (5 manual UX observations), A11Y-01 (accessibility note) and the UTC day-key info note.

## Reading two results honestly

- **Section D:** `StateBasedTest` passes 38/38 because it asserts the code's actual behaviour. The report tables mark 6 cases as disagreeing with the spec oracle: ST-04, ST-07 and ST-12 (unguarded `AdminAction` → B4, High) and ST-22–ST-24 (Unverified accounts can move money → B1, High).
- **JDK 25:** the default `mvn test` reports 5 Mockito setup errors in `ClientControllerMockTest` unless `-Dnet.bytebuddy.experimental=true` is passed. With the flag the default build gives 193 run, 8 intentional failures, 0 errors. On JDK 17–24 no flag is needed.

## Evidence

- UI screenshots: `../section-c-ui-testing/screenshots/` (29 PNGs).
- Section reports: `../section-a-black-box/` … `../section-e-tdd/`.
- Shared assumptions and open questions: `../report/Assumptions_and_Open_Questions.md`.
