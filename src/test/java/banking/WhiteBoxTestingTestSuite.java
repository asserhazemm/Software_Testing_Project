package banking;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

/* Executes all white-box, integration and mock tests */
@Suite
@SelectClasses({

        AccountWhiteBoxTest.class,
        TransactionProcessorTest.class,
        AccountServiceWhiteBoxTest.class,
        ClientControllerWhiteBoxTest.class,
        BankingIntegrationTest.class,
        ClientControllerMockTest.class

})
public class WhiteBoxTestingTestSuite {

}