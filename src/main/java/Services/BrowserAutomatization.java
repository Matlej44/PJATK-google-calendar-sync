package Services;

import Models.SchoolCredentials;
import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class BrowserAutomatization implements PlanDownloader{
    public static final String URL = "https://gakko.pjwstk.edu.pl/attendance/my-student-schedule";
    public static final String FILENAME = "SchoolCredentials.json";
    public static SchoolCredentials credentials;
    public Logger logger;
    public BrowserAutomatization(Logger logger) {
        this.logger = logger;
    }
    public void downloadPlan() {
        Path credentialsPath = Path.of(FILENAME);
        if (!credentialsPath.toFile().exists()) {
            logger.logToFile("Missing file "+FILENAME+" next to jar.");
            throw new RuntimeException("Missing file "+FILENAME+" next to jar.");
        }
        try(InputStream in = Files.newInputStream(credentialsPath)) {
            if(in == null){
                logger.logToFile("Missing file "+FILENAME+" next to jar.");
                throw new RuntimeException("Missing file "+FILENAME+" next to jar.");
            }
            Gson gson = new Gson();
            credentials = gson.fromJson(new JsonReader(new InputStreamReader(in)), SchoolCredentials.class);
            if(credentials.password.isBlank() || credentials.login.isBlank()){
                logger.logToFile("Missing credentials in "+FILENAME+" next to jar.");
                throw new RuntimeException("Missing credentials in "+FILENAME+" next to jar.");
            }
        }catch (IOException e) {
            logger.logToFile("Error while reading file: " + e.getMessage());
            throw new RuntimeException(e);
        }
        try(Playwright playwright = Playwright.create();
            Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false))) {

            Page page = browser.newPage();
            page.navigate(URL);
            //We need to log in oAuth expired
            if (!page.url().equals(URL)) {
                page.fill("#userNameInput", credentials.login);
                page.fill("#passwordInput", credentials.password);
                page.click("#submitButton");
            }
            int retries = 3;
            int attempts = 1;
            int timeout = 5000;

            while (retries >= attempts){
                try{
                    page.waitForURL(URL, new Page.WaitForURLOptions().setTimeout(timeout));
                    break;
                } catch (TimeoutError error) {
                    System.out.println("Failed to load URL: " + error.getMessage());
                    logger.logToFile("Failed to load URL: " + error.getMessage());
                    if (page.getByText("Błędny login lub hasło. Spróbuj ponownie.").isVisible()) {
                        logger.logErrorToFile("Credentials in file are not correct. Change to correct credentials.");
                    }
                    if (attempts == retries){
                        logger.logErrorToFile("Failed to load URL in 5s. Ending Program.");
                    }
                }
                attempts++;
            }

            Locator downloadButton = page.getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions().setName("iCal — cały semestr")
            );

            Download download = page.waitForDownload(downloadButton::click);
            Path path = Path.of("plan.ics");
            download.saveAs(path);
        }
    }
    public void removePlan() {
        File file = new File("plan.ics");
        file.delete();
    }
}
