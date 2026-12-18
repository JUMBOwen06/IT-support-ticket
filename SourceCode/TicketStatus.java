package SourceCode;

public enum TicketStatus {
    OPEN("Open"),
    RESPONDED("Responded"),
    CLOSED("Closed");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

