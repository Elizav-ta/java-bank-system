package bank;

// Собственное проверяемое исключение (Лекция 4)
public class InsufficientFundsException extends Exception {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
