package Services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

public class LoggingService implements Logger {
    private static final String LOG_FOLDER = "logs";
    private static String LOG_FILE_NAME;

    public LoggingService() {
        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        LOG_FILE_NAME = String.format("%s-%s-%s.log", now.getYear(), now.getMonthValue(), now.getDayOfMonth());
        checkIfFolderExists();
    }
    public void checkIfFolderExists() {
        Path path = Paths.get(LOG_FOLDER);
        if (!path.toFile().exists()) {
            path.toFile().mkdir();
        }
    }
    public void logToFile(String message) {
        message = message.replace("\n", "\n\t");
        Path path = Paths.get(LOG_FOLDER, LOG_FILE_NAME);
        String logEntry = String.format("%s: %s%n", ZonedDateTime.now(ZoneOffset.UTC), message);
        try {
            Files.writeString(path, logEntry, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new RuntimeException("Could not write to log file:");
        }
    }
    public void logErrorToFile(String errorMessage) {
        logToFile("ERROR: " + errorMessage);
        throw new RuntimeException("ERROR: " + errorMessage);
    }
}
