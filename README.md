# SOEN 342 - Appointment Tracking System

## Project Description

An appointment tracking system that allows clinic staff to manage patients, appointments, consultations, referrals, waiting lists and healthcare professional availability.

## Team Members (Final Iteration) (third teamate dropped class)

- Nadir Taleb - 40276506
- Hanad-Keysse Mohamed Hassan - 40299566

### 1. Demo

The demo video will provide a walkthrough of the four critical use cases, as well as additional functionalities such as waiting list management, CSV import/export, iCalendar export and database persistence.

> [!IMPORTANT]
> Due to GitHub's file size limitations, our final demonstration video has been uploaded to YouTube. It can be accessed through the following link: https://youtu.be/5jn89TiAbBk


## Requirements

Java 17 or higher is required to run the application, and the SQLite JDBC library is already included in the project.

## Project Structure

- `archives/` - Contains the deliverables from Iterations 1, 2 and 3.
- `artefacts_final/` - Contains the updated UML diagrams and documentation for the final iteration.
- `code_final/code_final/` - Contains the final Java implementation, SQLite database and required library.

The code is separated into multiple files to give each class its own responsibility, following the object oriented design.

## Compilation and Execution

### 2. Compilation

Open Windows Command Prompt (CMD) inside the `code_final/code_final` directory and run:

```cmd
javac --release 17 -encoding UTF-8 -d out -cp lib/sqlite-jdbc-3.47.1.0.jar src/*.java
```

### 3. Staff Password Configuration

Run the following commands in the same terminal (it may be shown differently in the demo, but essentially you choose what passowrd for each Staff):

```cmd
set SOEN342_PASSWORD_S001=admin123
set SOEN342_PASSWORD_S002=doctor123
set SOEN342_PASSWORD_S003=nurse123
set SOEN342_PASSWORD_S004=doctor456
set SOEN342_PASSWORD_S005=doctor789
```

### 4. Execution

```cmd
java -cp "out;lib/sqlite-jdbc-3.47.1.0.jar" Main
```

### 5. Staff Accounts

| Staff ID | Name | Role | Demo Password |
|---|---|---|---|
| S001 | Nadir Taleb | Administrative Staff | admin123 |
| S002 | Hanad Mohammed | Family Physician | doctor123 |
| S003 | Keysse Hassan | Nurse | nurse123 |
| S004 | Amélie Tremblay | Family Physician | doctor456 |
| S005 | Marc Bouchard | Cardiologist | doctor789 |

S004 and S005 are added to the system after importing the sample CSV.


### 6. Importing Availability

Sign in as administrative staff (S001), select option 4 from the main menu and enter `demo.csv` as the file path.

The dates and times in the CSV should be adjusted to current or future dates and times before testing appointment booking.
