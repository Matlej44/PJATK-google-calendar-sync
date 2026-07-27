import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import com.microsoft.playwright.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class BrowserAutomatization {
    public static final String URL = "https://planzajec.pjwstk.edu.pl/Logowanie.aspx";
    public static final String FILENAME = "SchoolCredentials.json";
    public static SchoolCredentials credentials;
    public static void DownloadPlan() {
        //Sprawdzamy czy istnieje plik obok naszego jara
        Path credentialsPath = Path.of(FILENAME);

        try(InputStream in = Files.exists(credentialsPath) ?
                Files.newInputStream(credentialsPath) :
                BrowserAutomatization.class.getResourceAsStream(FILENAME)) {
            if(in == null)
                throw new RuntimeException("Brak pliku "+FILENAME+" w katalogu resources.");
            Gson gson = new Gson();
            credentials = gson.fromJson(new JsonReader(new InputStreamReader(in)), SchoolCredentials.class);
            if(credentials.password.isBlank() || credentials.login.isBlank()){
                throw new RuntimeException("Brak danych");
            }
        }catch (IOException e) {
            throw new RuntimeException(e);
        }
        try(Playwright playwright = Playwright.create();
            Browser browser = playwright.chromium().launch()) {
            Page page = browser.newPage();
            page.navigate(URL);
            page.fill("#ContentPlaceHolder1_Login1_UserName", credentials.login);
            page.fill("#ContentPlaceHolder1_Login1_Password", credentials.password);
            page.click("#ContentPlaceHolder1_Login1_LoginButton");

            page.waitForURL("https://planzajec.pjwstk.edu.pl/TwojPlan.aspx");

            Download download = page.waitForDownload(() -> page.click("#ctl00_ContentPlaceHolder1_DedykowanyPlanStudenta_CalendarICalExportButton_input"));
            Path path = Path.of("src/main/resources/plan.ics");
            System.out.println(path);
            download.saveAs(path);
        }
    }
    public static void RemovePlan() {
        File file = new File("src/main/resources/plan.ics");
        file.delete();
    }
}
