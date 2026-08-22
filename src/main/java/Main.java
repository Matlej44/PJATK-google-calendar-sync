import Services.*;
import biweekly.Biweekly;
import biweekly.ICalendar;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class Main {
    public static ICalendar calendar;
    public static void main(String[] args) {
        Logger logger = new LoggingService();

        PlanDownloader downloader = new BrowserAutomatization(logger);
        downloader.downloadPlan();
        File ics = new File("plan.ics");
        try {
            List<ICalendar> iCalendarList = Biweekly.parse(ics).all();
            calendar = iCalendarList.getFirst();
        } catch (IOException e) {
            logger.logErrorToFile("Error while reading file: " + e.getMessage());
        }
        if (calendar == null){
            logger.logErrorToFile("Failed to find calendar");
        }
        CalendarSyncer syncer = new CalendarApp(logger);
        syncer.syncCalendar(calendar);
        downloader.removePlan();
    }
}
