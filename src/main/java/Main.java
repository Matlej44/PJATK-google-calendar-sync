import biweekly.Biweekly;
import biweekly.ICalendar;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class Main {
    public static ICalendar calendar;
    public static void main(String[] args) {
        BrowserAutomatization.DownloadPlan();
        File ics = new File("plan.ics");
        try {
            List<ICalendar> iCalendarList = Biweekly.parse(ics).all();
            calendar = iCalendarList.getFirst();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        if (calendar == null)
            throw new RuntimeException("Nie udało się znaleźć kalendarza");
        CalendarApp.syncCalendar(calendar);
        BrowserAutomatization.RemovePlan();
    }
}
