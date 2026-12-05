import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

/**
 * Рабочая задача потока для выполнения серии случайных переводов между счетами.
 */
public class TransferWorker implements Runnable {
    private final Bank bank;
    private final List<Integer> accountIds;
    private final int transfersCount;
    private final int maxAmountRubles;

    private int successCount;
    private int failedCount;

    /**
     * Создает задачу для выполнения случайных переводов.
     *
     * @param bank экземпляр банка
     * @param accountIds список номеров счетов, участвующих в переводах
     * @param transfersCount количество переводов для данного потока
     * @param maxAmountRubles максимальная сумма одного перевода в рублях
     * @throws IllegalArgumentException если переданы некорректные параметры
     */
    public TransferWorker(Bank bank, List<Integer> accountIds, int transfersCount, int maxAmountRubles) {
        if (bank == null) {
            throw new IllegalArgumentException("Банк не может быть null");
        }
        if (accountIds == null || accountIds.size() < 2) {
            throw new IllegalArgumentException("Для переводов нужно минимум 2 счета");
        }
        if (transfersCount <= 0 || maxAmountRubles <= 0 || maxAmountRubles > 1_000_000) {
            throw new IllegalArgumentException("Некорректные параметры генерации переводов");
        }
        this.bank = bank;
        this.accountIds = accountIds;
        this.transfersCount = transfersCount;
        this.maxAmountRubles = maxAmountRubles;
    }

    @Override
    public void run() {
        Random random = new Random();
        int size = accountIds.size();
        int maxCents = maxAmountRubles * 100;

        for (int i = 0; i < transfersCount; i++) {
            int fromIndex = random.nextInt(size);
            int toIndex = random.nextInt(size);
            while (toIndex == fromIndex) {
                toIndex = random.nextInt(size);
            }

            int fromId = accountIds.get(fromIndex);
            int toId = accountIds.get(toIndex);
            int randomCents = 1 + random.nextInt(maxCents);
            BigDecimal amount = BigDecimal.valueOf(randomCents, 2);

            boolean ok = bank.transfer(fromId, toId, amount);
            if (ok) {
                successCount++;
            } else {
                failedCount++;
            }
        }
    }

    public int getSuccessCount() {
        return successCount;
    }

    public int getFailedCount() {
        return failedCount;
    }
}
