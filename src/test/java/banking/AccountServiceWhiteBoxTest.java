package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountServiceWhiteBoxTest {

    private AccountService accountService;
    private Account account1;
    private Account account2;

    @BeforeEach
    void setUp() {
        accountService = new AccountService();

        account1 = new Account(
                "ACC-1001", 1000.0, "Verified"
        );

        account2 = new Account(
                "ACC-1002", 500.0, "Verified"
        );
    }


    // ==========================================
    // 1. ADD ACCOUNT TESTS
    // ==========================================

    @Test
    void testAddAccount() {

        accountService.addAccount(account1);

        Account result = accountService.findAccount("ACC-1001");

        assertNotNull(result);
        assertEquals("ACC-1001", result.getAccountNumber());
    }

    @Test
    void testAddMultipleAccounts() {

        accountService.addAccount(account1);
        accountService.addAccount(account2);

        assertNotNull(accountService.findAccount("ACC-1001"));
        assertNotNull(accountService.findAccount("ACC-1002"));
    }


    // ==========================================
    // 2. FIND ACCOUNT TESTS
    // ==========================================

    @Test
    void testFindAccountInEmptyList() {

        Account result = accountService.findAccount("ACC-1001");

        assertNull(result);
    }

    @Test
    void testFindFirstAccount() {

        accountService.addAccount(account1);
        accountService.addAccount(account2);

        Account result = accountService.findAccount("ACC-1001");

        assertNotNull(result);
        assertEquals("ACC-1001", result.getAccountNumber());
    }

    @Test
    void testFindAccountOnLaterIteration() {

        accountService.addAccount(account1);
        accountService.addAccount(account2);

        Account result = accountService.findAccount("ACC-1002");

        assertNotNull(result);
        assertEquals("ACC-1002", result.getAccountNumber());
    }

    @Test
    void testFindNonexistentAccount() {

        accountService.addAccount(account1);
        accountService.addAccount(account2);

        Account result = accountService.findAccount("ACC-9999");

        assertNull(result);
    }


    // ==========================================
    // 3. PROCESS DEPOSIT TESTS
    // ==========================================

    @Test
    void testProcessDepositSuccessfully() {

        accountService.addAccount(account1);

        boolean result = accountService.processDeposit(
                "ACC-1001", 200.0
        );

        assertTrue(result);
        assertEquals(1200.0, account1.getBalance(), 0.001);
    }

    @Test
    void testProcessDepositWithInvalidAmount() {

        accountService.addAccount(account1);

        boolean result = accountService.processDeposit(
                "ACC-1001", -100.0
        );

        assertFalse(result);
        assertEquals(1000.0, account1.getBalance(), 0.001);
    }

    @Test
    void testProcessDepositForNonexistentAccount() {

        boolean result = accountService.processDeposit(
                "ACC-9999", 200.0
        );

        assertFalse(result);
    }


    // ==========================================
    // 4. PROCESS WITHDRAWAL TESTS
    // ==========================================

    @Test
    void testProcessWithdrawalSuccessfully() {

        accountService.addAccount(account1);

        boolean result = accountService.processWithdrawal(
                "ACC-1001", 300.0
        );

        assertTrue(result);
        assertEquals(700.0, account1.getBalance(), 0.001);
    }

    @Test
    void testProcessWithdrawalWithInsufficientBalance() {

        accountService.addAccount(account1);

        boolean result = accountService.processWithdrawal(
                "ACC-1001", 1500.0
        );

        assertFalse(result);
        assertEquals(1000.0, account1.getBalance(), 0.001);
    }

    @Test
    void testProcessWithdrawalForNonexistentAccount() {

        boolean result = accountService.processWithdrawal(
                "ACC-9999", 100.0
        );

        assertFalse(result);
    }

    @Test
    void testProcessWithdrawalFromSuspendedAccount() {

        Account suspendedAccount = new Account(
                "ACC-1003", 1000.0, "Suspended"
        );

        accountService.addAccount(suspendedAccount);

        boolean result = accountService.processWithdrawal(
                "ACC-1003", 100.0
        );

        assertFalse(result);
        assertEquals(1000.0, suspendedAccount.getBalance(), 0.001);
    }

}
