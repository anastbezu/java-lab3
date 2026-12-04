import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Консольный интерфейс банковской системы.
 */
public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Bank bank = new Bank();

        bank.createAccount("Анна", 1000000);
        bank.createAccount("Максим", 1500000);
        bank.createAccount("Даша", 850050);
        bank.createAccount("Олег", 1200000);
        bank.createAccount("Саша", 500000);

        System.out.println("Банковская система");
        System.out.println("Создано 5 счетов. Общая сумма: " + Bank.formatCents(bank.getTotalBalanceCents()) + " руб.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt(scanner, "Пункт меню: ", 0, 10);

            switch (choice) {
                case 1:
                    showAccounts(bank);
                    break;
                case 2:
                    createAccount(scanner, bank);
                    break;
                case 3:
                    deposit(scanner, bank);
                    break;
                case 4:
                    withdraw(scanner, bank);
                    break;
                case 5:
                    transfer(scanner, bank);
                    break;
                case 6:
                    toggleBlock(scanner, bank);
                    break;
                case 7:
                    runSimulation(scanner, bank);
                    break;
                case 8:
                    showAllTransactions(scanner, bank);
                    break;
                case 9:
                    showAccountTransactions(scanner, bank);
                    break;
                case 10:
                    exportTransactions(scanner, bank);
                    break;
                case 0:
                    running = false;
                    System.out.println("Выход.");
                    break;
                default:
                    System.out.println("Неизвестный пункт.");
                    break;
            }
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("1. Показать все счета");
        System.out.println("2. Создать счет");
        System.out.println("3. Пополнить счет");
        System.out.println("4. Снять средства");
        System.out.println("5. Перевести между счетами");
        System.out.println("6. Заблокировать / разблокировать счет");
        System.out.println("7. Многопоточная симуляция переводов");
        System.out.println("8. Журнал транзакций");
        System.out.println("9. Транзакции по счету");
        System.out.println("10. Сохранить журнал в файл");
        System.out.println("0. Выход");
    }

    private static void showAccounts(Bank bank) {
        List<Account> list = bank.getAllAccounts();
        for (Account account : list) {
            System.out.println(account);
        }
        System.out.println("Итого в банке: " + Bank.formatCents(bank.getTotalBalanceCents()) + " руб.");
    }

    private static void createAccount(Scanner scanner, Bank bank) {
        String name = readNonEmpty(scanner, "Имя владельца: ");
        long balanceCents = readMoneyCents(scanner, "Начальный баланс (руб.): ", true);
        try {
            Account account = bank.createAccount(name, balanceCents);
            System.out.println("Создан " + account);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void deposit(Scanner scanner, Bank bank) {
        int id = readInt(scanner, "Номер счета: ", 1, Integer.MAX_VALUE);
        long amountCents = readMoneyCents(scanner, "Сумма пополнения (руб.): ", false);
        try {
            if (bank.deposit(id, amountCents)) {
                long newBalance = bank.getAccount(id).getBalanceCents();
                System.out.println("Готово. Баланс: " + Bank.formatCents(newBalance) + " руб.");
            } else {
                System.out.println("Отклонено: счет заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void withdraw(Scanner scanner, Bank bank) {
        int id = readInt(scanner, "Номер счета: ", 1, Integer.MAX_VALUE);
        long amountCents = readMoneyCents(scanner, "Сумма снятия (руб.): ", false);
        try {
            if (bank.withdraw(id, amountCents)) {
                long newBalance = bank.getAccount(id).getBalanceCents();
                System.out.println("Готово. Баланс: " + Bank.formatCents(newBalance) + " руб.");
            } else {
                System.out.println("Отклонено: недостаточно средств или счет заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void transfer(Scanner scanner, Bank bank) {
        int fromId = readInt(scanner, "Счет отправителя: ", 1, Integer.MAX_VALUE);
        int toId = readInt(scanner, "Счет получателя: ", 1, Integer.MAX_VALUE);
        long amountCents = readMoneyCents(scanner, "Сумма перевода (руб.): ", false);
        try {
            if (bank.transfer(fromId, toId, amountCents)) {
                System.out.println("Перевод выполнен.");
            } else {
                System.out.println("Перевод отклонен: недостаточно средств или счет заблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void toggleBlock(Scanner scanner, Bank bank) {
        int id = readInt(scanner, "Номер счета: ", 1, Integer.MAX_VALUE);
        try {
            boolean blocked = bank.toggleAccountBlock(id);
            if (blocked) {
                System.out.println("Счет #" + id + " заблокирован.");
            } else {
                System.out.println("Счет #" + id + " разблокирован.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void runSimulation(Scanner scanner, Bank bank) {
        int threads = readInt(scanner, "Потоков (1..64): ", 1, 64);
        int transfers = readInt(scanner, "Переводов (1..100000): ", 1, 100000);
        int maxRubles = readInt(scanner, "Макс. сумма перевода в рублях (1..100000): ", 1, 100000);

        try {
            SimulationReport r = bank.runRandomTransfers(threads, transfers, maxRubles);
            System.out.println();
            System.out.println("=== Итоги симуляции ===");
            System.out.println("Потоков: " + r.getThreadCount());
            System.out.println("Всего попыток: " + r.getTotalTransfers());
            System.out.println("Успешно: " + r.getSuccessCount());
            System.out.println("Отклонено: " + r.getFailedCount());
            System.out.println("Время: " + r.getDurationMs() + " мс");
            System.out.println("Сумма ДО:    " + Bank.formatCents(r.getBalanceBeforeCents()) + " руб.");
            System.out.println("Сумма ПОСЛЕ: " + Bank.formatCents(r.getBalanceAfterCents()) + " руб.");
            if (r.isBalancePreserved()) {
                System.out.println("Целостность: ОК (общая сумма сохранена)");
            } else {
                System.out.println("Целостность: ОШИБКА");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } catch (InterruptedException e) {
            System.out.println("Симуляция прервана.");
        }
    }

    private static void showAllTransactions(Scanner scanner, Bank bank) {
        List<Transaction> list = bank.getAllTransactions();
        if (list.isEmpty()) {
            System.out.println("Журнал пуст.");
            return;
        }
        int limit = readInt(scanner, "Сколько последних записей показать (всего " + list.size() + "): ", 1, list.size());
        printLast(list, limit);
    }

    private static void showAccountTransactions(Scanner scanner, Bank bank) {
        int id = readInt(scanner, "Номер счета: ", 1, Integer.MAX_VALUE);
        try {
            List<Transaction> list = bank.getTransactionsForAccount(id);
            if (list.isEmpty()) {
                System.out.println("Операций по счету #" + id + " нет.");
                return;
            }
            int limit = Math.min(20, list.size());
            System.out.println("Последние " + limit + " из " + list.size() + ":");
            printLast(list, limit);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private static void exportTransactions(Scanner scanner, Bank bank) {
        String name = readNonEmpty(scanner, "Имя файла (например transactions.txt): ");
        try {
            Path path = Paths.get(name);
            bank.exportTransactions(path);
            System.out.println("Сохранено в " + path.toAbsolutePath());
        } catch (InvalidPathException e) {
            System.out.println("Некорректное имя файла: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Ошибка записи: " + e.getMessage());
        }
    }

    private static void printLast(List<Transaction> list, int limit) {
        int start = list.size() - limit;
        if (start < 0) {
            start = 0;
        }
        for (int i = start; i < list.size(); i++) {
            System.out.println(list.get(i));
        }
    }

    private static int readInt(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Нужно число от " + min + " до " + max);
            } catch (NumberFormatException e) {
                System.out.println("Введите целое число.");
            }
        }
    }

    private static long readMoneyCents(Scanner scanner, String prompt, boolean allowZero) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim().replace(',', '.');
            Long cents = parseCents(line);
            if (cents == null) {
                System.out.println("Введите сумму (например 500 или 125.50).");
            } else if (!allowZero && cents <= 0) {
                System.out.println("Сумма должна быть больше нуля.");
            } else {
                return cents;
            }
        }
    }

    private static Long parseCents(String text) {
        if (text.isEmpty() || text.startsWith("-")) {
            return null;
        }
        int dot = text.indexOf('.');
        try {
            if (dot == -1) {
                long rub = Long.parseLong(text);
                if (rub > 1000000000L) {
                    return null;
                }
                return rub * 100;
            }
            if (text.indexOf('.', dot + 1) != -1) {
                return null;
            }
            String rubPart = text.substring(0, dot);
            String kopPart = text.substring(dot + 1);
            if (rubPart.isEmpty() || kopPart.isEmpty() || kopPart.length() > 2) {
                return null;
            }
            long rub = Long.parseLong(rubPart);
            long kop = Long.parseLong(kopPart);
            if (rub < 0 || kop < 0 || rub > 1000000000L) {
                return null;
            }
            if (kopPart.length() == 1) {
                kop = kop * 10;
            }
            return rub * 100 + kop;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String readNonEmpty(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("Поле не может быть пустым.");
        }
    }
}
