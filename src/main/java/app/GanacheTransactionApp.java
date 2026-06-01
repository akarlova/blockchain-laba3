package app;

import org.web3j.crypto.Credentials;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.response.EthGetTransactionReceipt;
import org.web3j.protocol.core.methods.response.EthSendTransaction;
import org.web3j.protocol.http.HttpService;
import org.web3j.tx.RawTransactionManager;
import org.web3j.utils.Convert;

import java.math.BigDecimal;
import java.math.BigInteger;

public class GanacheTransactionApp {

    private static final String GANACHE_URL = "http://127.0.0.1:7545";

    private static final String ACCOUNT_A_PRIVATE_KEY = "0xbb6e8298e277f2afda766f9bece8dcc3ffeb3fa252e251d9690855c253b04114";
    private static final String ACCOUNT_A_ADDRESS = "0x79c9465652cF534f3906dF6cB2B1e826F4ce0F57";
    private static final String ACCOUNT_B_ADDRESS = "0x8b4e1a76c96A5Df04D51Aba6e3F90FAA0571062F";

    public static void main(String[] args) throws Exception {
        Web3j web3j = Web3j.build(new HttpService(GANACHE_URL));

        Credentials credentials = Credentials.create(ACCOUNT_A_PRIVATE_KEY);

        RawTransactionManager transactionManager = new RawTransactionManager(
                web3j,
                credentials
        );

        BigInteger gasPrice = web3j.ethGasPrice()
                .send()
                .getGasPrice();

        BigInteger gasLimit = BigInteger.valueOf(21000);

        BigInteger value = Convert.toWei("1", Convert.Unit.ETHER).toBigInteger();

        BigDecimal balanceABefore = getBalanceInEth(web3j, ACCOUNT_A_ADDRESS);
        BigDecimal balanceBBefore = getBalanceInEth(web3j, ACCOUNT_B_ADDRESS);

        System.out.println("=== Balances before transaction ===");
        System.out.println("Account A: " + balanceABefore + " ETH");
        System.out.println("Account B: " + balanceBBefore + " ETH");

        EthSendTransaction transaction = transactionManager.sendTransaction(
                gasPrice,
                gasLimit,
                ACCOUNT_B_ADDRESS,
                "",
                value
        );

        String transactionHash = transaction.getTransactionHash();

        if (transaction.hasError()) {
            System.out.println("Transaction failed:");
            System.out.println(transaction.getError().getMessage());
            return;
        }

        System.out.println();
        System.out.println("Transaction hash: " + transactionHash);

        EthGetTransactionReceipt receiptResponse;
        while (true) {
            receiptResponse = web3j.ethGetTransactionReceipt(transactionHash).send();

            if (receiptResponse.getTransactionReceipt().isPresent()) {
                break;
            }

            Thread.sleep(1000);
        }

        var receipt = receiptResponse.getTransactionReceipt().get();

        BigInteger gasUsed = receipt.getGasUsed();
        BigInteger transactionFeeWei = gasUsed.multiply(gasPrice);
        BigDecimal transactionFeeEth = Convert.fromWei(
                new BigDecimal(transactionFeeWei),
                Convert.Unit.ETHER
        );

        BigDecimal balanceAAfter = getBalanceInEth(web3j, ACCOUNT_A_ADDRESS);
        BigDecimal balanceBAfter = getBalanceInEth(web3j, ACCOUNT_B_ADDRESS);

        System.out.println();
        System.out.println("=== Transaction result ===");
        System.out.println("Status: " + receipt.getStatus());
        System.out.println("Block number: " + receipt.getBlockNumber());
        System.out.println("From: " + ACCOUNT_A_ADDRESS);
        System.out.println("To: " + ACCOUNT_B_ADDRESS);
        System.out.println("Value: 1 ETH");
        System.out.println("Gas limit: " + gasLimit);
        System.out.println("Gas used: " + gasUsed);
        System.out.println("Gas price: " + gasPrice + " wei");
        System.out.println("Transaction fee: " + transactionFeeEth + " ETH");

        System.out.println();
        System.out.println("=== Balances after transaction ===");
        System.out.println("Account A: " + balanceAAfter + " ETH");
        System.out.println("Account B: " + balanceBAfter + " ETH");

        web3j.shutdown();
    }

    private static BigDecimal getBalanceInEth(Web3j web3j, String address) throws Exception {
        BigInteger balanceWei = web3j.ethGetBalance(
                        address,
                        DefaultBlockParameterName.LATEST
                )
                .send()
                .getBalance();

        return Convert.fromWei(new BigDecimal(balanceWei), Convert.Unit.ETHER);
    }
}
