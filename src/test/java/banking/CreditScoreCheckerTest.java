package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section E (TDD): tests for the Client Credit Score Check.
 * These tests were written BEFORE the implementation (Red step).
 * Test IDs match deliverables/section-e-tdd/TDD_Test_Plan.md.
 */
@DisplayName("TDD: Client Credit Score Check")
class CreditScoreCheckerTest {

    private static final String INVALID_SCORE_MSG =
            "Invalid credit score. Score must be between 300 and 850.";
    private static final String LOW_SCORE_MSG =
            "Transaction denied: Credit score below 600 threshold for high-value requests.";
    private static final String STATUS_DENIED_MSG =
            "Transaction denied: Account is not Verified.";
    private static final String INVALID_AMOUNT_MSG =
            "Transaction denied: Amount must be greater than zero.";
    private static final String APPROVED_MSG = "Transaction approved.";

    private CreditScoreChecker checker;

    @BeforeEach
    void setUp() {
        checker = new CreditScoreChecker();
    }

    // ---------------------------------------------------------------
    // R1: Closed or Suspended -> false, regardless of score
    // ---------------------------------------------------------------
    @Nested
    @DisplayName("R1: blocked account statuses")
    class BlockedStatus {

        @Test
        @DisplayName("TDD-01: Closed account is denied")
        void closedAccountDenied() {
            assertFalse(checker.checkCredit(700, 100.00, "Closed"));
            assertEquals(STATUS_DENIED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-02: Suspended account is denied")
        void suspendedAccountDenied() {
            assertFalse(checker.checkCredit(700, 100.00, "Suspended"));
            assertEquals(STATUS_DENIED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-03: Closed with out-of-range score 900 returns false, no exception")
        void closedCheckedBeforeScoreRange() {
            assertDoesNotThrow(() -> checker.checkCredit(900, 100.00, "Closed"));
            assertFalse(checker.checkCredit(900, 100.00, "Closed"));
            assertEquals(STATUS_DENIED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-04: Suspended with out-of-range score 200 returns false, no exception")
        void suspendedCheckedBeforeScoreRange() {
            assertDoesNotThrow(() -> checker.checkCredit(200, 100.00, "Suspended"));
            assertFalse(checker.checkCredit(200, 100.00, "Suspended"));
        }
    }

    // ---------------------------------------------------------------
    // R2: score outside 300..850 -> IllegalArgumentException
    // ---------------------------------------------------------------
    @Nested
    @DisplayName("R2: credit score range 300-850")
    class ScoreRange {

        @Test
        @DisplayName("TDD-05: score 299 (just below minimum) throws")
        void scoreBelowMinimumThrows() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> checker.checkCredit(299, 100.00, "Verified"));
            assertEquals(INVALID_SCORE_MSG, ex.getMessage());
        }

        @Test
        @DisplayName("TDD-06: score 851 (just above maximum) throws")
        void scoreAboveMaximumThrows() {
            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> checker.checkCredit(851, 100.00, "Verified"));
            assertEquals(INVALID_SCORE_MSG, ex.getMessage());
        }

        @Test
        @DisplayName("TDD-07: score 300 (minimum) is valid")
        void scoreAtMinimumIsValid() {
            assertTrue(checker.checkCredit(300, 100.00, "Verified"));
        }

        @Test
        @DisplayName("TDD-08: score 850 (maximum) is valid")
        void scoreAtMaximumIsValid() {
            assertTrue(checker.checkCredit(850, 100.00, "Verified"));
        }
    }

    // ---------------------------------------------------------------
    // R3, R4, R5: amount threshold $500.00 and score threshold 600
    // ---------------------------------------------------------------
    @Nested
    @DisplayName("R3-R5: high-value threshold")
    class HighValueThreshold {

        @Test
        @DisplayName("TDD-09: amount exactly 500.00 with low score 599 is permitted")
        void amountAtThresholdPermittedWithLowScore() {
            assertTrue(checker.checkCredit(599, 500.00, "Verified"));
            assertEquals(APPROVED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-10: amount 500.01 with score 599 is denied with message")
        void highValueLowScoreDenied() {
            assertFalse(checker.checkCredit(599, 500.01, "Verified"));
            assertEquals(LOW_SCORE_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-11: amount 500.01 with score exactly 600 is approved")
        void highValueScoreAtThresholdApproved() {
            assertTrue(checker.checkCredit(600, 500.01, "Verified"));
            assertEquals(APPROVED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-12: amount 500.01 with minimum score 300 is denied")
        void highValueMinimumScoreDenied() {
            assertFalse(checker.checkCredit(300, 500.01, "Verified"));
            assertEquals(LOW_SCORE_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-13: amount 1000.00 with maximum score 850 is approved")
        void largeAmountHighScoreApproved() {
            assertTrue(checker.checkCredit(850, 1000.00, "Verified"));
        }
    }

    // ---------------------------------------------------------------
    // Assumptions A2 and A3 (see TDD_Test_Plan.md)
    // ---------------------------------------------------------------
    @Nested
    @DisplayName("Assumptions: other statuses and invalid amounts")
    class Assumptions {

        @Test
        @DisplayName("TDD-14 (A2): Unverified account is denied")
        void unverifiedAccountDenied() {
            assertFalse(checker.checkCredit(700, 100.00, "Unverified"));
            assertEquals(STATUS_DENIED_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-15 (A2): null status is denied, no exception")
        void nullStatusDenied() {
            assertDoesNotThrow(() -> checker.checkCredit(700, 100.00, null));
            assertFalse(checker.checkCredit(700, 100.00, null));
        }

        @Test
        @DisplayName("TDD-16 (A3): zero amount is denied")
        void zeroAmountDenied() {
            assertFalse(checker.checkCredit(700, 0.00, "Verified"));
            assertEquals(INVALID_AMOUNT_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-17 (A3): negative amount is denied")
        void negativeAmountDenied() {
            assertFalse(checker.checkCredit(700, -50.00, "Verified"));
            assertEquals(INVALID_AMOUNT_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-18 (A3): NaN amount is denied")
        void nanAmountDenied() {
            assertFalse(checker.checkCredit(700, Double.NaN, "Verified"));
            assertEquals(INVALID_AMOUNT_MSG, checker.getLastMessage());
        }

        @Test
        @DisplayName("TDD-19: message is updated after a denial followed by an approval")
        void messageResetAfterApproval() {
            checker.checkCredit(599, 500.01, "Verified");
            assertEquals(LOW_SCORE_MSG, checker.getLastMessage());

            assertTrue(checker.checkCredit(700, 100.00, "Verified"));
            assertEquals(APPROVED_MSG, checker.getLastMessage());
        }
    }
}
