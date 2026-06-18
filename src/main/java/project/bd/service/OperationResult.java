package project.bd.service;

/** Resultado uniforme de una operación CRUD. */
public record OperationResult(boolean success, String message, Object record) {

    public static OperationResult ok(String message, Object record) {
        return new OperationResult(true, message, record);
    }

    public static OperationResult error(String message) {
        return new OperationResult(false, message, null);
    }
}
