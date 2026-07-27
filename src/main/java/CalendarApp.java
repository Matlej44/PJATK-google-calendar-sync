import biweekly.ICalendar;
import biweekly.component.VEvent;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.Events;
import com.google.gson.Gson;
import com.google.gson.stream.JsonReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;


public class CalendarApp {
    public static final String APPLICATION_NAME = "Java Google Calendar Integration";
    public static final GsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    public static final List<String> SCOPES = Collections.singletonList(CalendarScopes.CALENDAR);
    private static final String TOKENS_DIRECTORY_PATH = "tokens";
    private static final String APP_ORIGIN = "PJATK_SYNC_APP";
    private static Options options;

    public static Credential getCredentials(final HttpTransport httpTransport) throws IOException, RuntimeException {
        InputStream in = CalendarApp.class.getResourceAsStream("/credentials.json");
        if(in == null)
            throw new RuntimeException("Credentials not found");
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));
        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                httpTransport, JSON_FACTORY, clientSecrets, SCOPES
        ).setAccessType("offline")
                .setDataStoreFactory(new FileDataStoreFactory(new File(TOKENS_DIRECTORY_PATH)))
                .build();
        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
    }
    public static void syncCalendar(ICalendar Icalendar) {
        //Check if options file is next to jar
        Path optionsPath = Path.of("options.json");
        try(InputStream optionsStream = Files.exists(optionsPath) ?
                Files.newInputStream(optionsPath):
                CalendarApp.class.getResourceAsStream("options.json")) {
            if(optionsStream == null)
                throw new RuntimeException("Brak pliku options.json w katalogu resources.");
            Gson gson = new Gson();
            options = gson.fromJson(new JsonReader(new InputStreamReader(optionsStream)), Options.class);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        try {
            HttpTransport httpTransport = GoogleNetHttpTransport.newTrustedTransport();
            Calendar calendar = new Calendar.Builder(httpTransport, JSON_FACTORY, getCredentials(httpTransport))
                    .setApplicationName(APPLICATION_NAME).build();

            syncCalendar(calendar, options.calendarId, Icalendar);

        } catch (GeneralSecurityException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    public static void syncCalendar(Calendar calendar, String calendarId, ICalendar iCalendar) {
        try {
            System.out.println("Rozpoczynanie synchronizacji z Google Calendar...");

            Map<String, Event> existingEventsByHash = new HashMap<>();
            String pageToken = null;

            do {
                Events events = calendar.events().list(calendarId)
                        .setPrivateExtendedProperty(List.of("appOrigin=" + APP_ORIGIN))
                        .setPageToken(pageToken)
                        .setMaxResults(250)
                        .execute();

                if (events.getItems() != null) {
                    for (Event event : events.getItems()) {
                        if (event.getExtendedProperties() != null && event.getExtendedProperties().getPrivate() != null) {
                            String eventHash = event.getExtendedProperties().getPrivate().get("eventHash");
                            if (eventHash != null) {
                                existingEventsByHash.put(eventHash, event);
                            }
                        }
                    }
                }
                pageToken = events.getNextPageToken();
            } while (pageToken != null);

            System.out.println("Pobrano istniejących wydarzeń w Google: " + existingEventsByHash.size());

            int addedCount = 0;
            int skippedCount = 0;

            for (VEvent vEvent : iCalendar.getEvents()) {
                if (vEvent.getSummary() == null || vEvent.getDateStart() == null) continue;

                String currentHash = generateVEventHash(vEvent);

                if (existingEventsByHash.containsKey(currentHash)) {
                    existingEventsByHash.remove(currentHash);
                    skippedCount++;
                } else {
                    addSingleEvent(calendar, calendarId, vEvent, currentHash);
                    addedCount++;
                    Thread.sleep(150);
                }
            }

            int deletedCount = 0;
            for (Event eventToDelete : existingEventsByHash.values()) {
                calendar.events().delete(calendarId, eventToDelete.getId()).execute();
                deletedCount++;
                System.out.println("Usunięto odwołane/zmienione zajęcia: " + eventToDelete.getSummary());
                Thread.sleep(100);
            }

            System.out.printf("%n=== ZAKOŃCZONO SYNCHRONIZACJĘ ===%n");
            System.out.printf("Dodano nowych: %d | Pominięto bez zmian: %d | Usunięto odwołanych: %d%n",
                    addedCount, skippedCount, deletedCount);

        } catch (Exception e) {
            throw new RuntimeException("Błąd podczas synchronizacji planu", e);
        }
    }

    private static String generateVEventHash(VEvent vEvent) {
        String summary = vEvent.getSummary() != null ? vEvent.getSummary().getValue().trim().toLowerCase() : "";
        long startMillis = vEvent.getDateStart() != null ? vEvent.getDateStart().getValue().getTime() : 0L;
        long endMillis = vEvent.getDateEnd() != null ? vEvent.getDateEnd().getValue().getTime() : 0L;

        String rawKey = summary + "_" + startMillis + "_" + endMillis;

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().substring(0, 32);
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(rawKey.hashCode());
        }
    }

    private static void addSingleEvent(Calendar calendar, String calendarId, VEvent vEvent, String eventHash) throws IOException {
        String summary = vEvent.getSummary() != null ? vEvent.getSummary().getValue() : "Zajęcia PJATK";
        String location = vEvent.getLocation() != null ? vEvent.getLocation().getValue() : "";

        Event event = new Event()
                .setSummary(summary)
                .setLocation(location)
                .setDescription("Import z planu PJATK");

        DateTime startDateTime = new DateTime(vEvent.getDateStart().getValue().toInstant().toEpochMilli());
        event.setStart(new EventDateTime().setDateTime(startDateTime).setTimeZone(options.time_zone));

        DateTime endDateTime = new DateTime(vEvent.getDateEnd().getValue().toInstant().toEpochMilli());
        event.setEnd(new EventDateTime().setDateTime(endDateTime).setTimeZone(options.time_zone));

        event.setExtendedProperties(new Event.ExtendedProperties().setPrivate(Map.of(
                "appOrigin", APP_ORIGIN,
                "eventHash", eventHash
        )));

        Event inserted = calendar.events().insert(calendarId, event).execute();
        System.out.println("Dodano: " + inserted.getSummary() + " | Hash: " + eventHash);
    }
}

