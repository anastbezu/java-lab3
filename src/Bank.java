import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Модель банка, управляющая счетами, потокобезопасными операциями и журналом транзакций.
 */
public class Bank {
    private final Map<Integer, Account> accounts = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    private int nextAccountId = 1;
    private int nextTransactionId = 1;

    /**
     * Создает новый счет с указанным начальным балансом.
     *
     * @param ownerName имя владельца счета
     * @param initialBalance начальный баланс (неотрицательный)
     * @return созданный счет
     * @throws IllegalArgumentException если имя пустое или баланс некорректен
     */
    public Account createAccount(String ownerName, BigDecimal initialBalance) {
        if (initialBalance == null || initialBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        BigDecimal normalized = normalizeAmount(initialBalance);

        Account account;
        synchronized (accounts) {
            int id = nextAccountId;
            nextAccountId++;
            account = new Account(id, ownerName, normalized);
            accounts.put(id, account);
        }

        if (normalized.compareTo(BigDecimal.ZERO) > 0) {
            addTransaction(TransactionType.DEPOSIT, null, account.getId(),
                    normalized, true, "Начальный взнос при открытии счета");
        }
        return account;
    }

    /**
     * Возвращает счет по его номеру.
     *
     * @param accountId номер счета
     * @return найденный счет
     * @throws IllegalArgumentException если счет не найден
     */
    public Account getAccount(int accountId) {
        synchronized (accounts) {
            Account account = accounts.get(accountId);
            if (account == null) {
                throw new IllegalArgumentException("Счет #" + accountId + " не найден");
            }
            return account;
        }
    }

    /**
     * Возвращает копию списка всех счетов, отсортированную по номеру.
     *
     * @return список всех счетов банка
     */
    public List<Account> getAllAccounts() {
        List<Account> result;
        synchronized (accounts) {
            result = new ArrayList<>(accounts.values());
        }
        Collections.sort(result);
        return result;
    }

    /**
     * Пополняет указанный счет и фиксирует операцию в журнале.
     *
     * @param accountId номер счета
     * @param amount сумма пополнения
     * @return true, если операция выполнена успешно, false - если счет заблокирован
     * @throws IllegalArgumentException если счет не найден или сумма некорректна
     */
    public boolean deposit(int accountId, BigDecimal amount) {
        BigDecimal normalized = validatePositiveAmount(amount);
        Account account = getAccount(accountId);

        boolean success;
        String comment;
        synchronized (account) {
            if (account.isBlocked()) {
                success = false;
                comment = "Счет заблокирован";
            } else {
                account.deposit(normalized);
                success = true;
                comment = "Пополнение выполнено";
            }
        }

        addTransaction(TransactionType.DEPOSIT, null, accountId, normalized, success, comment);
        return success;
    }

    /**
     * Снимает средства со счета и фиксирует операцию в журнале.
     *
     * @param accountId номер счета
     * @param amount сумма снятия
     * @return true, если снятие выполнено, false - если недостаточно средств или счет заблокирован
     * @throws IllegalArgumentException если счет не найден или сумма некорректна
     */
    public boolean withdraw(int accountId, BigDecimal amount) {
        BigDecimal normalized = validatePositiveAmount(amount);
        Account account = getAccount(accountId);

        boolean success;
        String comment;
        synchronized (account) {
            if (account.isBlocked()) {
                success = false;
                comment = "Счет заблокирован";
            } else if (account.getBalance().compareTo(normalized) < 0) {
                success = false;
                comment = "Недостаточно средств";
            } else {
                account.withdraw(normalized);
                success = true;
                comment = "Снятие выполнено";
            }
        }

        addTransaction(TransactionType.WITHDRAW, accountId, null, normalized, success, comment);
        return success;
    }

    /**
     * Выполняет потокобезопасный перевод между двумя счетами.
     * Блокировки счетов всегда захватываются в порядке возрастания их идентификаторов,
     * что исключает возникновение взаимной блокировки (deadlock).
     *
     * @param fromAccountId номер счета отправителя
     * @param toAccountId номер счета получателя
     * @param amount сумма перевода
     * @return true, если перевод выполнен, false - если недостаточно средств или один из счетов заблокирован
     * @throws IllegalArgumentException если счета совпадают, не найдены или сумма некорректна
     */
    public boolean transfer(int fromAccountId, int toAccountId, BigDecimal amount) {
        if (fromAccountId == toAccountId) {
            throw new IllegalArgumentException("Нельзя перевести средства на тот же самый счет");
        }
        BigDecimal normalized = validatePositiveAmount(amount);

        Account fromAccount = getAccount(fromAccountId);
        Account toAccount = getAccount(toAccountId);

        Account firstLock;
        Account secondLock;
        if (fromAccount.getId() < toAccount.getId()) {
            firstLock = fromAccount;
            secondLock = toAccount;
        } else {
            firstLock = toAccount;
            secondLock = fromAccount;
        }

        boolean success;
        String comment;
        synchronized (firstLock) {
            synchronized (secondLock) {
                if (fromAccount.isBlocked()) {
                    success = false;
                    comment = "Счет отправителя заблокирован";
                } else if (toAccount.isBlocked()) {
                    success = false;
                    comment = "Счет получателя заблокирован";
                } else if (fromAccount.getBalance().compareTo(normalized) < 0) {
                    success = false;
                    comment = "Недостаточно средств";
                } else {
                    fromAccount.withdraw(normalized);
                    toAccount.deposit(normalized);
                    success = true;
                    comment = "Перевод выполнен";
                }
            }
        }

        addTransaction(TransactionType.TRANSFER, fromAccountId, toAccountId, normalized, success, comment);
        return success;
    }

    /**
     * Блокирует или разблокирует указанный счет.
     *
     * @param accountId номер счета
     * @param blocked новый статус блокировки
     * @throws IllegalArgumentException если счет не найден
     */
    public void setAccountBlocked(int accountId, boolean blocked) {
        Account account = getAccount(accountId);
        account.setBlocked(blocked);
    }

    /**
     * Вычисляет общую сумму денежных средств на всех счетах банка.
     *
     * @return суммарный баланс всех счетов
     */
    public BigDecimal getTotalBalance() {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        List<Account> snapshot = getAllAccounts();
        for (Account account : snapshot) {
            total = total.add(account.getBalance());
        }
        return total;
    }

    /**
     * Возвращает копию полного журнала транзакций.
     *
     * @return список всех транзакций
     */
    public List<Transaction> getAllTransactions() {
        synchronized (transactions) {
            return new ArrayList<>(transactions);
        }
    }

    /**
     * Возвращает список всех транзакций, связанных с конкретным счетом.
     *
     * @param accountId номер счета
     * @return список транзакций по счету
     * @throws IllegalArgumentException если счет не найден
     */
    public List<Transaction> getTransactionsByAccount(int accountId) {
        getAccount(accountId);
        List<Transaction> filtered = new ArrayList<>();
        synchronized (transactions) {
            for (Transaction transaction : transactions) {
                if (transaction.involvesAccount(accountId)) {
                    filtered.add(transaction);
                }
            }
        }
        return filtered;
    }

    /**
     * Запускает многопоточную симуляцию случайных переводов между существующими счетами.
     *
     * @param threadCount количество рабочих потоков
     * @param totalTransfers общее количество случайных переводов
     * @param maxAmountRubles максимальная сумма одного перевода в рублях
     * @return итоговая статистика симуляции и проверка сохранения общей суммы
     * @throws InterruptedException если ожидание завершения потоков было прервано
     * @throws IllegalArgumentException если переданы некорректные параметры симуляции
     * @throws IllegalStateException если в банке меньше двух счетов
     */
    public SimulationResult runRandomTransfers(int threadCount, int totalTransfers, int maxAmountRubles)
            throws InterruptedException {
        if (threadCount <= 0) {
            throw new IllegalArgumentException("Количество потоков должно быть больше нуля");
        }
        if (totalTransfers <= 0) {
            throw new IllegalArgumentException("Количество переводов должно быть больше нуля");
        }
        if (maxAmountRubles <= 0 || maxAmountRubles > 1_000_000) {
            throw new IllegalArgumentException("Максимальная сумма перевода должна быть от 1 до 1 000 000 руб.");
        }

        List<Account> allAccounts = getAllAccounts();
        if (allAccounts.size() < 2) {
            throw new IllegalStateException("Для симуляции переводов нужно минимум 2 счета");
        }

        List<Integer> accountIds = new ArrayList<>();
        for (Account account : allAccounts) {
            accountIds.add(account.getId());
        }

        BigDecimal totalBefore = getTotalBalance();
        long startTime = System.currentTimeMillis();

        int actualThreadCount = Math.min(threadCount, totalTransfers);
        int baseTransfers = totalTransfers / actualThreadCount;
        int remainder = totalTransfers % actualThreadCount;

        TransferWorker[] workers = new TransferWorker[actualThreadCount];
        Thread[] threads = new Thread[actualThreadCount];

        for (int i = 0; i < actualThreadCount; i++) {
            int countForThread = baseTransfers + (i < remainder ? 1 : 0);
            workers[i] = new TransferWorker(this, accountIds, countForThread, maxAmountRubles);
            threads[i] = new Thread(workers[i], "TransferThread-" + (i + 1));
            threads[i].start();
        }

        for (int i = 0; i < actualThreadCount; i++) {
            threads[i].join();
        }

        long durationMs = System.currentTimeMillis() - startTime;
        BigDecimal totalAfter = getTotalBalance();

        int successCount = 0;
        int failedCount = 0;
        for (int i = 0; i < actualThreadCount; i++) {
            successCount += workers[i].getSuccessCount();
            failedCount += workers[i].getFailedCount();
        }

        return new SimulationResult(
                actualThreadCount,
                totalTransfers,
                successCount,
                failedCount,
                totalBefore,
                totalAfter,
                durationMs
        );
    }

    private void addTransaction(TransactionType type,
                                Integer fromAccountId,
                                Integer toAccountId,
                                BigDecimal amount,
                                boolean success,
                                String comment) {
        synchronized (transactions) {
            int id = nextTransactionId;
            nextTransactionId++;
            Transaction transaction = new Transaction(
                    id,
                    type,
                    fromAccountId,
                    toAccountId,
                    amount,
                    LocalDateTime.now(),
                    success,
                    comment
            );
            transactions.add(transaction);
        }
    }

    private BigDecimal validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        return normalizeAmount(amount);
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Сумма не может содержать больше 2 знаков после запятой");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
