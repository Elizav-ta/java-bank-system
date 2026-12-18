package bank;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


//Неизменяемая запись о банковской транзакции для ведения журнала операций
public record Transaction(
        int id,
        LocalDateTime timestamp,
        OperationType type,
        Integer fromAccountId,
        Integer toAccountId,
        long amount,
        boolean success,
        String message
) implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    @Override
    public String toString() {
        String from = (fromAccountId == null) ? "-" : String.valueOf(fromAccountId);
        String to = (toAccountId == null) ? "-" : String.valueOf(toAccountId);
        String status = success ? "OK" : "FAIL";
        return String.format("[#%d | %s] %-8s | %s -> %s | сумма: %d | %s (%s)",
                id, timestamp.format(FORMATTER), type, from, to, amount, status, message);
    }
}
