package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClientControllerWhiteBoxTest {

    private AccountService accountService;
    private ClientController controller;

    private Account sourceAccount;
    private Account targetAccount;

    @BeforeEach
    void setUp() {

        accountService = new AccountService();

        controller = new ClientController(accountService);

        sourceAccount = new Account(
                "ACC-1001", 2000.0, "Verified"
        );

        targetAccount = new Account(
                "ACC-1002", 500.0, "Verified"
        );

        accountService.addAccount(sourceAccount);
        accountService.addAccount(targetAccount);
    }


    // ==========================================
    // 1. HANDLE DEPOSIT TESTS
    // ==========================================

    @Test
    void testHandleDepositSuccessfully() {

        String result = controller.handleDeposit(
                "ACC-1001", 200.0
        );

        assertEquals("Deposit successful", result);

        assertEquals(
                2200.0,
                sourceAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleDepositWithInvalidAmount() {

        String result = controller.handleDeposit(
                "ACC-1001", -100.0
        );

        assertEquals(
                "Deposit failed: Invalid amount or account closed",
                result
        );

        assertEquals(
                2000.0,
                sourceAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleDepositForNonexistentAccount() {

        String result = controller.handleDeposit(
                "ACC-9999", 200.0
        );

        assertEquals(
                "Deposit failed: Invalid amount or account closed",
                result
        );
    }


    // ==========================================
    // 2. HANDLE WITHDRAWAL TESTS
    // ==========================================

    @Test
    void testHandleWithdrawalSuccessfully() {

        String result = controller.handleWithdrawal(
                "ACC-1001", 500.0
        );

        assertEquals("Withdrawal successful", result);

        assertEquals(
                1500.0,
                sourceAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleWithdrawalWithInsufficientBalance() {

        String result = controller.handleWithdrawal(
                "ACC-1001", 3000.0
        );

        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                result
        );

        assertEquals(
                2000.0,
                sourceAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleWithdrawalFromSuspendedAccount() {

        sourceAccount.setStatus("Suspended");

        String result = controller.handleWithdrawal(
                "ACC-1001", 100.0
        );

        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                result
        );

        assertEquals(
                2000.0,
                sourceAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleWithdrawalForNonexistentAccount() {

        String result = controller.handleWithdrawal(
                "ACC-9999", 100.0
        );

        assertEquals(
                "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount",
                result
        );
    }


    // ==========================================
    // 3. HANDLE TRANSFER TESTS
    // ==========================================

    @Test
    void testHandleTransferSuccessfully() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                300.0
        );

        assertEquals("Transfer successful", result);

        assertEquals(
                1700.0,
                sourceAccount.getBalance(),
                0.001
        );

        assertEquals(
                800.0,
                targetAccount.getBalance(),
                0.001
        );
    }

    @Test
    void testHandleTransferWithMissingSourceAccount() {

        String result = controller.handleTransfer(
                "ACC-9999",
                "ACC-1002",
                100.0
        );

        assertEquals(
                "Transfer failed: Account not found",
                result
        );
    }

    @Test
    void testHandleTransferWithMissingTargetAccount() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-9999",
                100.0
        );

        assertEquals(
                "Transfer failed: Account not found",
                result
        );
    }

    @Test
    void testHandleTransferWithBothAccountsMissing() {

        String result = controller.handleTransfer(
                "ACC-9998",
                "ACC-9999",
                100.0
        );

        assertEquals(
                "Transfer failed: Account not found",
                result
        );
    }

    @Test
    void testHandleTransferWithInvalidAmount() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                -100.0
        );

        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                result
        );

        assertEquals(2000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(500.0, targetAccount.getBalance(), 0.001);
    }

    @Test
    void testHandleTransferExceedingBalance() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                2500.0
        );

        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                result
        );

        assertEquals(2000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(500.0, targetAccount.getBalance(), 0.001);
    }

    @Test
    void testHandleTransferExceedingLimit() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                1001.0
        );

        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                result
        );

        assertEquals(2000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(500.0, targetAccount.getBalance(), 0.001);
    }

    @Test
    void testHandleTransferEqualToLimit() {

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                1000.0
        );

        assertEquals("Transfer successful", result);

        assertEquals(1000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(1500.0, targetAccount.getBalance(), 0.001);
    }

    @Test
    void testHandleTransferFromSuspendedAccount() {

        sourceAccount.setStatus("Suspended");

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                100.0
        );

        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                result
        );

        assertEquals(2000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(500.0, targetAccount.getBalance(), 0.001);
    }

    @Test
    void testHandleTransferToClosedAccount() {

        targetAccount.setStatus("Closed");

        String result = controller.handleTransfer(
                "ACC-1001",
                "ACC-1002",
                100.0
        );

        assertEquals(
                "Transfer failed: Check status, balance, or transfer limit ($1000.0)",
                result
        );

        assertEquals(2000.0, sourceAccount.getBalance(), 0.001);
        assertEquals(500.0, targetAccount.getBalance(), 0.001);
    }

}