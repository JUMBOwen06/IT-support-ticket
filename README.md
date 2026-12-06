# Online Support System
 
A terminal-based IT support ticket system written in Java. Users submit support tickets and check their status; support agents log in to view, respond to, and close tickets. Tickets persist between runs.
 
Built as a team project for COMP 2663 (Software Engineering 1) at Acadia University by **Owen Fugger** and **Quinn Jordan** (team MNOQ).
 
## Features
 
- Submit a ticket (name, email, purpose, description) and get a unique ticket ID
- Look up a ticket's status and full response history by ID
- Agent login with a 3-attempt limit
- Agent menu: list open tickets, list all tickets, respond to a ticket, close a ticket with notes, view ticket details
- Ticket statuses: Open → Responded → Closed, with timestamps for creation and last update
- Tickets saved to `tickets.dat`; a readable summary is written to `SupportLogs/TicketLog.txt`
- Saves are crash-safe (written to a temp file, then swapped in), and an unreadable `tickets.dat` is kept as `tickets.dat.corrupt-<time>` instead of being overwritten
 
## Project structure
 
```
SourceCode/
├── BaseSystem.java      # Entry point: main menu and agent menu
├── TicketManager.java   # Creates, finds, updates and saves tickets
├── TicketInfo.java      # A single ticket and its history
├── TicketStatus.java    # Open / Responded / Closed
└── TicketLog.java       # Utility that prints every saved ticket
```
 
## Running it
 
Requires Java 11 or newer. From the folder that contains `SourceCode/`:
 
```
javac SourceCode/*.java
java SourceCode.BaseSystem
```
 
To print every saved ticket:
 
```
java SourceCode.TicketLog
```
 
## Known limitations
 
This is the version as submitted for the course. Planned improvements:
 
- The agent password is hardcoded in the source
- Tickets are saved with Java object serialization, which is unsafe to load from an untrusted file
- Ticket IDs are sequential and a status lookup needs only the ID, so other users' tickets can be viewed by guessing
- Category-based ticket assignment from the original requirements is not implemented yet
- No automated tests
 