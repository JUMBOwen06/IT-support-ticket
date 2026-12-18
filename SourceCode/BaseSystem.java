//~~~~~~~~~~~~~~
// Base for online support system
// 22/10/25
// Comp 2663
//~~~~~~~~~~~~~

package SourceCode;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

public class BaseSystem {
    private static final String PASSWORD_ENV_VAR = "SUPPORT_AGENT_PASSWORD";
    private static final int WIDTH = 64;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Colors, screen clearing and pauses only in a real terminal, so piped input/output stays plain.
    // Setting NO_COLOR (the common convention) turns them off too.
    // shortcut: on Java 22+ System.console() is non-null even when piped; use System.console().isTerminal()
    // once the project requires Java 22.
    private static final Console CONSOLE = System.console();
    private static final boolean FANCY = CONSOLE != null && System.getenv("NO_COLOR") == null;
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";

    public static void main(String[] args) {
        TicketManager ticketManager = new TicketManager();

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                clearScreen();
                banner("ONLINE SUPPORT SYSTEM", "IT help desk");
                System.out.println();
                menuOption("1", "Submit a new support ticket");
                menuOption("2", "Check the status of a ticket");
                menuOption("3", "Support agent login");
                menuOption("4", "Exit");
                System.out.println();
                String selection = prompt(scanner, "Choose an option: ");
                switch (selection) {
                    case "1":
                        handleTicketSubmission(scanner, ticketManager);
                        pause(scanner);
                        break;
                    case "2":
                        handleTicketStatusLookup(scanner, ticketManager);
                        pause(scanner);
                        break;
                    case "3":
                        handleSupportAgentSession(scanner, ticketManager);
                        break;
                    case "4":
                        running = false;
                        System.out.println();
                        System.out.println("Thank you for using the Online Support System. Goodbye!");
                        break;
                    default:
                        error("Invalid option. Please enter a number from 1 to 4.");
                        pause(scanner);
                }
            }
        } catch (NoSuchElementException endOfInput) {
            // Ctrl+D / Ctrl+Z, or piped input ran out: leave quietly instead of with a stack trace.
            System.out.println();
            System.out.println("Goodbye!");
        }
    }

    private static void handleTicketSubmission(Scanner scanner, TicketManager manager) {
        section("Submit a New Ticket");
        String name = promptRequired(scanner, "Your name: ");
        String email = promptEmail(scanner);
        TicketCategory category = promptForCategory(scanner);
        String purpose = promptRequired(scanner, "Purpose (short summary): ");
        String description = promptRequired(scanner, "Describe the problem: ");

        TicketInfo ticket = manager.createTicket(name, email, category, purpose, description);
        System.out.println();
        success("Ticket created. Your ticket ID is #" + ticket.getTicketId() + ".");
        hint("Keep this ID and your email: you need both to check the ticket's status.");
    }

    private static void handleTicketStatusLookup(Scanner scanner, TicketManager manager) {
        section("Check Ticket Status");
        Optional<Integer> ticketId = parseId(prompt(scanner, "Ticket ID: ").replaceFirst("^#", ""));
        String email = prompt(scanner, "Email used on the ticket: ");
        Optional<TicketInfo> ticket = ticketId.flatMap(id -> manager.findTicketForUser(id, email));
        System.out.println();
        if (ticket.isPresent()) {
            printTicket(ticket.get());
        } else {
            // One message for a wrong ID or a wrong email, so lookups can't reveal which IDs exist.
            error("No ticket matches that ID and email. Please check both and try again.");
        }
    }

    private static void handleSupportAgentSession(Scanner scanner, TicketManager manager) {
        if (!authenticate(scanner)) {
            pause(scanner);
            return;
        }

        boolean agentActive = true;
        while (agentActive) {
            clearScreen();
            int openCount = manager.listTicketsByStatus(TicketStatus.OPEN).size();
            banner("SUPPORT AGENT CONSOLE", openCount + (openCount == 1 ? " open ticket" : " open tickets"));
            System.out.println();
            menuOption("1", "List open tickets");
            menuOption("2", "List all tickets");
            menuOption("3", "List tickets by category");
            menuOption("4", "Respond to a ticket");
            menuOption("5", "Close a ticket");
            menuOption("6", "View ticket details");
            menuOption("7", "Log out");
            System.out.println();
            String selection = prompt(scanner, "Choose an option: ");
            switch (selection) {
                case "1":
                    section("Open Tickets");
                    printTicketTable(manager.listTicketsByStatus(TicketStatus.OPEN));
                    break;
                case "2":
                    section("All Tickets");
                    printTicketTable(manager.listTickets());
                    break;
                case "3":
                    section("Tickets by Category");
                    TicketCategory category = promptForCategory(scanner);
                    section(category.getLabel() + " Tickets");
                    printTicketTable(manager.listTicketsByCategory(category));
                    break;
                case "4":
                    respondToTicket(scanner, manager);
                    break;
                case "5":
                    closeTicket(scanner, manager);
                    break;
                case "6":
                    viewTicketById(scanner, manager);
                    break;
                case "7":
                    agentActive = false;
                    break;
                default:
                    error("Invalid option. Please enter a number from 1 to 7.");
            }
            if (agentActive) {
                pause(scanner);
            }
        }
    }

    private static void respondToTicket(Scanner scanner, TicketManager manager) {
        section("Respond to a Ticket");
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Ticket ID to respond to: ");
        if (ticket.isEmpty()) {
            return;
        }
        hint("Responding to " + describe(ticket.get()));
        String responder = promptRequired(scanner, "Your name: ");
        String message = promptRequired(scanner, "Response: ");
        manager.addResponse(ticket.get(), responder, message);
        System.out.println();
        success("Response added to ticket #" + ticket.get().getTicketId() + ".");
    }

    private static void closeTicket(Scanner scanner, TicketManager manager) {
        section("Close a Ticket");
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Ticket ID to close: ");
        if (ticket.isEmpty()) {
            return;
        }
        hint("Closing " + describe(ticket.get()));
        String notes = prompt(scanner, "Closing notes (optional): ");
        manager.closeTicket(ticket.get(), notes);
        System.out.println();
        success("Ticket #" + ticket.get().getTicketId() + " closed.");
    }

    private static void viewTicketById(Scanner scanner, TicketManager manager) {
        section("Ticket Details");
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Ticket ID: ");
        if (ticket.isPresent()) {
            System.out.println();
            printTicket(ticket.get());
        }
    }

    private static boolean authenticate(Scanner scanner) {
        section("Support Agent Login");
        String expected = System.getenv(PASSWORD_ENV_VAR);
        if (expected == null || expected.isEmpty()) {
            error("Agent login is disabled. Set the " + PASSWORD_ENV_VAR + " environment variable to enable it.");
            return false;
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        int remainingAttempts = 3;
        while (remainingAttempts > 0) {
            String input = promptPassword(scanner, "Password: ");
            // Constant-time compare, so response timing doesn't reveal how much of a guess was right.
            if (MessageDigest.isEqual(expectedBytes, input.getBytes(StandardCharsets.UTF_8))) {
                success("Login successful.");
                return true;
            }
            remainingAttempts--;
            error("Incorrect password. Attempts left: " + remainingAttempts);
        }
        error("Too many failed attempts. Access denied.");
        return false;
    }

    // ---- Display helpers ----

    private static void printTicket(TicketInfo ticket) {
        System.out.println("  " + style("Ticket #" + ticket.getTicketId(), BOLD) + "   "
                + statusBadge(ticket.getStatus()));
        System.out.println(style("  " + "-".repeat(WIDTH - 2), DIM));
        field("Name", ticket.getUserName());
        field("Email", ticket.getUserEmail());
        field("Category", ticket.getCategory().getLabel());
        field("Purpose", ticket.getTicketPurpose());
        field("Description", ticket.getTicketDescription());
        field("Created", format(ticket.getCreatedAt()));
        field("Updated", format(ticket.getUpdatedAt()));
        System.out.println();
        System.out.println("  " + style("History", BOLD));
        if (ticket.getResponses().isEmpty()) {
            System.out.println(style("    (no responses yet)", DIM));
        }
        for (String response : ticket.getResponses()) {
            System.out.println("    - " + response);
        }
    }

    private static void printTicketTable(List<TicketInfo> tickets) {
        if (tickets.isEmpty()) {
            System.out.println(style("  No tickets to display.", DIM));
            return;
        }
        // Pad before coloring: color codes would otherwise count toward the column width.
        System.out.println(style(String.format("  %-6s%-11s%-18s%s", "ID", "STATUS", "CATEGORY", "PURPOSE"), BOLD));
        for (TicketInfo ticket : tickets) {
            System.out.println(String.format("  %-6s", "#" + ticket.getTicketId())
                    + style(String.format("%-11s", ticket.getStatus().getLabel()), statusColor(ticket.getStatus()))
                    + String.format("%-18s%s", ticket.getCategory().getLabel(),
                            truncate(ticket.getTicketPurpose(), WIDTH - 37)));
        }
        System.out.println();
        hint(tickets.size() + (tickets.size() == 1 ? " ticket" : " tickets"));
    }

    private static void banner(String title, String subtitle) {
        String line = "=".repeat(WIDTH);
        System.out.println(style(line, CYAN));
        System.out.println(style(center(title), BOLD));
        System.out.println(style(center(subtitle), DIM));
        System.out.println(style(line, CYAN));
    }

    private static void section(String title) {
        System.out.println();
        System.out.println(style(title, BOLD));
        System.out.println(style("-".repeat(title.length()), CYAN));
    }

    private static void menuOption(String key, String label) {
        System.out.println("  " + style("[" + key + "]", CYAN) + " " + label);
    }

    private static void field(String label, String value) {
        System.out.println("  " + style(String.format("%-13s", label + ":"), DIM) + value);
    }

    private static void success(String message) {
        System.out.println(style("  [OK] " + message, GREEN));
    }

    private static void error(String message) {
        System.out.println(style("  [!] " + message, RED));
    }

    private static void hint(String message) {
        System.out.println(style("  " + message, DIM));
    }

    private static String statusBadge(TicketStatus status) {
        return style("[" + status.getLabel() + "]", statusColor(status));
    }

    private static String statusColor(TicketStatus status) {
        switch (status) {
            case OPEN:
                return YELLOW;
            case RESPONDED:
                return CYAN;
            default:
                return GREEN;
        }
    }

    private static String describe(TicketInfo ticket) {
        return "#" + ticket.getTicketId() + " - " + ticket.getTicketPurpose() + " (" + ticket.getStatus().getLabel()
                + ")";
    }

    private static String style(String text, String code) {
        return FANCY ? code + text + RESET : text;
    }

    private static void clearScreen() {
        if (FANCY) {
            System.out.print("\u001B[H\u001B[2J");
            System.out.flush();
        }
    }

    // Without a cleared screen nothing scrolls away, so piped runs don't need to stop here.
    private static void pause(Scanner scanner) {
        if (FANCY) {
            System.out.println();
            System.out.print(style("  Press Enter to continue...", DIM));
            readLine(scanner);
        }
    }

    private static String center(String text) {
        return " ".repeat(Math.max(0, (WIDTH - text.length()) / 2)) + text;
    }

    private static String truncate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }

    private static String format(LocalDateTime time) {
        return DATE_FORMAT.format(time);
    }

    // ---- Input helpers ----

    private static String prompt(Scanner scanner, String message) {
        System.out.print("  " + message);
        return readLine(scanner).trim();
    }

    // In a terminal every read goes through the Console, because the hidden password prompt does too:
    // mixing it with Scanner lets Scanner buffer the password line, leaving the password prompt waiting.
    private static String readLine(Scanner scanner) {
        if (!FANCY) {
            return scanner.nextLine();
        }
        String line = CONSOLE.readLine();
        if (line == null) {
            throw new NoSuchElementException("end of input");
        }
        return line;
    }

    private static String promptRequired(Scanner scanner, String message) {
        while (true) {
            String value = prompt(scanner, message);
            if (!value.isEmpty()) {
                return value;
            }
            error("This can't be left blank.");
        }
    }

    // The email is the customer's only way back into their ticket, so catch obvious typos.
    private static String promptEmail(Scanner scanner) {
        while (true) {
            String email = promptRequired(scanner, "Your email: ");
            if (email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                return email;
            }
            error("That doesn't look like an email address (e.g. name@example.com).");
        }
    }

    // Hides the password as it's typed when running in a real terminal.
    private static String promptPassword(Scanner scanner, String message) {
        if (FANCY) {
            char[] password = CONSOLE.readPassword("  " + message);
            if (password == null) {
                throw new NoSuchElementException("end of input");
            }
            return new String(password);
        }
        return prompt(scanner, message);
    }

    private static TicketCategory promptForCategory(Scanner scanner) {
        TicketCategory[] categories = TicketCategory.values();
        for (int i = 0; i < categories.length; i++) {
            menuOption(String.valueOf(i + 1), categories[i].getLabel());
        }
        while (true) {
            Optional<Integer> choice = parseId(prompt(scanner, "Category (1-" + categories.length + "): "));
            if (choice.isPresent() && choice.get() >= 1 && choice.get() <= categories.length) {
                return categories[choice.get() - 1];
            }
            error("Please enter a number from the list.");
        }
    }

    private static Optional<TicketInfo> promptForTicket(Scanner scanner, TicketManager manager, String message) {
        Optional<Integer> ticketId = parseId(prompt(scanner, message).replaceFirst("^#", ""));
        if (ticketId.isEmpty()) {
            error("That isn't a valid ticket ID.");
            return Optional.empty();
        }
        Optional<TicketInfo> ticket = manager.findTicketById(ticketId.get());
        if (ticket.isEmpty()) {
            error("No ticket with ID #" + ticketId.get() + ".");
        }
        return ticket;
    }

    private static Optional<Integer> parseId(String input) {
        try {
            return Optional.of(Integer.parseInt(input));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }
}
