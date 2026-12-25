package banking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransactionProcessorTest {

    // ==========================================
    // 1. CLOSED ACCOUNT CONDITION (D1)
    // ==========================================

    @Test
    void testClosedAccountReturnsFalse() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                100, 1000, "Closed", 700
        );

        assertFalse(result);
    }


    // ==========================================
    // 2. INVALID AMOUNT CONDITION (D2)
    // ==========================================

    @Test
    void testZeroAmountReturnsFalse() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                0, 1000, "Verified", 700
        );

        assertFalse(result);
    }

    @Test
    void testNegativeAmountReturnsFalse() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                -100, 1000, "Verified", 700
        );

        assertFalse(result);
    }

    @Test
    void testPositiveAmountPassesAmountCheck() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                100, 1000, "Verified", 700
        );

        assertTrue(result);
    }


    // ==========================================
    // 3. SUSPENDED ACCOUNT CONDITION (D3)
    // ==========================================

    @Test
    void testSuspendedAccountWithAmountAbove100ReturnsFalse() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                150, 1000, "Suspended", 700
        );

        assertFalse(result);
    }

    @Test
    void testSuspendedAccountWithAmountEqual100ReturnsTrue() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                100, 1000, "Suspended", 700
        );

        assertTrue(result);
    }

    @Test
    void testVerifiedAccountWithAmountAbove100PassesSuspendedCheck() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                150, 1000, "Verified", 700
        );

        assertTrue(result);
    }


    // ==========================================
    // 4. CREDIT SCORE CONDITION (D4)
    // ==========================================

    @Test
    void testLowCreditScoreWithHighAmountReturnsFalse() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                501, 1000, "Verified", 599
        );

        assertFalse(result);
    }

    @Test
    void testLowCreditScoreWithAmountEqual500ReturnsTrue() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                500, 1000, "Verified", 599
        );

        assertTrue(result);
    }

    @Test
    void testHighCreditScoreWithHighAmountReturnsTrue() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                501, 1000, "Verified", 600
        );

        assertTrue(result);
    }

    @Test
    void testHighCreditScoreWithLowAmountReturnsTrue() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                100, 1000, "Verified", 700
        );

        assertTrue(result);
    }


    // ==========================================
    // 5. FINAL SUCCESSFUL EXECUTION PATH
    // ==========================================

    @Test
    void testAllConditionsPass() {

        boolean result = TransactionProcessor.validateTransactionMetrics(
                100, 1000, "Verified", 700
        );

        assertTrue(result);
    }


    // ==========================================
    // 6. DEFAULT CONSTRUCTOR (FOR 100% JACOCO COVERAGE)
    // ==========================================

    @Test
    void testDefaultConstructor() {
        assertNotNull(new TransactionProcessor());
    }

}
