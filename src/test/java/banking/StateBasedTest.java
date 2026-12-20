package banking;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section D: State-Based Testing for Account lifecycle and feature access.
 *
 * Covers:
 * 1. The full 20-cell authoritative transition matrix (4 states x 5 events):
 *    - 6 valid transitions
 *    - 14 illegal transitions
 * 2. Unknown trigger handling (no-op).
 * 3. State-dependent feature access (deposit, withdraw, transfer) across all 4 states.
 * 4. End-to-end lifecycle scenarios from the state diagram.
 *
 * Note on spec-vs-code mismatches (logged in Section D report):
 * - In BankingSystemCodePackage.java, "AdminAction" sets status = "Closed" from ANY state,
 *   including Closed (no guard for AdminReject vs AdminClose). Tests ST-20 documents the actual
 *   code behavior vs. the authoritative spec.
 * - Unverified accounts are currently permitted to deposit, withdraw, and transfer in the Java
 *   code even though the spec prohibits them (ST-22 to ST-24 document actual behavior).
 */
class StateBasedTest {

    // -------------------------------------------------------------------------
    // 1. 20-Cell Authoritative Transition Matrix (ST-01 to ST-20)
    // -------------------------------------------------------------------------

    // Row 1: Unverified
    @Test
    @DisplayName("ST-01: Unverified + AdminVerify (Verify) -> Verified [VALID]")
    void st01_unverifiedVerifyBecomesVerified() {
        Account acc = new Account("ACC-2001", 0.0, "Unverified");
        acc.updateStatus("Verify");
        assertEquals("Verified", acc.getStatus());
    }

    @Test
    @DisplayName("ST-02: Unverified + AdminReject (AdminAction) -> Closed [VALID]")
    void st02_unverifiedAdminRejectBecomesClosed() {
        Account acc = new Account("ACC-2002", 0.0, "Unverified");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-03: Unverified + Violation -> Unverified [ILLEGAL]")
    void st03_unverifiedViolationNoChange() {
        Account acc = new Account("ACC-2003", 0.0, "Unverified");
        acc.updateStatus("Violation");
        assertEquals("Unverified", acc.getStatus());
    }

    @Test
    @DisplayName("ST-04: Unverified + AdminClose (AdminAction) -> Spec: ILLEGAL; Code: Closes [MISMATCH]")
    void st04_unverifiedAdminCloseMismatch() {
        Account acc = new Account("ACC-2004", 0.0, "Unverified");
        // Code maps both AdminReject and AdminClose to the same unguarded "AdminAction" trigger.
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus(),
                "Known mismatch: AdminAction cannot distinguish AdminReject from AdminClose");
    }

    @Test
    @DisplayName("ST-05: Unverified + Appeal -> Unverified [ILLEGAL]")
    void st05_unverifiedAppealNoChange() {
        Account acc = new Account("ACC-2005", 0.0, "Unverified");
        acc.updateStatus("Appeal");
        assertEquals("Unverified", acc.getStatus());
    }

    // Row 2: Verified
    @Test
    @DisplayName("ST-06: Verified + AdminVerify (Verify) -> Verified [ILLEGAL]")
    void st06_verifiedVerifyNoChange() {
        Account acc = new Account("ACC-2006", 1000.0, "Verified");
        acc.updateStatus("Verify");
        assertEquals("Verified", acc.getStatus());
    }

    @Test
    @DisplayName("ST-07: Verified + AdminReject (AdminAction) -> Spec: ILLEGAL; Code: Closes [MISMATCH]")
    void st07_verifiedAdminRejectMismatch() {
        Account acc = new Account("ACC-2007", 1000.0, "Verified");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus(),
                "Known mismatch: AdminAction closes without distinguishing AdminReject vs AdminClose");
    }

    @Test
    @DisplayName("ST-08: Verified + Violation -> Suspended [VALID]")
    void st08_verifiedViolationBecomesSuspended() {
        Account acc = new Account("ACC-2008", 1000.0, "Verified");
        acc.updateStatus("Violation");
        assertEquals("Suspended", acc.getStatus());
    }

    @Test
    @DisplayName("ST-09: Verified + AdminClose (AdminAction) -> Closed [VALID]")
    void st09_verifiedAdminCloseBecomesClosed() {
        Account acc = new Account("ACC-2009", 1000.0, "Verified");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-10: Verified + Appeal -> Verified [ILLEGAL]")
    void st10_verifiedAppealNoChange() {
        Account acc = new Account("ACC-2010", 1000.0, "Verified");
        acc.updateStatus("Appeal");
        assertEquals("Verified", acc.getStatus());
    }

    // Row 3: Suspended
    @Test
    @DisplayName("ST-11: Suspended + AdminVerify (Verify) -> Suspended [ILLEGAL]")
    void st11_suspendedVerifyNoChange() {
        Account acc = new Account("ACC-2011", 500.0, "Suspended");
        acc.updateStatus("Verify");
        assertEquals("Suspended", acc.getStatus());
    }

    @Test
    @DisplayName("ST-12: Suspended + AdminReject (AdminAction) -> Spec: ILLEGAL; Code: Closes [MISMATCH]")
    void st12_suspendedAdminRejectMismatch() {
        Account acc = new Account("ACC-2012", 500.0, "Suspended");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus(),
                "Known mismatch: AdminAction cannot distinguish AdminReject from AdminClose");
    }

    @Test
    @DisplayName("ST-13: Suspended + Violation -> Suspended [ILLEGAL]")
    void st13_suspendedViolationNoChange() {
        Account acc = new Account("ACC-2013", 500.0, "Suspended");
        acc.updateStatus("Violation");
        assertEquals("Suspended", acc.getStatus());
    }

    @Test
    @DisplayName("ST-14: Suspended + AdminClose (AdminAction) -> Closed [VALID]")
    void st14_suspendedAdminCloseBecomesClosed() {
        Account acc = new Account("ACC-2014", 500.0, "Suspended");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-15: Suspended + Appeal -> Verified [VALID]")
    void st15_suspendedAppealBecomesVerified() {
        Account acc = new Account("ACC-2015", 500.0, "Suspended");
        acc.updateStatus("Appeal");
        assertEquals("Verified", acc.getStatus());
    }

    // Row 4: Closed (terminal state)
    @Test
    @DisplayName("ST-16: Closed + AdminVerify (Verify) -> Closed [ILLEGAL]")
    void st16_closedVerifyNoChange() {
        Account acc = new Account("ACC-2016", 0.0, "Closed");
        acc.updateStatus("Verify");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-17: Closed + AdminReject (AdminAction) -> Closed (no guard) [ILLEGAL]")
    void st17_closedAdminRejectRemainsClosed() {
        Account acc = new Account("ACC-2017", 0.0, "Closed");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-18: Closed + Violation -> Closed [ILLEGAL]")
    void st18_closedViolationNoChange() {
        Account acc = new Account("ACC-2018", 0.0, "Closed");
        acc.updateStatus("Violation");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-19: Closed + AdminClose (AdminAction) -> Closed (no guard) [ILLEGAL]")
    void st19_closedAdminCloseRemainsClosed() {
        Account acc = new Account("ACC-2019", 0.0, "Closed");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-20: Closed + Appeal -> Closed [ILLEGAL]")
    void st20_closedAppealNoChange() {
        Account acc = new Account("ACC-2020", 0.0, "Closed");
        acc.updateStatus("Appeal");
        assertEquals("Closed", acc.getStatus());
    }

    // Unknown trigger check
    @ParameterizedTest(name = "ST-21: Trigger \"{0}\" leaves {1} unchanged")
    @CsvSource({
            "UnknownTrigger, Verified",
            "Reset, Suspended",
            "'', Unverified"
    })
    void st21_unknownTriggerDoesNothing(String trigger, String status) {
        Account acc = new Account("ACC-2021", 500.0, status);
        acc.updateStatus(trigger);
        assertEquals(status, acc.getStatus());
    }

    // -------------------------------------------------------------------------
    // 2. State-Dependent Feature Access Tests (ST-22 to ST-33)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("ST-22: Unverified deposit (Code allows; Spec forbids) [MISMATCH]")
    void st22_unverifiedDepositMismatch() {
        Account acc = new Account("ACC-2022", 100.0, "Unverified");
        boolean actual = acc.deposit(50.0);
        // Documents current code behavior vs spec (Finding #1 in shared bug log)
        assertTrue(actual, "Known mismatch: code currently allows Unverified deposit");
    }

    @Test
    @DisplayName("ST-23: Unverified withdraw (Code allows; Spec forbids) [MISMATCH]")
    void st23_unverifiedWithdrawMismatch() {
        Account acc = new Account("ACC-2023", 100.0, "Unverified");
        boolean actual = acc.withdraw(50.0);
        // Documents current code behavior vs spec (Finding #2 in shared bug log)
        assertTrue(actual, "Known mismatch: code currently allows Unverified withdrawal");
    }

    @Test
    @DisplayName("ST-24: Unverified transfer (Code allows; Spec forbids) [MISMATCH]")
    void st24_unverifiedTransferMismatch() {
        Account source = new Account("ACC-2024", 200.0, "Unverified");
        Account target = new Account("ACC-2099", 100.0, "Verified");
        boolean actual = source.transfer(target, 50.0, 1000.0);
        // Documents current code behavior vs spec (Finding #3 in shared bug log)
        assertTrue(actual, "Known mismatch: code currently allows Unverified transfer");
    }

    @Test
    @DisplayName("ST-25: Verified deposit allowed")
    void st25_verifiedDepositAllowed() {
        Account acc = new Account("ACC-2025", 1000.0, "Verified");
        assertTrue(acc.deposit(250.0));
        assertEquals(1250.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-26: Verified withdraw allowed")
    void st26_verifiedWithdrawAllowed() {
        Account acc = new Account("ACC-2026", 1000.0, "Verified");
        assertTrue(acc.withdraw(200.0));
        assertEquals(800.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-27: Verified transfer allowed")
    void st27_verifiedTransferAllowed() {
        Account source = new Account("ACC-2027", 1000.0, "Verified");
        Account target = new Account("ACC-2098", 500.0, "Verified");
        assertTrue(source.transfer(target, 300.0, 1000.0));
        assertEquals(700.0, source.getBalance(), 0.001);
        assertEquals(800.0, target.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-28: Suspended deposit allowed (matches GUI spec and code)")
    void st28_suspendedDepositAllowed() {
        Account acc = new Account("ACC-2028", 500.0, "Suspended");
        assertTrue(acc.deposit(100.0));
        assertEquals(600.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-29: Suspended withdraw blocked")
    void st29_suspendedWithdrawBlocked() {
        Account acc = new Account("ACC-2029", 500.0, "Suspended");
        assertFalse(acc.withdraw(100.0));
        assertEquals(500.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-30: Suspended transfer blocked")
    void st30_suspendedTransferBlocked() {
        Account source = new Account("ACC-2030", 500.0, "Suspended");
        Account target = new Account("ACC-2097", 100.0, "Verified");
        assertFalse(source.transfer(target, 100.0, 1000.0));
        assertEquals(500.0, source.getBalance(), 0.001);
        assertEquals(100.0, target.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-31: Closed deposit blocked")
    void st31_closedDepositBlocked() {
        Account acc = new Account("ACC-2031", 100.0, "Closed");
        assertFalse(acc.deposit(50.0));
        assertEquals(100.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-32: Closed withdraw blocked")
    void st32_closedWithdrawBlocked() {
        Account acc = new Account("ACC-2032", 100.0, "Closed");
        assertFalse(acc.withdraw(50.0));
        assertEquals(100.0, acc.getBalance(), 0.001);
    }

    @Test
    @DisplayName("ST-33: Closed transfer blocked (as source and as target)")
    void st33_closedTransferBlocked() {
        Account closed = new Account("ACC-2033", 500.0, "Closed");
        Account verified = new Account("ACC-2096", 500.0, "Verified");

        assertFalse(closed.transfer(verified, 50.0, 1000.0));
        assertFalse(verified.transfer(closed, 50.0, 1000.0));
        assertEquals(500.0, closed.getBalance(), 0.001);
        assertEquals(500.0, verified.getBalance(), 0.001);
    }

    // -------------------------------------------------------------------------
    // 3. Multi-Step Lifecycle Scenarios from State Diagram (ST-34 to ST-36)
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("ST-34: Full happy path + suspend + appeal + close lifecycle")
    void st34_fullAccountLifecycle() {
        Account acc = new Account("ACC-2034", 0.0, "Unverified");

        acc.updateStatus("Verify");
        assertEquals("Verified", acc.getStatus());
        assertTrue(acc.deposit(1000.0));

        acc.updateStatus("Violation");
        assertEquals("Suspended", acc.getStatus());
        assertFalse(acc.withdraw(100.0));

        acc.updateStatus("Appeal");
        assertEquals("Verified", acc.getStatus());
        assertTrue(acc.withdraw(100.0));
        assertEquals(900.0, acc.getBalance(), 0.001);

        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());
        assertFalse(acc.deposit(100.0));
        assertFalse(acc.withdraw(100.0));

        // Attempt to reopen from terminal Closed state
        acc.updateStatus("Appeal");
        assertEquals("Closed", acc.getStatus());
    }

    @Test
    @DisplayName("ST-35: Admin rejects unverified account -> terminal Closed")
    void st35_unverifiedRejectedToClosed() {
        Account acc = new Account("ACC-2035", 0.0, "Unverified");
        acc.updateStatus("AdminAction");
        assertEquals("Closed", acc.getStatus());

        acc.updateStatus("Verify");
        assertEquals("Closed", acc.getStatus());
        assertFalse(acc.deposit(50.0));
    }

    @Test
    @DisplayName("ST-36: Controller rejects withdrawal after Violation suspends account")
    void st36_controllerReflectsSuspension() {
        AccountService service = new AccountService();
        Account acc = new Account("ACC-2036", 1000.0, "Verified");
        service.addAccount(acc);
        ClientController controller = new ClientController(service);

        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-2036", 200.0));
        acc.updateStatus("Violation");
        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                controller.handleWithdrawal("ACC-2036", 200.0)
        );
        assertEquals(800.0, acc.getBalance(), 0.001);
    }
}
