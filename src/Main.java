import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

/**
 * Консольный интерфейс для работы с банковской системой.
 */
public class Main {
    private static final int DEFAULT_HISTORY_LIMIT = 20;
    private static final BigDecimal MAX_INPUT_AMOUNT = new BigDecimal("1000000000");

    /**
     * Точка входа в программу: инициализирует тестовые счета и запускает интерактивное меню.
     *
     * @param args аргументы командной строки (не используются)
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Bank bank = new Bank();

        bank.createAccount("Иван Петров", new BigDecimal("10000.00"));
        bank.createAccount("Анна Смирнова", new BigDecimal("15000.00"));
        bank.createAccount("Дмитрий Соколов", new BigDecimal("8500.50"));
        bank.createAccount("Елена Морозова", new BigDecimal("12000.00"));
        bank.createAccount("Алексей Волков", new BigDecimal("5000.00"));

        System.out.println("Банковская система ");
        System.out.println("Создано 5 тестовых счетов. Общий баланс банка: "
                + bank.getTotalBalance().toPlainString() + " руб.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt(scanner, "Выберите пункт меню: ", 0, 10);

            switch (choice) {
                case 1:
                    handleShowAccounts(bank);
                    break;
                case 2:
                    handleCreateAccount(scanner, bank);
                    break;
                case 3:
                    handleDeposit(scanner, bank);
                    break;
                case 4:
                    handleWithdraw(scanner, bank);
                    break;
                case 5:
                    handleTransfer(scanner, bank);
                    break;
                case 6:
                    handleToggleBlock(scanner, bank);
                    break;
                case 7:
                    handleSimulation(scanner, bank);
                    break;
                case 8:
                    handleShowTransactions(scanner, bank);
                    break;
                case 9:
                    handleShowAccountTransactions(scanner, bank);
                    break;
                case 10:
                    handleExportTransactions(scanner, bank);
                    break;
                case 0:
                    running = false;
                    System.out.println("Выход из программы.");
                    break;
                default:
                    System.out.println("Неизвестный пункт меню.");
                    break;
            }
        }

        scanner.close();
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("Меню");
        System.out.println("1. Показать все счета и общий баланс");
        System.out.println("2. Создать новый счет");
        System.out.println("3. Пополнить счет");
        System.out.println("4. Снять средства со счета");
        System.out.println("5. Перевести средства между счетами");
        System.out.println("6. Заблокировать / разблокировать счет");
        System.out.println("7. Запустить многопоточную симуляцию переводов");
        System.out.println("8. Показать журнал транзакций");
        System.out.println("9. Показать транзакции по конкретному счету");
        System.out.println("10. Сохранить журнал транзакций в файл");
        System.out.println("0. Выход");
    }

    private static void handleShowAccounts(Bank bank) {
        List<Account> accountList = bank.getAllAccounts();
        if (accountList.isEmpty()) {
            System.out.println("В банке пока нет счетов.");
            return;
        }
        System.out.println("\nСписок счетов:");
        for (Account account : accountList) {
            System.out.println("  " + account);
        }
        System.out.println("Общая сумма средств в банке: "
                + bank.getTotalBalance().toPlainString() + " руб.");
    }

    private static void handleCreateAccount(Scanner scanner, Bank bank) {
        String ownerName = readNonEmptyLine(scanner, "Введите имя владельца: ");
        BigDecimal initialBalance = readAmount(scanner, "Введите начальный баланс (руб.): ", true);
        try {
            Account created = bank.createAccount(ownerName, initialBalance);
            System.out.println("Счет успешно создан: " + created);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleDeposit(Scanner scanner, Bank bank) {
        int accountId = readInt(scanner, "Введите номер счета: ", 1, Integer.MAX_VALUE);
        BigDecimal amount = readAmount(scanner, "Введите сумму пополнения (руб.): ", false);
        try {
            boolean success = bank.deposit(accountId, amount);
            if (success) {
                Account account = bank.getAccount(accountId);
                System.out.println("Счет пополнен. Новый баланс: "
                        + account.getBalance().toPlainString() + " руб.");
            } else {
                System.out.println("Операция отклонена: счет заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleWithdraw(Scanner scanner, Bank bank) {
        int accountId = readInt(scanner, "Введите номер счета: ", 1, Integer.MAX_VALUE);
        BigDecimal amount = readAmount(scanner, "Введите сумму снятия (руб.): ", false);
        try {
            boolean success = bank.withdraw(accountId, amount);
            if (success) {
                Account account = bank.getAccount(accountId);
                System.out.println("Средства сняты. Новый баланс: "
                        + account.getBalance().toPlainString() + " руб.");
            } else {
                System.out.println("Операция отклонена: недостаточно средств или счет заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleTransfer(Scanner scanner, Bank bank) {
        int fromId = readInt(scanner, "Введите номер счета отправителя: ", 1, Integer.MAX_VALUE);
        int toId = readInt(scanner, "Введите номер счета получателя: ", 1, Integer.MAX_VALUE);
        BigDecimal amount = readAmount(scanner, "Введите сумму перевода (руб.): ", false);
        try {
            boolean success = bank.transfer(fromId, toId, amount);
            if (success) {
                System.out.println("Перевод выполнен успешно.");
            } else {
                System.out.println("Перевод отклонен: недостаточно средств или один из счетов заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleToggleBlock(Scanner scanner, Bank bank) {
        int accountId = readInt(scanner, "Введите номер счета: ", 1, Integer.MAX_VALUE);
        try {
            Account account = bank.getAccount(accountId);
            boolean newState = !account.isBlocked();
            bank.setAccountBlocked(accountId, newState);
            if (newState) {
                System.out.println("Счет #" + accountId + " заблокирован.");
            } else {
                System.out.println("Счет #" + accountId + " разблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleSimulation(Scanner scanner, Bank bank) {
        int threadCount = readInt(scanner, "Количество потоков (1-100): ", 1, 100);
        int transferCount = readInt(scanner, "Общее количество переводов (1-100000): ", 1, 100000);
        int maxAmount = readInt(scanner, "Максимальная сумма одного перевода в рублях (1-1000000): ", 1, 1000000);

        System.out.println("Запуск многопоточной симуляции...");
        try {
            SimulationResult result = bank.runRandomTransfers(threadCount, transferCount, maxAmount);
            System.out.println("\nРезультаты симуляции ");
            System.out.println("Потоков: " + result.getThreadCount());
            System.out.println("Всего попыток перевода: " + result.getTotalTransfers());
            System.out.println("Успешных переводов: " + result.getSuccessCount());
            System.out.println("Отклоненных переводов: " + result.getFailedCount());
            System.out.println("Время выполнения: " + result.getDurationMs() + " мс");
            System.out.println("Общая сумма ДО:    " + result.getTotalBalanceBefore().toPlainString() + " руб.");
            System.out.println("Общая сумма ПОСЛЕ: " + result.getTotalBalanceAfter().toPlainString() + " руб.");
            if (result.isTotalBalancePreserved()) {
                System.out.println("Проверка целостности: ОК (общая сумма сохранена!)");
            } else {
                System.out.println("Проверка целостности: ОШИБКА (суммы не совпадают!)");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Ошибка запуска симуляции: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Симуляция была прервана.");
        }
    }

    private static void handleShowTransactions(Scanner scanner, Bank bank) {
        List<Transaction> list = bank.getAllTransactions();
        if (list.isEmpty()) {
            System.out.println("Журнал транзакций пуст.");
            return;
        }
        int limit = readInt(scanner,
                "Сколько последних записей показать? (всего " + list.size() + ", введите 0 для показа последних "
                        + DEFAULT_HISTORY_LIMIT + "): ",
                0, list.size());
        if (limit == 0) {
            limit = Math.min(DEFAULT_HISTORY_LIMIT, list.size());
        }
        printLastTransactions(list, limit);
    }

    private static void handleShowAccountTransactions(Scanner scanner, Bank bank) {
        int accountId = readInt(scanner, "Введите номер счета: ", 1, Integer.MAX_VALUE);
        try {
            List<Transaction> list = bank.getTransactionsByAccount(accountId);
            if (list.isEmpty()) {
                System.out.println("По счету #" + accountId + " транзакций нет.");
                return;
            }
            int limit = Math.min(DEFAULT_HISTORY_LIMIT, list.size());
            System.out.println("\nПоследние " + limit + " из " + list.size()
                    + " транзакций по счету #" + accountId + ":");
            printLastTransactions(list, limit);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void handleExportTransactions(Scanner scanner, Bank bank) {
        List<Transaction> list = bank.getAllTransactions();
        if (list.isEmpty()) {
            System.out.println("Журнал транзакций пуст, сохранять нечего.");
            return;
        }
        String fileName = readNonEmptyLine(scanner, "Введите имя файла (например, transactions.txt): ");
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            writer.println("Журнал транзакций банка (всего записей: " + list.size() + ")");
            writer.println("Общий баланс банка: " + bank.getTotalBalance().toPlainString() + " руб.");
            for (Transaction transaction : list) {
                writer.println(transaction.toString());
            }
            System.out.println("Журнал успешно сохранен в файл: " + fileName);
        } catch (IOException e) {
            System.out.println("Не удалось сохранить файл: " + e.getMessage());
        }
    }

    private static void printLastTransactions(List<Transaction> list, int limit) {
        int startIndex = Math.max(0, list.size() - limit);
        for (int i = startIndex; i < list.size(); i++) {
            System.out.println("  " + list.get(i));
        }
    }

    private static int readInt(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value < min || value > max) {
                    System.out.println("Введите число от " + min + " до " + max + ".");
                } else {
                    return value;
                }
            } catch (NumberFormatException e) {
                System.out.println("Некорректный ввод. Введите целое число.");
            }
        }
    }

    private static BigDecimal readAmount(Scanner scanner, String prompt, boolean allowZero) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().replace(',', '.');
            try {
                BigDecimal value = new BigDecimal(line);
                if (value.stripTrailingZeros().scale() > 2) {
                    System.out.println("Укажите не более 2 знаков после запятой.");
                } else if (value.compareTo(MAX_INPUT_AMOUNT) > 0) {
                    System.out.println("Сумма слишком большая (максимум 1 000 000 000 руб.).");
                } else if (allowZero && value.compareTo(BigDecimal.ZERO) < 0) {
                    System.out.println("Сумма не может быть отрицательной.");
                } else if (!allowZero && value.compareTo(BigDecimal.ZERO) <= 0) {
                    System.out.println("Сумма должна быть больше нуля.");
                } else {
                    return value;
                }
            } catch (NumberFormatException e) {
                System.out.println("Некорректный ввод. Введите число, например 500 или 125.50.");
            }
        }
    }

    private static String readNonEmptyLine(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                System.out.println("Поле не может быть пустым.");
            } else {
                return line;
            }
        }
    }
}
