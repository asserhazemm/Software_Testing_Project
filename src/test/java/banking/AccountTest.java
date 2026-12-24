package banking;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

//Black box tests
//Note(the expected values come from the specification not from the code, so the tests that find a bug will fail)
class AccountTest
{
	//Testcase struct
	//Note(when using it inside a function use it by the name testcase)
	static class Testcase
	{
		String id;
		String function;
		String status;
		double balance;
		double amount;
		boolean expected;

		Testcase(String id, String function, String status, double balance, double amount, boolean expected)
		{
			this.id = id;
			this.function = function;
			this.status = status;
			this.balance = balance;
			this.amount = amount;
			this.expected = expected;
		}
	}

	//constants for testing
	static final int seed = 1391;
	static final int testsno = 39;
	static final double limit = 1000;

	static Random random = new Random(seed);
	static Testcase[] testcases = new Testcase[testsno];
	static int testsno1 = 0;
	static List<String> results = new ArrayList<>();

	//returns a random whole number from min to max (both included)
	static int randomamount(int min, int max)
	{
		return random.nextInt(max - min + 1) + min;
	}

	static void add(String function, String status, double balance, double amount, boolean expected)
	{
		String id = String.format("BB-%02d", testsno1 + 1);
		testcases[testsno1] = new Testcase(id, function, status, balance, amount, expected);
		testsno1++;
	}

	//Note(boundary values are fixed, only the values in the middle of a partition are random)
	static
	{
		//deposit
		add("deposit", "Verified", randomamount(100, 5000), randomamount(1, 1000), true);
		add("deposit", "Verified", randomamount(100, 5000), 0.01, true);
		add("deposit", "Verified", randomamount(100, 5000), 0, false);
		add("deposit", "Verified", randomamount(100, 5000), -0.01, false);
		add("deposit", "Verified", randomamount(100, 5000), -randomamount(1, 1000), false);
		add("deposit", "Closed", randomamount(100, 5000), randomamount(1, 1000), false);
		add("deposit", "Suspended", randomamount(100, 5000), randomamount(1, 1000), true);
		add("deposit", "Unverified", randomamount(100, 5000), randomamount(1, 1000), false);
		add("deposit", "Verified", randomamount(100, 5000), Double.NaN, false);

		//withdraw
		add("withdraw", "Verified", randomamount(1000, 5000), randomamount(1, 999), true);
		double balance = randomamount(100, 5000);
		add("withdraw", "Verified", balance, balance, true);
		balance = randomamount(100, 5000);
		add("withdraw", "Verified", balance, balance + 0.01, false);
		add("withdraw", "Verified", randomamount(100, 5000), 0, false);
		add("withdraw", "Verified", randomamount(100, 5000), -randomamount(1, 1000), false);
		add("withdraw", "Suspended", randomamount(1000, 5000), randomamount(1, 999), false);
		add("withdraw", "Closed", randomamount(1000, 5000), randomamount(1, 999), false);
		add("withdraw", "Unverified", randomamount(1000, 5000), randomamount(1, 999), false);

		//transfer
		add("transfer", "Verified", randomamount(1500, 5000), limit, true);
		add("transfer", "Verified", randomamount(1500, 5000), limit + 0.01, false);
		//BB-20 transfers this amount twice in the same day
		add("daily", "Verified", randomamount(2000, 5000), randomamount(501, 900), false);
		add("transfer", "Unverified", randomamount(1000, 5000), randomamount(1, 999), false);
		add("closedtarget", "Verified", randomamount(1000, 5000), randomamount(1, 999), false);
		add("nulltarget", "Verified", randomamount(1000, 5000), randomamount(1, 999), false);
		add("transfer", "Verified", randomamount(100, 5000), 0, false);
		add("transfer", "Verified", randomamount(100, 5000), -0.01, false);
		add("transfer", "Verified", randomamount(100, 5000), 0.01, true);
		balance = randomamount(100, 999);
		add("transfer", "Verified", balance, balance, true);
		balance = randomamount(100, 999);
		add("transfer", "Verified", balance, balance + 0.01, false);
		add("transfer", "Suspended", randomamount(1000, 5000), randomamount(1, 999), false);
		add("transfer", "Closed", randomamount(1000, 5000), randomamount(1, 999), false);
		add("message", "Verified", randomamount(2000, 5000), randomamount(1001, 1500), false);

		//added after the review (not a number, the missing boundaries and a Suspended target)
		add("withdraw", "Verified", randomamount(100, 5000), Double.NaN, false);
		add("transfer", "Verified", randomamount(100, 5000), Double.NaN, false);
		add("withdraw", "Verified", randomamount(100, 5000), -0.01, false);
		add("withdraw", "Verified", randomamount(100, 5000), 0.01, true);
		balance = randomamount(100, 5000);
		add("withdraw", "Verified", balance, balance - 0.01, true);
		add("transfer", "Verified", randomamount(1500, 5000), limit - 0.01, true);
		balance = randomamount(100, 999);
		add("transfer", "Verified", balance, balance - 0.01, true);
		add("suspendedtarget", "Verified", randomamount(1000, 5000), randomamount(1, 999), true);
	}

	static String targetstatus(String function)
	{
		if (function.equals("closedtarget"))
			return "Closed";
		if (function.equals("suspendedtarget"))
			return "Suspended";
		return "Verified";
	}

	static void run(Testcase testcase)
	{
		Account source = new Account("ACC-1391", testcase.balance, testcase.status);
		Account target = new Account("ACC-2026", 500, targetstatus(testcase.function));
		AccountService service = new AccountService();
		service.addAccount(source);
		service.addAccount(target);
		ClientController controller = new ClientController(service);

		double sourceexpected = testcase.balance;
		double targetexpected = 500;
		boolean actual = false;

		if (testcase.function.equals("deposit"))
		{
			actual = source.deposit(testcase.amount);
			if (testcase.expected)
				sourceexpected += testcase.amount;
		}
		else if (testcase.function.equals("withdraw"))
		{
			actual = source.withdraw(testcase.amount);
			if (testcase.expected)
				sourceexpected -= testcase.amount;
		}
		else if (testcase.function.equals("daily"))
		{
			controller.handleTransfer("ACC-1391", "ACC-2026", testcase.amount);
			actual = controller.handleTransfer("ACC-1391", "ACC-2026", testcase.amount).equals("Transfer successful");
			//only the first transfer is allowed
			sourceexpected -= testcase.amount;
			targetexpected += testcase.amount;
		}
		else if (testcase.function.equals("message"))
		{
			String message = controller.handleTransfer("ACC-1391", "ACC-2026", testcase.amount);
			assertEquals("Transfer failed: Check status, balance, or transfer limit ($1,000.00)", message);
		}
		else
		{
			actual = source.transfer(testcase.function.equals("nulltarget") ? null : target, testcase.amount, limit);
			if (testcase.expected)
			{
				sourceexpected -= testcase.amount;
				targetexpected += testcase.amount;
			}
		}

		assertEquals(testcase.expected, actual, "return value");
		assertEquals(sourceexpected, source.getBalance(), 0.000001, "source balance");
		assertEquals(targetexpected, target.getBalance(), 0.000001, "target balance");
	}

	@TestFactory
	List<DynamicTest> blackbox()
	{
		List<DynamicTest> tests = new ArrayList<>();
		for (int i = 0; i < testsno1; i++)
		{
			Testcase testcase = testcases[i];
			String name = String.format("%s %s %s balance=%.2f amount=%.2f",
				testcase.id, testcase.function, testcase.status, testcase.balance, testcase.amount);
			tests.add(DynamicTest.dynamicTest(name, () ->
			{
				try
				{
					run(testcase);
					results.add(name + " PASS");
				}
				catch (AssertionError error)
				{
					results.add(name + " FAIL");
					throw error;
				}
			}));
		}
		return tests;
	}

	//Output for testing
	@AfterAll
	static void output()
	{
		for (int i = 0; i < results.size(); i++)
			System.out.println(results.get(i));
	}
}
