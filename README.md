# Online Support System
 
A terminal-based IT support ticket system written in Java. Users submit support tickets and check their status; support agents log in to view, respond to, and close tickets. Tickets persist between runs.
 
![Main menu of the Online Support System in a terminal](docs/main-menu.png)

Built as a team project for COMP 2663 (Software Engineering 1) at Acadia University by **Owen Fugger** and **Quinn Jordan** (team MNOQ).
 
## Features
 
- Submit a ticket (name, email, category, purpose, description) and get a unique ticket ID
- Categories: Hardware, Software, Network, Account & Access, Other
- Look up a ticket's status and full response history by ID plus the email it was submitted with
- Agent login with a 3-attempt limit; the password comes from the `SUPPORT_AGENT_PASSWORD` environment variable
- Agent menu: list open tickets, list all tickets, list tickets by category, respond to a ticket, close a ticket with notes, view ticket details
- Ticket statuses: Open → Responded → Closed, with timestamps for creation and last update
- Tickets saved to `tickets.dat` as plain text (key=value); a readable summary is written to `SupportLogs/TicketLog.txt`
- Cleaner terminal interface: menus redrawn on a clear screen, ticket lists as aligned tables, color-coded statuses, a hidden password prompt, and checks for blank fields and mistyped emails. Colors switch off automatically when input or output is piped, or when the `NO_COLOR` environment variable is set
- Saves are crash-safe (written to a temp file, then swapped in), and an unreadable `tickets.dat` is kept as `tickets.dat.corrupt-<time>` instead of being overwritten
 
## Project structure
 
```
SourceCode/
├── BaseSystem.java      # Entry point: main menu and agent menu
├── TicketManager.java   # Creates, finds, updates and saves tickets
├── TicketInfo.java      # A single ticket and its history
├── TicketStatus.java    # Open / Responded / Closed
├── TicketCategory.java  # Hardware / Software / Network / Account & Access / Other
├── TicketLog.java       # Utility that prints every saved ticket
└── TicketManagerTest.java  # Automated tests (no libraries needed)
```
 
## Running it
 
Requires Java 11 or newer. From the folder that contains `SourceCode/`:
 
```
javac SourceCode/*.java
java SourceCode.BaseSystem
```

Agent login stays disabled until you set a password for the terminal session:

```
export SUPPORT_AGENT_PASSWORD="choose-a-password"     # bash / WSL / macOS
$env:SUPPORT_AGENT_PASSWORD = "choose-a-password"     # PowerShell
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
 
## Changes since submission

The limitations of the version submitted for the course (hardcoded password, unsafe save format, guessable ticket lookups, no categories, no tests) have since been fixed. See `change_log.txt` for what changed and why.
