package Services;

public interface Logger {
    void logToFile(String message);
    void logErrorToFile(String errorMessage);
}
