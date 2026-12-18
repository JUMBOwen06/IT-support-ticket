package SourceCode;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TicketInfo {
    private static final DateTimeFormatter DISPLAY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final int ticketId;
    private final String userName;
    private final String userEmail;
    private final TicketCategory category;
    private final String ticketPurpose;
    private final String ticketDescription;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private TicketStatus status;
    private final List<String> responses;

    // Constructor and mutators are package-private: only TicketManager should create or change
    // tickets, because it saves after every change.
    TicketInfo(int ticketId, String name, String email, TicketCategory category, String purpose, String desc) {
        this.ticketId = ticketId;
        this.userName = name;
        this.userEmail = email;
        this.category = category;
        this.ticketPurpose = purpose;
        this.ticketDescription = desc;
        this.status = TicketStatus.OPEN;
        this.responses = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = createdAt;
    }

    // Rebuilds a saved ticket; used by TicketManager when loading.
    TicketInfo(int ticketId, String name, String email, TicketCategory category, String purpose, String desc,
            TicketStatus status, LocalDateTime createdAt, LocalDateTime updatedAt, List<String> responses) {
        this.ticketId = ticketId;
        this.userName = name;
        this.userEmail = email;
        this.category = category;
        this.ticketPurpose = purpose;
        this.ticketDescription = desc;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.responses = new ArrayList<>(responses);
    }

    public int getTicketId() {
        return ticketId;
    }

    public String getUserName() {
        return userName;
    }

    String getUserEmail() {
        return userEmail;
    }

    String getTicketPurpose() {
        return ticketPurpose;
    }

    String getTicketDescription() {
        return ticketDescription;
    }

    public TicketCategory getCategory() {
        return category;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    void addResponse(String responder, String message) {
        String entry = String.format("%s - %s: %s", timestamp(LocalDateTime.now()), responder, message);
        responses.add(entry);
        status = TicketStatus.RESPONDED;
        updatedAt = LocalDateTime.now();
    }

    void closeTicket(String closingNotes) {
        if (closingNotes != null && !closingNotes.isBlank()) {
            addResponse("System", "Closing notes: " + closingNotes);
        }
        status = TicketStatus.CLOSED;
        updatedAt = LocalDateTime.now();
    }

    public List<String> getResponses() {
        return Collections.unmodifiableList(responses);
    }

    public String getDetailedView() {
        StringBuilder builder = new StringBuilder();
        builder.append("Ticket ID: ").append(ticketId).append("\n");
        builder.append("Name: ").append(userName).append("\n");
        builder.append("Email: ").append(userEmail).append("\n");
        builder.append("Category: ").append(category.getLabel()).append("\n");
        builder.append("Purpose: ").append(ticketPurpose).append("\n");
        builder.append("Description: ").append(ticketDescription).append("\n");
        builder.append("Status: ").append(status.getLabel()).append("\n");
        builder.append("Created: ").append(timestamp(createdAt)).append("\n");
        builder.append("Updated: ").append(timestamp(updatedAt)).append("\n");
        builder.append("Responses/History:\n");
        if (responses.isEmpty()) {
            builder.append("  (No responses yet)\n");
        } else {
            for (String response : responses) {
                builder.append("  - ").append(response).append("\n");
            }
        }
        return builder.toString();
    }

    public String getSummary() {
        return String.format("ID %d | %s | %s | %s", ticketId, category.getLabel(), ticketPurpose, status.getLabel());
    }

    private String timestamp(LocalDateTime time) {
        return DISPLAY_FORMAT.format(time);
    }

    @Override
    public String toString() {
        return getDetailedView();
    }
}