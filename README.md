# PJATK Calendar Synchronization Tool

This tool synchronizes the Polish-Japanese Academy of Information Technology (PJATK) schedule with your Google Calendar.

[![License](https://img.shields.io/badge/license-MIT-blue)](#)

## Features
* **Custom Calendar ID:** Easily organize events by choosing a specific Google Calendar.
* **Smart Synchronization:** Compares differences and updates only changed events to conserve API quota.
* **Logging System:** Tracks execution details and errors when running on a server.

## Getting Started

### Prerequisites
* A Google Account with Google Cloud Platform enabled.
* Java 21 or higher.
* Apache Maven installed.

---

### 1. Google Cloud Setup
1. Open the [Google Cloud Console](https://console.cloud.google.com/) and create a new project.<br>
![Creating project 1](img/CreatingProject.png)
![Creating project 2](img/CreatingProject2.png)
2. Enable the **Google Calendar API**:
    * **Option A:** Navigate to **APIs & Services → Library**, search for "Google Calendar API", and click **Enable**.
    * **Option B:** Open this direct link to [Enable Google Calendar API](https://console.cloud.google.com/flows/enableapi?apiid=calendar-json.googleapis.com).

### 2. Configure Credentials
1. Go to **APIs & Services → OAuth consent screen**.
2. Select **External** as the user type and create the application (the application name can be anything).
3. In the consent screen overview, navigate to the **Audience** panel and click **Publish App**.
![Publishing project](img/publish.png)
4. Create OAuth credentials:
    * Go to **APIs & Services → Credentials**.
    * Click **Create Credentials → OAuth client ID**.
    * Select **Desktop app** as the Application type and click **Create**.
5. Download the JSON credentials file, rename it to `credentials.json`, and place it in the `src/main/resources/` directory.
6. In the project root directory, enter your school login credentials into `SchoolCredentials.json`.
7. (Optional) To sync to a specific calendar, modify the `calendarID` inside `options.json` in the project root.

---

### 3. First Launch (Initial Authentication)
1. The first launch must be executed on a machine with a Graphical User Interface (GUI) and a web browser.
2. Run the application using Maven:
   ```bash
   mvn exec:java
   ```
   *(Note: Using WSL or Linux is recommended for running Maven)*
3. The console will display an OAuth authorization URL. Open this link in a browser logged into the target Google Account.
4. Since the application is unverified, Google will display a warning screen:
   ![Verification Warning](img/Verification.png)
5. Click **Advanced**.
6. Click **Go to [App Name] (unsafe)**.
7. Review the requested permissions and click **Continue** (or **Next**).
   ![Google Access Authorization](img/Verification2.png)
8. Once you see the message *"Received verification code. You may close this window."*, the initial setup is complete, and event synchronization will begin.

---

### 4. Deployment to Server

#### Option A: Packaged JAR File (Recommended)
1. Build the executable JAR package:
   ```bash
   mvn clean package
   ```
2. Locate the compiled file in the `target/` directory (e.g., `Plan_zajec-1.0-SNAPSHOT.jar`).
3. Copy the file to your server alongside the necessary configuration files, keeping this structure:
   ```text
   ├── Plan_zajec-1.0-SNAPSHOT.jar
   ├── SchoolCredentials.json
   ├── options.json
   └── tokens/
       └── StoredCredential
   ```
4. Execute the application on the server:
   ```bash
   java -jar Plan_zajec-1.0-SNAPSHOT.jar
   ```

#### Option B: Full Source Code Copy
1. Create an archive (`.zip` or `.tar.gz`) of the project repository.
2. Extract the archive on your server.
3. Run the application using Maven:
   ```bash
   mvn exec:java
   ```