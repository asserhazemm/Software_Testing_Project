package banking;

/**
 * TDD feature: Client Credit Score Check (guidelines section 7).
 *
 * GREEN VERSION: the simplest code that makes all tests pass.
 */
public class CreditScoreChecker {

    private String lastMessage = "";

    public boolean checkCredit(int creditScore, double amount, String accountStatus) {
        if (!"Verified".equals(accountStatus)) {
            lastMessage = "Transaction denied: Account is not Verified.";
            return false;
        }
        if (creditScore < 300 || creditScore > 850) {
            throw new IllegalArgumentException("Invalid credit score. Score must be between 300 and 850.");
        }
        if (!(amount > 0)) {
            lastMessage = "Transaction denied: Amount must be greater than zero.";
            return false;
        }
        if (amount > 500.00 && creditScore < 600) {
            lastMessage = "Transaction denied: Credit score below 600 threshold for high-value requests.";
            return false;
        }
        lastMessage = "Transaction approved.";
        return true;
    }

    public String getLastMessage() {
        return lastMessage;
    }
}
