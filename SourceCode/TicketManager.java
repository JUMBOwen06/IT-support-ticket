package SourceCode;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TicketManager {
    private static final Path PROJECT_ROOT = Paths.get(System.getProperty("user.dir"));
    private static final String LOG_DIRECTORY_NAME = "SupportLogs";
    private static final String DATA_FILE_NAME = "tickets.dat";
    private static final String LOG_FILE_NAME = "TicketLog.txt";

    private final Path dataFilePath;
    private final Path logFilePath;
    private final List<TicketInfo> tickets;

    public TicketManager() {
        this(resolveDataPath(), resolveLogPath());
    }

    public TicketManager(Path dataFilePath, Path logFilePath) {
        this.dataFilePath = dataFilePath;
        this.logFilePath = logFilePath;
        this.tickets = loadTickets();
    }

    public TicketInfo createTicket(String name, String email, String purpose, String description) {
        int nextId = tickets.stream().mapToInt(TicketInfo::getTicketId).max().orElse(0) + 1;
        TicketInfo ticket = new TicketInfo(nextId, name, email, purpose, description);
        tickets.add(ticket);
        persist();
        return ticket;
    }

    public List<TicketInfo> listTickets() {
        return new ArrayList<>(tickets);
    }

    public List<TicketInfo> listTicketsByStatus(TicketStatus status) {
        List<TicketInfo> filtered = new ArrayList<>();
        for (TicketInfo ticket : tickets) {
            if (ticket.getStatus() == status) {
                filtered.add(ticket);
            }
        }
        return filtered;
    }

    public Optional<TicketInfo> findTicketById(int id) {
        for (TicketInfo ticket : tickets) {
            if (ticket.getTicketId() == id) {
                return Optional.of(ticket);
            }
        }
        return Optional.empty();
    }

    public boolean addResponse(TicketInfo ticket, String responder, String message) {
        if (ticket == null) {
            return false;
        }
        ticket.addResponse(responder, message);
        persist();
        return true;
    }

    public boolean closeTicket(TicketInfo ticket, String closingNotes) {
        if (ticket == null) {
            return false;
        }
        ticket.closeTicket(closingNotes);
        persist();
        return true;
    }

    private List<TicketInfo> loadTickets() {
        if (!Files.exists(dataFilePath)) {
            return new ArrayList<>();
        }
        try (ObjectInputStream input = new ObjectInputStream(new FileInputStream(dataFilePath.toFile()))) {
            Object data = input.readObject();
            if (data instanceof List) {
                @SuppressWarnings("unchecked")
                List<TicketInfo> loaded = (List<TicketInfo>) data;
                return loaded;
            }
            System.err.println("Unable to load existing tickets: file does not contain a ticket list.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Unable to load existing tickets: " + e);
        }
        // Done after the try block so the file is closed; Windows cannot move an open file.
        backUpUnreadableDataFile();
        return new ArrayList<>();
    }

    // Moves the unreadable file aside so the next save cannot overwrite the tickets inside it.
    private void backUpUnreadableDataFile() {
        Path backup = dataFilePath.resolveSibling(
                dataFilePath.getFileName() + ".corrupt-" + System.currentTimeMillis());
        try {
            Files.move(dataFilePath, backup);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + dataFilePath
                    + " and cannot back it up. Stopping so it is not overwritten.", e);
        }
        System.err.println("The unreadable file was kept as " + backup.getFileName()
                + ". Starting with no tickets.");
    }

    private void persist() {
        Path tempFile = dataFilePath.resolveSibling(dataFilePath.getFileName() + ".tmp");
        try {
            try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(tempFile.toFile()))) {
                output.writeObject(new ArrayList<>(tickets));
            }
            // Swap the finished file in one step, so a crash mid-save never leaves a half-written tickets.dat.
            Files.move(tempFile, dataFilePath, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            System.err.println("Failed to save tickets: " + e.getMessage());
        }
        writeLog();
    }

    private void writeLog() {
        List<String> lines = new ArrayList<>();
        lines.add("Ticket log generated: " + LocalDateTime.now());
        lines.add("Total tickets: " + tickets.size());
        lines.add("");
        for (TicketInfo ticket : tickets) {
            lines.add(ticket.getSummary());
        }
        try {
            Path parent = logFilePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(logFilePath, lines);
        } catch (IOException e) {
            System.err.println("Failed to write ticket log: " + e.getMessage());
        }
    }

    private static Path resolveDataPath() {
        return PROJECT_ROOT.resolve(DATA_FILE_NAME);
    }

    private static Path resolveLogPath() {
        Path logDir = PROJECT_ROOT.resolve(LOG_DIRECTORY_NAME);
        try {
            Files.createDirectories(logDir);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to initialize log directory", e);
        }
        return logDir.resolve(LOG_FILE_NAME);
    }
}

