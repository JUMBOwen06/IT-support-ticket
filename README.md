# Online Support System
 
A terminal-based IT support ticket system written in Java. Users submit support tickets and check their status; support agents log in to view, respond to, and close tickets. Tickets persist between runs.
 
Built as a team project for COMP 2663 (Software Engineering 1) at Acadia University by **Owen Fugger** and **Quinn Jordan** (team MNOQ).
 
## Features
 
- Submit a ticket (name, email, purpose, description) and get a unique ticket ID
- Look up a ticket's status and full response history by ID plus the email it was submitted with
- Agent login with a 3-attempt limit; the password comes from the `SUPPORT_AGENT_PASSWORD` environment variable
- Agent menu: list open tickets, list all tickets, respond to a ticket, close a ticket with notes, view ticket details
- Ticket statuses: Open → Responded → Closed, with timestamps for creation and last update
- Tickets saved to `tickets.dat` as plain text (key=value); a readable summary is written to `SupportLogs/TicketLog.txt`
- Saves are crash-safe (written to a temp file, then swapped in), and an unreadable `tickets.dat` is kept as `tickets.dat.corrupt-<time>` instead of being overwritten
 
## Project structure
 
```
SourceCode/
├── BaseSystem.java      # Entry point: main menu and agent menu
├── TicketManager.java   # Creates, finds, updates and saves tickets
├── TicketInfo.java      # A single ticket and its history
├── TicketStatus.java    # Open / Responded / Closed
├── TicketLog.java       # Utility that prints every saved ticket
└── TicketManagerTest.java  # Automated tests (no libraries needed)
```
 
## Running it
 
Requires Java 11 or newer. From the folder that contains `SourceCode/`:
 
```
javac SourceCode/*.java
java SourceCode.BaseSystem
```

Agent login stays disabled until you set a password, e.g. in PowerShell:

```
$env:SUPPORT_AGENT_PASSWORD = "choose-a-password"
```
 
To print every saved ticket:
 
```
java SourceCode.TicketLog
```

To run the tests (they use temporary folders and never touch your real `tickets.dat`):

```
java SourceCode.TicketManagerTest
```

It prints PASS/FAIL per test and exits with code 1 if any fail. The "Unable to load existing tickets" message it prints is expected: one test feeds it a corrupt file on purpose.
 
## Known limitations
 
This is the version as submitted for the course. Planned improvements:
 
- Category-based ticket assignment from the original requirements is not implemented yet
 