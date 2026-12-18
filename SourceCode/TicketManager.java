package SourceCode;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.StringJoiner;

public class TicketManager {
    private static final String FORMAT_VERSION = "1";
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

    public TicketInfo createTicket(String name, String email, TicketCategory category, String purpose,
            String description) {
        int nextId = tickets.stream().mapToInt(TicketInfo::getTicketId).max().orElse(0) + 1;
        TicketInfo ticket = new TicketInfo(nextId, name, email, category, purpose, description);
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

    public List<TicketInfo> listTicketsByCategory(TicketCategory category) {
        List<TicketInfo> filtered = new ArrayList<>();
        for (TicketInfo ticket : tickets) {
            if (ticket.getCategory() == category) {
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

    // For customers: the email acts as proof the ticket is theirs.
    public Optional<TicketInfo> findTicketForUser(int id, String email) {
        return findTicketById(id).filter(ticket -> ticket.getUserEmail().equalsIgnoreCase(email.trim()));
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
        try {
            return readTickets();
        } catch (IOException | RuntimeException e) {
            System.err.println("Unable to load existing tickets: " + e);
        }
        // Done after readTickets has closed the file; Windows cannot move an open file.
        backUpUnreadableDataFile();
        return new ArrayList<>();
    }

    // Plain-text format (key=value), so loading a file can only ever produce data, never run code.
    private List<TicketInfo> readTickets() throws IOException {
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(dataFilePath, StandardCharsets.UTF_8)) {
            props.load(reader);
        }
        if (!FORMAT_VERSION.equals(props.getProperty("format"))) {
            throw new IOException("not a version " + FORMAT_VERSION + " ticket file");
        }
        List<TicketInfo> loaded = new ArrayList<>();
        String ids = require(props, "ids");
        if (ids.isEmpty()) {
            return loaded;
        }
        for (String id : ids.split(",")) {
            String key = "ticket." + id + ".";
            int responseCount = Integer.parseInt(require(props, key + "responses"));
            List<String> responses = new ArrayList<>();
            for (int i = 0; i < responseCount; i++) {
                responses.add(require(props, key + "response." + i));
            }
            loaded.add(new TicketInfo(Integer.parseInt(id),
                    require(props, key + "name"),
                    require(props, key + "email"),
                    // Files saved before categories existed have none; file them under Other.
                    TicketCategory.valueOf(props.getProperty(key + "category", TicketCategory.OTHER.name())),
                    require(props, key + "purpose"),
                    require(props, key + "description"),
                    TicketStatus.valueOf(require(props, key + "status")),
                    LocalDateTime.parse(require(props, key + "created")),
                    LocalDateTime.parse(require(props, key + "updated")),
                    responses));
        }
        return loaded;
    }

    private static String require(Properties props, String key) throws IOException {
        String value = props.getProperty(key);
        if (value == null) {
            throw new IOException("missing " + key);
        }
        return value;
    }

    private void writeTickets(Path target) throws IOException {
        Properties props = new Properties();
        props.setProperty("format", FORMAT_VERSION);
        StringJoiner ids = new StringJoiner(",");
        for (TicketInfo ticket : tickets) {
            ids.add(String.valueOf(ticket.getTicketId()));
            String key = "ticket." + ticket.getTicketId() + ".";
            props.setProperty(key + "name", ticket.getUserName());
            props.setProperty(key + "email", ticket.getUserEmail());
            props.setProperty(key + "category", ticket.getCategory().name());
            props.setProperty(key + "purpose", ticket.getTicketPurpose());
            props.setProperty(key + "description", ticket.getTicketDescription());
            props.setProperty(key + "status", ticket.getStatus().name());
            props.setProperty(key + "created", ticket.getCreatedAt().toString());
            props.setProperty(key + "updated", ticket.getUpdatedAt().toString());
            List<String> responses = ticket.getResponses();
            props.setProperty(key + "responses", String.valueOf(responses.size()));
            for (int i = 0; i < responses.size(); i++) {
                props.setProperty(key + "response." + i, responses.get(i));
            }
        }
        props.setProperty("ids", ids.toString());
        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            props.store(writer, "Support tickets");
        }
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
            writeTickets(tempFile);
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

