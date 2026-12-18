//~~~~~~~~~~~~~~
// Base for online support system
// 22/10/25
// Comp 2663
//~~~~~~~~~~~~~

package SourceCode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class BaseSystem {
    private static final String PASSWORD_ENV_VAR = "SUPPORT_AGENT_PASSWORD";

    public static void main(String[] args) {
        TicketManager ticketManager = new TicketManager();

        System.out.println("=========================================");
        System.out.println("     Welcome to the Online Support System");
        System.out.println("=========================================");

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMainMenu();
                String selection = scanner.nextLine().trim();
                switch (selection) {
                    case "1":
                        handleTicketSubmission(scanner, ticketManager);
                        break;
                    case "2":
                        handleTicketStatusLookup(scanner, ticketManager);
                        break;
                    case "3":
                        handleSupportAgentSession(scanner, ticketManager);
                        break;
                    case "4":
                        running = false;
                        System.out.println("Thank you for using the Online Support System.");
                        break;
                    default:
                        System.out.println("Invalid selection. Please try again.");
                }
            }
        }
    }

    private static void printMainMenu() {
        System.out.println();
        System.out.println("Main Menu");
        System.out.println("1. Submit a new support ticket");
        System.out.println("2. View ticket status");
        System.out.println("3. Admin login");
        System.out.println("4. Exit");
        System.out.print("Enter your choice: ");
    }

    private static void handleTicketSubmission(Scanner scanner, TicketManager manager) {
        System.out.println();
        System.out.println("Submit New Ticket");
        String name = prompt(scanner, "Enter your name: ");
        String email = prompt(scanner, "Enter your email: ");
        TicketCategory category = promptForCategory(scanner);
        String purpose = prompt(scanner, "Enter ticket purpose: ");
        String description = prompt(scanner, "Enter ticket description: ");

        TicketInfo ticket = manager.createTicket(name, email, category, purpose, description);
        System.out.println("Ticket created successfully!");
        System.out.println("Your ticket ID is: " + ticket.getTicketId());
    }

    private static void handleTicketStatusLookup(Scanner scanner, TicketManager manager) {
        System.out.println();
        System.out.println("Ticket Status");
        Optional<Integer> ticketId = parseId(prompt(scanner, "Enter your ticket ID: "));
        String email = prompt(scanner, "Enter the email used on the ticket: ");
        Optional<TicketInfo> ticket = ticketId.flatMap(id -> manager.findTicketForUser(id, email));
        // One message for a wrong ID or a wrong email, so lookups can't reveal which IDs exist.
        System.out.println(ticket.map(TicketInfo::getDetailedView)
                .orElse("No ticket matches that ID and email. Please check both and try again."));
    }

    private static void handleSupportAgentSession(Scanner scanner, TicketManager manager) {
        if (!authenticate(scanner)) {
            System.out.println("Returning to main menu...");
            return;
        }

        boolean agentActive = true;
        while (agentActive) {
            printAgentMenu();
            String selection = scanner.nextLine().trim();
            switch (selection) {
                case "1":
                    listTickets(manager.listTicketsByStatus(TicketStatus.OPEN), "Open Tickets");
                    break;
                case "2":
                    listTickets(manager.listTickets(), "All Tickets");
                    break;
                case "3":
                    TicketCategory category = promptForCategory(scanner);
                    listTickets(manager.listTicketsByCategory(category), category.getLabel() + " Tickets");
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
                    System.out.println("Invalid selection. Please try again.");
            }
        }
    }

    private static void printAgentMenu() {
        System.out.println();
        System.out.println("Support Agent Menu");
        System.out.println("1. List open tickets");
        System.out.println("2. List all tickets");
        System.out.println("3. List tickets by category");
        System.out.println("4. Respond to a ticket");
        System.out.println("5. Close a ticket");
        System.out.println("6. View ticket details by ID");
        System.out.println("7. Logout");
        System.out.print("Enter your choice: ");
    }

    private static void respondToTicket(Scanner scanner, TicketManager manager) {
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Enter ticket ID to respond to: ",
                "Ticket not found. No response recorded.");
        if (ticket.isEmpty()) {
            return;
        }
        String responder = prompt(scanner, "Enter your name: ");
        String message = prompt(scanner, "Enter response message: ");
        manager.addResponse(ticket.get(), responder, message);
        System.out.println("Response added successfully.");
    }

    private static void closeTicket(Scanner scanner, TicketManager manager) {
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Enter ticket ID to close: ",
                "Ticket not found. Nothing closed.");
        if (ticket.isEmpty()) {
            return;
        }
        String notes = prompt(scanner, "Enter closing notes (optional): ");
        manager.closeTicket(ticket.get(), notes);
        System.out.println("Ticket closed.");
    }

    private static void viewTicketById(Scanner scanner, TicketManager manager) {
        Optional<TicketInfo> ticket = promptForTicket(scanner, manager, "Enter ticket ID: ");
        if (ticket.isPresent()) {
            System.out.println(ticket.get().getDetailedView());
        } else {
            System.out.println("Ticket not found.");
        }
    }

    private static void listTickets(List<TicketInfo> tickets, String title) {
        System.out.println();
        System.out.println(title);
        if (tickets.isEmpty()) {
            System.out.println("No tickets to display.");
            return;
        }
        for (TicketInfo ticket : tickets) {
            System.out.println(ticket.getSummary());
        }
    }

    private static boolean authenticate(Scanner scanner) {
        String expected = System.getenv(PASSWORD_ENV_VAR);
        if (expected == null || expected.isEmpty()) {
            System.out.println("Agent login is disabled. Set the " + PASSWORD_ENV_VAR
                    + " environment variable to enable it.");
            return false;
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        int remainingAttempts = 3;
        while (remainingAttempts > 0) {
            String input = prompt(scanner, "Enter admin password: ");
            // Constant-time compare, so response timing doesn't reveal how much of a guess was right.
            if (MessageDigest.isEqual(expectedBytes, input.getBytes(StandardCharsets.UTF_8))) {
                System.out.println("Login successful.");
                return true;
            }
            remainingAttempts--;
            System.out.println("Incorrect password. Attempts left: " + remainingAttempts);
        }
        System.out.println("Too many failed attempts. Access denied.");
        return false;
    }

    private static TicketCategory promptForCategory(Scanner scanner) {
        TicketCategory[] categories = TicketCategory.values();
        System.out.println("Categories:");
        for (int i = 0; i < categories.length; i++) {
            System.out.println("  " + (i + 1) + ". " + categories[i].getLabel());
        }
        while (true) {
            Optional<Integer> choice = parseId(prompt(scanner, "Choose a category (1-" + categories.length + "): "));
            if (choice.isPresent() && choice.get() >= 1 && choice.get() <= categories.length) {
                return categories[choice.get() - 1];
            }
            System.out.println("Please enter a number from the list.");
        }
    }

    private static String prompt(Scanner scanner, String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    private static Optional<TicketInfo> promptForTicket(Scanner scanner, TicketManager manager, String promptMessage) {
        return promptForTicket(scanner, manager, promptMessage, "Ticket not found.");
    }

    private static Optional<TicketInfo> promptForTicket(Scanner scanner, TicketManager manager, String promptMessage,
            String notFoundMessage) {
        Optional<Integer> ticketId = parseId(prompt(scanner, promptMessage));
        if (ticketId.isEmpty()) {
            System.out.println("Invalid ID format.");
            return Optional.empty();
        }
        Optional<TicketInfo> ticket = manager.findTicketById(ticketId.get());
        if (ticket.isEmpty()) {
            System.out.println(notFoundMessage);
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
