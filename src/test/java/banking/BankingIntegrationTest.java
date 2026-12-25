package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/*
 * Integration tests: real ClientController -> AccountService -> Account.
 * Nothing is mocked. The returned message is what the GUI would show.
 */
class BankingIntegrationTest {

    private static final String WITHDRAW_FAIL =
            "Withdrawal failed: Insufficient funds, suspended/closed account, or invalid amount";
    private static final String DEPOSIT_FAIL =
            "Deposit failed: Invalid amount or account closed";
    private static final String TRANSFER_FAIL =
            "Transfer failed: Check status, balance, or transfer limit ($1000.0)";

    private ClientController controller;
    private Account alice;
    private Account bob;

    @BeforeEach
    void setUp() {
        AccountService service = new AccountService();
        controller = new ClientController(service);
        alice = new Account("ACC-1001", 1000.0, "Verified");
        bob = new Account("ACC-1002", 500.0, "Verified");
        service.addAccount(alice);
        service.addAccount(bob);
    }

    private void assertBalances(double expectedAlice, double expectedBob) {
        assertEquals(expectedAlice, alice.getBalance(), 0.001);
        assertEquals(expectedBob, bob.getBalance(), 0.001);
    }

    @Test
    @DisplayName("INT-01 deposit, withdraw and transfer in one session")
    void fullSession() {
        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 200));
        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 300));
        assertEquals("Transfer successful", controller.handleTransfer("ACC-1001", "ACC-1002", 400));
        assertBalances(500, 900);
    }

    @Test
    @DisplayName("INT-02 suspension locks withdraw and transfer but not deposit")
    void suspensionLocksMoneyOut() {
        alice.updateStatus("Violation");

        assertEquals(WITHDRAW_FAIL, controller.handleWithdrawal("ACC-1001", 100));
        assertEquals(TRANSFER_FAIL, controller.handleTransfer("ACC-1001", "ACC-1002", 100));
        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 100));
        assertBalances(1100, 500);
    }

    @Test
    @DisplayName("INT-03 appeal restores transactions")
    void appealRestoresAccess() {
        alice.updateStatus("Violation");
        alice.updateStatus("Appeal");

        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 100));
        assertBalances(900, 500);
    }

    @Test
    @DisplayName("INT-04 closed account rejects everything, even after appeal")
    void closedIsTerminal() {
        alice.updateStatus("AdminAction");
        alice.updateStatus("Appeal");

        assertEquals("Closed", alice.getStatus());
        assertEquals(DEPOSIT_FAIL, controller.handleDeposit("ACC-1001", 100));
        assertEquals(WITHDRAW_FAIL, controller.handleWithdrawal("ACC-1001", 100));
        assertEquals(TRANSFER_FAIL, controller.handleTransfer("ACC-1001", "ACC-1002", 100));
        assertEquals(TRANSFER_FAIL, controller.handleTransfer("ACC-1002", "ACC-1001", 100));
        assertBalances(1000, 500);
    }

    @Test
    @DisplayName("INT-05 received money can be withdrawn by the receiver")
    void receiverCanSpendTransfer() {
        controller.handleTransfer("ACC-1001", "ACC-1002", 1000);

        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1002", 1500));
        assertBalances(0, 0);
    }

    @Test
    @DisplayName("INT-06 failed transfer leaves both accounts unchanged")
    void failedTransferChangesNothing() {
        assertEquals("Transfer failed: Account not found",
                controller.handleTransfer("ACC-1001", "ACC-9999", 100));
        assertEquals(TRANSFER_FAIL, controller.handleTransfer("ACC-1001", "ACC-1002", 1000.01));
        assertBalances(1000, 500);
    }
}