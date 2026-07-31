import biweekly.Biweekly;
import biweekly.ICalendar;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class Main {
    public static ICalendar calendar;
    public static void main(String[] args) {
        LoggingService.checkIfFolderExists();

        BrowserAutomatization.DownloadPlan();
        File ics = new File("plan.ics");
        try {
            List<ICalendar> iCalendarList = Biweekly.parse(ics).all();
            calendar = iCalendarList.getFirst();
        } catch (IOException e) {
            LoggingService.logToFile("Error while reading file: " + e.getMessage());
            throw new RuntimeException("Error while reading file: " + e.getMessage());
        }
        if (calendar == null){
            LoggingService.logToFile("Failed to find calendar");
            throw new RuntimeException("Failed to find calendar");
        }

        CalendarApp.syncCalendar(calendar);
        BrowserAutomatization.RemovePlan();
    }
}
