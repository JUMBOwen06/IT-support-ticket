package SourceCode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Plain-Java tests, no libraries needed. Run: java SourceCode.TicketManagerTest
public final class TicketManagerTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws IOException {
        run("new tickets get sequential IDs and start Open", TicketManagerTest::createAssignsIdsAndOpenStatus);
        run("responding and closing update status and history", TicketManagerTest::respondAndClose);
        run("closing without notes adds no history entry", TicketManagerTest::closeWithoutNotes);
        run("tickets survive a save and reload unchanged", TicketManagerTest::saveAndReload);
        run("customer lookup needs the matching email", TicketManagerTest::lookupNeedsEmail);
        run("listing by status filters correctly", TicketManagerTest::listByStatus);
        run("listing by category filters correctly", TicketManagerTest::listByCategory);
        run("files saved before categories load as Other", TicketManagerTest::fileWithoutCategoryLoads);
        run("unreadable file is kept aside, not overwritten", TicketManagerTest::corruptFileIsBackedUp);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void createAssignsIdsAndOpenStatus(Path dir) {
        TicketManager manager = newManager(dir);
        TicketInfo first = manager.createTicket("Ana", "ana@x.com", TicketCategory.OTHER, "VPN", "Can't connect");
        TicketInfo second = manager.createTicket("Bob", "bob@x.com", TicketCategory.OTHER, "Email", "No mail");
        check(first.getTicketId() == 1, "first ID should be 1, was " + first.getTicketId());
        check(second.getTicketId() == 2, "second ID should be 2, was " + second.getTicketId());
        check(first.getStatus() == TicketStatus.OPEN, "new ticket should be Open");
        check(first.getResponses().isEmpty(), "new ticket should have no history");
    }

    private static void respondAndClose(Path dir) {
        TicketManager manager = newManager(dir);
        TicketInfo ticket = manager.createTicket("Ana", "ana@x.com", TicketCategory.OTHER, "VPN", "Can't connect");
        manager.addResponse(ticket, "Bob", "Restart the router");
        check(ticket.getStatus() == TicketStatus.RESPONDED, "should be Responded after a reply");
        check(ticket.getResponses().get(0).endsWith("Bob: Restart the router"), "reply should be recorded");
        manager.closeTicket(ticket, "Fixed");
        check(ticket.getStatus() == TicketStatus.CLOSED, "should be Closed");
        check(ticket.getResponses().get(1).endsWith("System: Closing notes: Fixed"), "notes should be recorded");
    }

    private static void closeWithoutNotes(Path dir) {
        TicketManager manager = newManager(dir);
        TicketInfo ticket = manager.createTicket("Ana", "ana@x.com", TicketCategory.OTHER, "VPN", "Can't connect");
        manager.closeTicket(ticket, "   ");
        check(ticket.getStatus() == TicketStatus.CLOSED, "should be Closed");
        check(ticket.getResponses().isEmpty(), "blank notes should not be recorded");
    }

    private static void saveAndReload(Path dir) {
        TicketManager manager = newManager(dir);
        // Characters the save format has to escape.
        TicketInfo original = manager.createTicket("Zoë = O'Neil", "zoe@x.com", TicketCategory.NETWORK,
                "Key: value # not a comment",
                "Path C:\\Users\\zoe\nsecond line");
        manager.addResponse(original, "Bob", "a=b: c \\ d");
        manager.createTicket("Cy", "cy@x.com", TicketCategory.OTHER, "Printer", "Jammed");

        List<TicketInfo> reloaded = newManager(dir).listTickets();
        check(reloaded.size() == 2, "should reload 2 tickets, got " + reloaded.size());
        TicketInfo copy = reloaded.get(0);
        check(copy.getDetailedView().equals(original.getDetailedView()), "reloaded ticket should match:\n"
                + original.getDetailedView() + "--- but was ---\n" + copy.getDetailedView());
        check(copy.getCreatedAt().equals(original.getCreatedAt()), "created time should match exactly");
        check(copy.getCategory() == TicketCategory.NETWORK, "category should survive reload");
        check(copy.getStatus() == TicketStatus.RESPONDED, "status should survive reload");
        check(newManager(dir).createTicket("D", "d@x.com", TicketCategory.OTHER, "p", "d").getTicketId() == 3,
                "IDs should continue after reload");
    }

    private static void lookupNeedsEmail(Path dir) {
        TicketManager manager = newManager(dir);
        manager.createTicket("Ana", "ana@x.com", TicketCategory.OTHER, "VPN", "Can't connect");
        check(manager.findTicketForUser(1, "ana@x.com").isPresent(), "right email should find it");
        check(manager.findTicketForUser(1, " ANA@X.com ").isPresent(), "email match should ignore case and spaces");
        check(manager.findTicketForUser(1, "bob@x.com").isEmpty(), "wrong email should not find it");
        check(manager.findTicketForUser(2, "ana@x.com").isEmpty(), "wrong ID should not find it");
    }

    private static void listByStatus(Path dir) {
        TicketManager manager = newManager(dir);
        TicketInfo a = manager.createTicket("A", "a@x.com", TicketCategory.OTHER, "p", "d");
        manager.createTicket("B", "b@x.com", TicketCategory.OTHER, "p", "d");
        manager.closeTicket(a, "");
        check(manager.listTicketsByStatus(TicketStatus.OPEN).size() == 1, "should be 1 open ticket");
        check(manager.listTicketsByStatus(TicketStatus.CLOSED).get(0) == a, "closed list should hold ticket A");
    }

    private static void listByCategory(Path dir) {
        TicketManager manager = newManager(dir);
        TicketInfo printer = manager.createTicket("A", "a@x.com", TicketCategory.HARDWARE, "Printer", "Jammed");
        manager.createTicket("B", "b@x.com", TicketCategory.SOFTWARE, "Excel", "Crashes");
        List<TicketInfo> hardware = manager.listTicketsByCategory(TicketCategory.HARDWARE);
        check(hardware.size() == 1 && hardware.get(0) == printer, "hardware list should hold only the printer ticket");
        check(manager.listTicketsByCategory(TicketCategory.NETWORK).isEmpty(), "network list should be empty");
    }

    private static void fileWithoutCategoryLoads(Path dir) throws IOException {
        // A ticket file as saved before categories were added.
        Files.writeString(dir.resolve("tickets.dat"), String.join("\n",
                "format=1", "ids=1",
                "ticket.1.name=Ana", "ticket.1.email=ana@x.com", "ticket.1.purpose=VPN",
                "ticket.1.description=Down", "ticket.1.status=OPEN",
                "ticket.1.created=2026-12-18T09:00", "ticket.1.updated=2026-12-18T09:00",
                "ticket.1.responses=0"));
        List<TicketInfo> loaded = newManager(dir).listTickets();
        check(loaded.size() == 1, "old ticket should load, got " + loaded.size());
        check(loaded.get(0).getCategory() == TicketCategory.OTHER, "old ticket should be filed under Other");
    }

    private static void corruptFileIsBackedUp(Path dir) throws IOException {
        Path data = dir.resolve("tickets.dat");
        Files.writeString(data, "not a ticket file");
        TicketManager manager = newManager(dir);
        check(manager.listTickets().isEmpty(), "should start empty");
        check(!Files.exists(data), "unreadable file should be moved away");
        List<Path> backups;
        try (Stream<Path> files = Files.list(dir)) {
            backups = files.filter(p -> p.getFileName().toString().startsWith("tickets.dat.corrupt-"))
                    .collect(Collectors.toList());
        }
        check(backups.size() == 1, "should be exactly one backup, found " + backups.size());
        check(Files.readString(backups.get(0)).equals("not a ticket file"), "backup should keep the original bytes");
    }

    private static TicketManager newManager(Path dir) {
        return new TicketManager(dir.resolve("tickets.dat"), dir.resolve("TicketLog.txt"));
    }

    private interface TestBody {
        void run(Path dir) throws IOException;
    }

    // Each test gets its own empty temp folder so tests can't affect each other or real data.
    private static void run(String name, TestBody body) throws IOException {
        Path dir = Files.createTempDirectory("ticket-test");
        try {
            body.run(dir);
            passed++;
            System.out.println("PASS  " + name);
        } catch (AssertionError | RuntimeException e) {
            failed++;
            System.out.println("FAIL  " + name + "\n      " + e.getMessage());
        } finally {
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : (Iterable<Path>) files::iterator) {
                    Files.delete(file);
                }
            }
            Files.delete(dir);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
