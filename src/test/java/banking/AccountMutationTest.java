package banking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

//Mutation testing (Task 1), all of these tests pass on the original code
class AccountMutationTest
{
	//constants for testing
	static final int seed = 1391;

	//Note(a new Random for every test so the values do not change with the order of the tests)
	static int randomamount(int testno, int min, int max)
	{
		Random random = new Random(seed + testno);
		return random.nextInt(max - min + 1) + min;
	}

	static void check(Account account, boolean expected, boolean actual, double balance)
	{
		assertEquals(expected, actual, "return value");
		assertEquals(balance, account.getBalance(), 0.000001, "balance");
	}

	static Account account(String status)
	{
		return new Account("ACC-1391", 1391, status);
	}

	@Test @DisplayName("MUT-T01 valid deposit")
	void mt01()
	{
		int amount = randomamount(1, 1, 1000);
		Account account = account("Verified");
		check(account, true, account.deposit(amount), 1391 + amount);
	}

	@Test @DisplayName("MUT-T02 valid withdrawal")
	void mt02()
	{
		int amount = randomamount(2, 1, 1000);
		Account account = account("Verified");
		check(account, true, account.withdraw(amount), 1391 - amount);
	}

	@Test @DisplayName("MUT-T03 zero deposit")
	void mt03()
	{
		Account account = account("Verified");
		check(account, false, account.deposit(0), 1391);
	}

	@Test @DisplayName("MUT-T04 negative deposit")
	void mt04()
	{
		Account account = account("Verified");
		check(account, false, account.deposit(-randomamount(4, 1, 1000)), 1391);
	}

	@Test @DisplayName("MUT-T05 withdrawal above balance")
	void mt05()
	{
		Account account = account("Verified");
		check(account, false, account.withdraw(randomamount(5, 1392, 3000)), 1391);
	}

	@Test @DisplayName("MUT-T06 withdrawal from Suspended")
	void mt06()
	{
		Account account = account("Suspended");
		check(account, false, account.withdraw(randomamount(6, 1, 1000)), 1391);
	}

	@Test @DisplayName("MUT-T07 deposit on Closed")
	void mt07()
	{
		Account account = account("Closed");
		check(account, false, account.deposit(randomamount(7, 1, 1000)), 1391);
	}

	@Test @DisplayName("MUT-T08 withdrawal from Closed")
	void mt08()
	{
		Account account = account("Closed");
		check(account, false, account.withdraw(randomamount(8, 1, 1000)), 1391);
	}

	@Test @DisplayName("MUT-T09 withdrawal equal to balance")
	void mt09()
	{
		Account account = account("Verified");
		check(account, true, account.withdraw(1391), 0);
	}

	//Added after MUT-07 survived the first run
	@Test @DisplayName("MUT-T10 zero withdrawal")
	void mt10()
	{
		Account account = account("Verified");
		check(account, false, account.withdraw(0), 1391);
	}
}
