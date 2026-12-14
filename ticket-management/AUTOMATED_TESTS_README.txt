Ticket Management - Automated service tests

Added:
src/test/java/com/ticketmanagement/service/TicketServiceTest.java

The suite tests ticket ownership, role-aware visibility, agent assignment,
status transitions, resolution notes, missing-ticket handling and pagination.

Run from the project root (the folder containing pom.xml):
Windows PowerShell:
    .\mvnw.cmd test

Linux/macOS:
    ./mvnw test

Note:
The test suite has been added but could not be executed in this environment
because the Maven wrapper could not download Maven from Maven Central.
Run it on your computer and share any test failure output.

The current application.properties in the uploaded project contains
database credentials and a JWT signing secret. Rotate these values and
move them to environment variables before sharing or deploying the app.
