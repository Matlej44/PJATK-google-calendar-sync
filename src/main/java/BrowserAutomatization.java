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
        Path credentialsPath = Path.of(FILENAME);
        if (!credentialsPath.toFile().exists()) {
            LoggingService.logToFile("Missing file "+FILENAME+" next to jar.");
            throw new RuntimeException("Missing file "+FILENAME+" next to jar.");
        }
        try(InputStream in = Files.newInputStream(credentialsPath)) {
            if(in == null){
                LoggingService.logToFile("Missing file "+FILENAME+" next to jar.");
                throw new RuntimeException("Missing file "+FILENAME+" next to jar.");
            }
            Gson gson = new Gson();
            credentials = gson.fromJson(new JsonReader(new InputStreamReader(in)), SchoolCredentials.class);
            if(credentials.password.isBlank() || credentials.login.isBlank()){
                LoggingService.logToFile("Missing credentials in "+FILENAME+" next to jar.");
                throw new RuntimeException("Missing credentials in "+FILENAME+" next to jar.");
            }
        }catch (IOException e) {
            LoggingService.logToFile("Error while reading file: " + e.getMessage());
            throw new RuntimeException(e);
        }
        try(Playwright playwright = Playwright.create();
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false))) {
            Page page = browser.newPage();
            page.navigate(URL);
            page.fill("#ContentPlaceHolder1_Login1_UserName", credentials.login);
            page.fill("#ContentPlaceHolder1_Login1_Password", credentials.password);
            page.click("#ContentPlaceHolder1_Login1_LoginButton");

            int retries = 3;
            int attempts = 1;
            int timeout = 5000;

            while (retries >= attempts){
                try{
                    page.waitForURL("https://planzajec.pjwstk.edu.pl/TwojPlan.aspx", new Page.WaitForURLOptions().setTimeout(timeout));
                    break;
                } catch (TimeoutError error) {
                    System.out.println("Failed to load URL: " + error.getMessage());
                    LoggingService.logToFile("Failed to load URL: " + error.getMessage());
                    if (page.getByText("Błędny login lub hasło. Spróbuj ponownie.").isVisible()) {
                        LoggingService.logErrorToFile("Credentials in file are not correct. Change to correct credentials.");
                    }
                    if (attempts == retries){
                        LoggingService.logErrorToFile("Failed to load URL in 5s. Ending Program.");
                    }
                }
                attempts++;
            }




            Download download = page.waitForDownload(() -> page.click("#ctl00_ContentPlaceHolder1_DedykowanyPlanStudenta_CalendarICalExportButton_input"));
            Path path = Path.of("plan.ics");
            download.saveAs(path);
        }
    }
    public static void RemovePlan() {
        File file = new File("plan.ics");
        file.delete();
    }
}
