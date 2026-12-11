package banking;

/**
 * TDD feature: Client Credit Score Check (guidelines section 7).
 *
 * <p>Decides whether a client may make a transaction, based on the account
 * status, the client's credit score and the transaction amount. The rules are
 * checked in this order:</p>
 * <ol>
 *   <li>Only a {@code "Verified"} account may transact (Closed, Suspended,
 *       Unverified or null are denied, whatever the score).</li>
 *   <li>The credit score must be between 300 and 850, otherwise an
 *       {@link IllegalArgumentException} is thrown.</li>
 *   <li>The amount must be greater than zero (zero, negative and NaN are denied).</li>
 *   <li>A high-value request (above $500.00) needs a score of at least 600.</li>
 * </ol>
 *
 * <p>The method returns {@code boolean}, so the reason for the last decision is
 * kept in this object and can be read with {@link #getLastMessage()}.</p>
 */
public class CreditScoreChecker {

    // ----- Business limits -----
    static final int MIN_CREDIT_SCORE = 300;
    static final int MAX_CREDIT_SCORE = 850;
    static final int HIGH_VALUE_MIN_SCORE = 600;
    static final double HIGH_VALUE_THRESHOLD = 500.00;

    private static final String ALLOWED_STATUS = "Verified";

    // ----- Messages -----
    static final String MSG_INVALID_SCORE =
            "Invalid credit score. Score must be between 300 and 850.";
    static final String MSG_LOW_SCORE =
            "Transaction denied: Credit score below 600 threshold for high-value requests.";
    static final String MSG_STATUS_DENIED =
            "Transaction denied: Account is not Verified.";
    static final String MSG_INVALID_AMOUNT =
            "Transaction denied: Amount must be greater than zero.";
    static final String MSG_APPROVED = "Transaction approved.";

    private String lastMessage = "";

    /**
     * Runs the credit score check.
     *
     * @param creditScore   client credit score, valid range 300-850
     * @param amount        transaction amount in dollars
     * @param accountStatus account status, e.g. "Verified", "Suspended", "Closed"
     * @return {@code true} if the transaction is permitted, {@code false} otherwise
     * @throws IllegalArgumentException if the account is Verified and the score is outside 300-850
     */
    public boolean checkCredit(int creditScore, double amount, String accountStatus) {
        if (!isStatusAllowed(accountStatus)) {
            return deny(MSG_STATUS_DENIED);
        }
        validateScoreRange(creditScore);
        if (!isPositive(amount)) {
            return deny(MSG_INVALID_AMOUNT);
        }
        if (isHighValue(amount) && creditScore < HIGH_VALUE_MIN_SCORE) {
            return deny(MSG_LOW_SCORE);
        }
        lastMessage = MSG_APPROVED;
        return true;
    }

    /** Returns the reason for the most recent decision ("" before the first check). */
    public String getLastMessage() {
        return lastMessage;
    }

    // ----- Helpers: one per rule -----

    private boolean isStatusAllowed(String accountStatus) {
        // Constant first, so a null status gives false instead of a NullPointerException.
        return ALLOWED_STATUS.equals(accountStatus);
    }

    private void validateScoreRange(int creditScore) {
        if (creditScore < MIN_CREDIT_SCORE || creditScore > MAX_CREDIT_SCORE) {
            throw new IllegalArgumentException(MSG_INVALID_SCORE);
        }
    }

    private boolean isPositive(double amount) {
        // Written as "amount > 0" (not "amount <= 0" negated) so NaN is also rejected:
        // every comparison with NaN is false.
        return amount > 0;
    }

    private boolean isHighValue(double amount) {
        return amount > HIGH_VALUE_THRESHOLD;
    }

    private boolean deny(String reason) {
        lastMessage = reason;
        return false;
    }
}
