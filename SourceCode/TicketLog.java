package SourceCode;

import java.util.List;

public final class TicketLog {

    private TicketLog() {
    }

    public static void main(String[] args) {
        TicketManager manager = new TicketManager();
        List<TicketInfo> tickets = manager.listTickets();
        if (tickets.isEmpty()) {
            System.out.println("No tickets logged yet.");
            return;
        }
        for (TicketInfo ticket : tickets) {
            System.out.println(ticket.getDetailedView());
            System.out.println("-----------------------------------------");
        }
    }
}
