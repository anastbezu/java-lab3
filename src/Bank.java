import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Банк: хранит счета, выполняет потокобезопасные операции, ведет журнал и запускает симуляцию переводов.
 */
public class Bank {
    private final Map<Integer, Account> accounts = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    private int nextAccountId = 1;
    private int nextTransactionId = 1;

    /**
     * Создает счет с начальным балансом в копейках и возвращает его.
     */
    public Account createAccount(String ownerName, long initialBalanceCents) {
        Account account;
        synchronized (accounts) {
            int id = nextAccountId;
            account = new Account(id, ownerName, initialBalanceCents);
            nextAccountId++;
            accounts.put(id, account);
        }
        if (initialBalanceCents > 0) {
            recordTransaction("Пополнение", 0, account.getId(), initialBalanceCents, true, "начальный взнос");
        }
        return account;
    }

    public Account getAccount(int accountId) {
        synchronized (accounts) {
            Account account = accounts.get(accountId);
            if (account == null) {
                throw new IllegalArgumentException("Счет #" + accountId + " не найден");
            }
            return account;
        }
    }

    public List<Account> getAllAccounts() {
        List<Account> list;
        synchronized (accounts) {
            list = new ArrayList<>(accounts.values());
        }
        Collections.sort(list);
        return list;
    }

    /**
     * Пополняет счет и записывает операцию в журнал.
     */
    public boolean deposit(int accountId, long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        Account account = getAccount(accountId);
        boolean ok;
        String note;
        synchronized (account) {
            if (account.isBlocked()) {
                ok = false;
                note = "счет заблокирован";
            } else {
                account.deposit(amountCents);
                ok = true;
                note = "выполнено";
            }
        }
        recordTransaction("Пополнение", 0, accountId, amountCents, ok, note);
        return ok;
    }

    /**
     * Снимает средства со счета, не допуская отрицательного баланса.
     */
    public boolean withdraw(int accountId, long amountCents) {
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        Account account = getAccount(accountId);
        boolean ok;
        String note;
        synchronized (account) {
            if (account.isBlocked()) {
                ok = false;
                note = "счет заблокирован";
            } else if (account.getBalanceCents() < amountCents) {
                ok = false;
                note = "недостаточно средств";
            } else {
                account.withdraw(amountCents);
                ok = true;
                note = "выполнено";
            }
        }
        recordTransaction("Снятие", accountId, 0, amountCents, ok, note);
        return ok;
    }

    /**
     * Переводит средства между двумя счетами.
     * Мониторы всегда захватываются в порядке возрастания id, чтобы избежать deadlock.
     */
    public boolean transfer(int fromId, int toId, long amountCents) {
        if (fromId == toId) {
            throw new IllegalArgumentException("Нельзя перевести деньги на тот же счет");
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }

        Account from = getAccount(fromId);
        Account to = getAccount(toId);

        Account first = from;
        Account second = to;
        if (from.getId() > to.getId()) {
            first = to;
            second = from;
        }

        boolean ok;
        String note;
        synchronized (first) {
            synchronized (second) {
                if (from.isBlocked()) {
                    ok = false;
                    note = "счет отправителя заблокирован";
                } else if (to.isBlocked()) {
                    ok = false;
                    note = "счет получателя заблокирован";
                } else if (from.getBalanceCents() < amountCents) {
                    ok = false;
                    note = "недостаточно средств";
                } else {
                    from.withdraw(amountCents);
                    to.deposit(amountCents);
                    ok = true;
                    note = "выполнено";
                }
            }
        }

        recordTransaction("Перевод", fromId, toId, amountCents, ok, note);
        return ok;
    }

    /**
     * Переключает блокировку счета и возвращает новое состояние (true - заблокирован).
     */
    public boolean toggleAccountBlock(int accountId) {
        Account account = getAccount(accountId);
        synchronized (account) {
            boolean nextState = !account.isBlocked();
            account.setBlocked(nextState);
            return nextState;
        }
    }

    /**
     * Считает общую сумму средств на всех счетах банка.
     */
    public long getTotalBalanceCents() {
        long total = 0;
        for (Account account : getAllAccounts()) {
            total += account.getBalanceCents();
        }
        return total;
    }

    public List<Transaction> getAllTransactions() {
        synchronized (transactions) {
            return new ArrayList<>(transactions);
        }
    }

    public List<Transaction> getTransactionsForAccount(int accountId) {
        getAccount(accountId);
        List<Transaction> result = new ArrayList<>();
        synchronized (transactions) {
            for (Transaction t : transactions) {
                if (t.involvesAccount(accountId)) {
                    result.add(t);
                }
            }
        }
        return result;
    }

    /**
     * Сохраняет журнал транзакций в текстовый файл.
     */
    public void exportTransactions(Path path) throws IOException {
        List<Transaction> snapshot = getAllTransactions();
        StringBuilder sb = new StringBuilder();
        sb.append("Журнал транзакций (всего: ").append(snapshot.size()).append(")\n");
        sb.append("Общий баланс банка: ").append(formatCents(getTotalBalanceCents())).append(" руб.\n\n");
        for (Transaction t : snapshot) {
            sb.append(t.toString()).append("\n");
        }
        Files.writeString(path, sb.toString());
    }

    /**
     * Запускает многопоточную симуляцию случайных переводов через пул потоков.
     */
    public SimulationReport runRandomTransfers(int threadCount, int totalTransfers, int maxAmountRubles)
            throws InterruptedException {
        if (threadCount <= 0 || totalTransfers <= 0 || maxAmountRubles <= 0) {
            throw new IllegalArgumentException("Параметры симуляции должны быть больше нуля");
        }

        List<Account> allAccounts = getAllAccounts();
        if (allAccounts.size() < 2) {
            throw new IllegalStateException("Для симуляции нужно минимум 2 счета");
        }

        List<Integer> ids = new ArrayList<>();
        for (Account account : allAccounts) {
            ids.add(account.getId());
        }

        long balanceBefore = getTotalBalanceCents();
        long startMs = System.currentTimeMillis();

        int actualThreads = Math.min(threadCount, totalTransfers);
        int baseCount = totalTransfers / actualThreads;
        int extra = totalTransfers % actualThreads;

        AtomicInteger successCounter = new AtomicInteger(0);
        AtomicInteger failedCounter = new AtomicInteger(0);
        ExecutorService pool = Executors.newFixedThreadPool(actualThreads);

        for (int i = 0; i < actualThreads; i++) {
            int countForWorker = baseCount;
            if (i < extra) {
                countForWorker++;
            }
            final int transfersForThisThread = countForWorker;
            pool.submit(new Runnable() {
                @Override
                public void run() {
                    Random random = new Random();
                    int size = ids.size();
                    long maxCents = (long) maxAmountRubles * 100L;

                    for (int k = 0; k < transfersForThisThread; k++) {
                        int fromIdx = random.nextInt(size);
                        int toIdx = random.nextInt(size);
                        while (toIdx == fromIdx) {
                            toIdx = random.nextInt(size);
                        }
                        int fromId = ids.get(fromIdx);
                        int toId = ids.get(toIdx);
                        long amountCents = 1 + (long) (random.nextDouble() * maxCents);
                        if (transfer(fromId, toId, amountCents)) {
                            successCounter.incrementAndGet();
                        } else {
                            failedCounter.incrementAndGet();
                        }
                    }
                }
            });
        }

        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.MINUTES);

        long durationMs = System.currentTimeMillis() - startMs;
        long balanceAfter = getTotalBalanceCents();

        return new SimulationReport(
                actualThreads,
                totalTransfers,
                successCounter.get(),
                failedCounter.get(),
                balanceBefore,
                balanceAfter,
                durationMs
        );
    }

    private void recordTransaction(String type, int fromId, int toId,
                                   long amountCents, boolean success, String note) {
        synchronized (transactions) {
            int id = nextTransactionId;
            nextTransactionId++;
            Transaction t = new Transaction(id, type, fromId, toId, amountCents, LocalDateTime.now(), success, note);
            transactions.add(t);
        }
    }

    /**
     * Форматирует сумму в копейках в строку вида "1250.50".
     */
    public static String formatCents(long cents) {
        long rub = cents / 100;
        long kop = cents % 100;
        if (kop < 10) {
            return rub + ".0" + kop;
        }
        return rub + "." + kop;
    }
}
