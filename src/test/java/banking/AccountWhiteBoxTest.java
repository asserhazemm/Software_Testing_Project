
package banking;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountWhiteBoxTest {

    // ==========================================
    // 1. DEPOSIT WHITE-BOX TESTS
    // ==========================================

    @Test
    void testValidDeposit() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.deposit(500.0);

        assertTrue(result);
        assertEquals(1500.0, account.getBalance(), 0.001);
    }

    @Test
    void testZeroDeposit() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.deposit(0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testNegativeDeposit() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.deposit(-100.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testDepositIntoClosedAccount() {
        Account account = new Account("ACC-1001", 1000.0, "Closed");

        boolean result = account.deposit(200.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testDepositIntoSuspendedAccount() {
        Account account = new Account("ACC-1001", 1000.0, "Suspended");

        boolean result = account.deposit(200.0);

        // Current implementation allows suspended deposits.
        assertTrue(result);
        assertEquals(1200.0, account.getBalance(), 0.001);
    }


    // ==========================================
    // 2. WITHDRAWAL WHITE-BOX TESTS
    // ==========================================

    @Test
    void testValidWithdrawal() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.withdraw(300.0);

        assertTrue(result);
        assertEquals(700.0, account.getBalance(), 0.001);
    }

    @Test
    void testZeroWithdrawal() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.withdraw(0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testNegativeWithdrawal() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.withdraw(-100.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testWithdrawalExceedingBalance() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.withdraw(1500.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testWithdrawalEqualToBalance() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = account.withdraw(1000.0);

        assertTrue(result);
        assertEquals(0.0, account.getBalance(), 0.001);
    }

    @Test
    void testWithdrawalFromSuspendedAccount() {
        Account account = new Account("ACC-1001", 1000.0, "Suspended");

        boolean result = account.withdraw(100.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testWithdrawalFromClosedAccount() {
        Account account = new Account("ACC-1001", 1000.0, "Closed");

        boolean result = account.withdraw(100.0);

        assertFalse(result);
        assertEquals(1000.0, account.getBalance(), 0.001);
    }


    // ==========================================
    // 3. TRANSFER WHITE-BOX TESTS
    // ==========================================

    @Test
    void testValidTransfer() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 300.0, 1000.0);

        assertTrue(result);
        assertEquals(700.0, source.getBalance(), 0.001);
        assertEquals(800.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferWithZeroAmount() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferWithNegativeAmount() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, -100.0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferExceedingBalance() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 1200.0, 1500.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferExceedingLimit() {
        Account source = new Account("ACC-1001", 2000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 1200.0, 1000.0);

        assertFalse(result);
        assertEquals(2000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferFromSuspendedAccount() {
        Account source = new Account("ACC-1001", 1000.0, "Suspended");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 100.0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferFromClosedAccount() {
        Account source = new Account("ACC-1001", 1000.0, "Closed");
        Account target = new Account("ACC-1002", 500.0, "Verified");

        boolean result = source.transfer(target, 100.0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }

    @Test
    void testTransferToNullAccount() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");

        boolean result = source.transfer(null, 100.0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
    }

    @Test
    void testTransferToClosedAccount() {
        Account source = new Account("ACC-1001", 1000.0, "Verified");
        Account target = new Account("ACC-1002", 500.0, "Closed");

        boolean result = source.transfer(target, 100.0, 1000.0);

        assertFalse(result);
        assertEquals(1000.0, source.getBalance(), 0.001);
        assertEquals(500.0, target.getBalance(), 0.001);
    }


    // ==========================================
    // 4. GETTERS AND SETTERS
    // ==========================================

    @Test
    void testGetAccountNumber() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        assertEquals("ACC-1001", account.getAccountNumber());
    }

    @Test
    void testGetBalance() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        assertEquals(1000.0, account.getBalance(), 0.001);
    }

    @Test
    void testGetStatus() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        assertEquals("Verified", account.getStatus());
    }

    @Test
    void testSetStatus() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");

        account.setStatus("Suspended");

        assertEquals("Suspended", account.getStatus());
    }


    // ==========================================
    // 5. UPDATE STATUS WHITE-BOX TESTS
    // ==========================================

    @Test
    void testVerifyFromUnverified() {
        Account account = new Account("ACC-1001", 1000.0, "Unverified");
        account.updateStatus("Verify");
        assertEquals("Verified", account.getStatus());
    }

    @Test
    void testVerifyFromNonUnverifiedDoesNothing() {
        Account account = new Account("ACC-1001", 1000.0, "Suspended");
        account.updateStatus("Verify");
        assertEquals("Suspended", account.getStatus());
    }

    @Test
    void testViolationFromVerified() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");
        account.updateStatus("Violation");
        assertEquals("Suspended", account.getStatus());
    }

    @Test
    void testViolationFromNonVerifiedDoesNothing() {
        Account account = new Account("ACC-1001", 1000.0, "Unverified");
        account.updateStatus("Violation");
        assertEquals("Unverified", account.getStatus());
    }

    @Test
    void testAdminActionFromAnyStateClosesAccount() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");
        account.updateStatus("AdminAction");
        assertEquals("Closed", account.getStatus());
    }

    @Test
    void testAppealFromSuspended() {
        Account account = new Account("ACC-1001", 1000.0, "Suspended");
        account.updateStatus("Appeal");
        assertEquals("Verified", account.getStatus());
    }

    @Test
    void testAppealFromNonSuspendedDoesNothing() {
        Account account = new Account("ACC-1001", 1000.0, "Closed");
        account.updateStatus("Appeal");
        assertEquals("Closed", account.getStatus());
    }

    @Test
    void testUnknownTriggerDoesNothing() {
        Account account = new Account("ACC-1001", 1000.0, "Verified");
        account.updateStatus("InvalidTrigger");
        assertEquals("Verified", account.getStatus());
    }
}
