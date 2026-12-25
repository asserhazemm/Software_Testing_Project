package banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/*
 * Mock tests: the collaborators are fakes, so only the controller's own
 * logic and the calls it makes are checked.
 */
class ClientControllerMockTest {

    private AccountService service;
    private ClientController controller;

    @BeforeEach
    void setUp() {
        service = mock(AccountService.class);
        controller = new ClientController(service);
    }

    @Test
    @DisplayName("INT-07 deposit is delegated to the service once")
    void depositDelegates() {
        when(service.processDeposit("ACC-1001", 50.0)).thenReturn(true);

        assertEquals("Deposit successful", controller.handleDeposit("ACC-1001", 50.0));

        verify(service).processDeposit("ACC-1001", 50.0);
        verifyNoMoreInteractions(service);
    }

    @Test
    @DisplayName("INT-08 service refusal becomes the deposit error message")
    void depositFailureMessage() {
        when(service.processDeposit("ACC-1001", 50.0)).thenReturn(false);

        assertEquals("Deposit failed: Invalid amount or account closed",
                controller.handleDeposit("ACC-1001", 50.0));
    }

    @Test
    @DisplayName("INT-09 withdrawal is delegated to the service once")
    void withdrawalDelegates() {
        when(service.processWithdrawal("ACC-1001", 50.0)).thenReturn(true);

        assertEquals("Withdrawal successful", controller.handleWithdrawal("ACC-1001", 50.0));

        verify(service).processWithdrawal("ACC-1001", 50.0);
        verifyNoMoreInteractions(service);
    }

    @Test
    @DisplayName("INT-10 transfer passes the 1000.0 limit to the source account")
    void transferPassesLimit() {
        Account source = mock(Account.class);
        Account target = mock(Account.class);
        when(service.findAccount("ACC-1001")).thenReturn(source);
        when(service.findAccount("ACC-1002")).thenReturn(target);
        when(source.transfer(target, 250.0, 1000.0)).thenReturn(true);

        assertEquals("Transfer successful",
                controller.handleTransfer("ACC-1001", "ACC-1002", 250.0));

        verify(source).transfer(target, 250.0, 1000.0);
    }

    @Test
    @DisplayName("INT-11 no transfer is attempted when the target is missing")
    void missingTargetStopsTransfer() {
        Account source = mock(Account.class);
        when(service.findAccount("ACC-1001")).thenReturn(source);
        when(service.findAccount("ACC-9999")).thenReturn(null);

        assertEquals("Transfer failed: Account not found",
                controller.handleTransfer("ACC-1001", "ACC-9999", 250.0));

        verifyNoInteractions(source);
    }
}