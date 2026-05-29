package com.vega.erp.scheduler;

import com.vega.erp.model.Invoice;
import com.vega.erp.service.OutstandingService;
import com.vega.erp.service.WhatsAppService;
import javafx.application.Platform;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class ReminderScheduler {

    private final OutstandingService outstandingService;
    private final WhatsAppService whatsAppService;

    public ReminderScheduler(OutstandingService outstandingService, WhatsAppService whatsAppService) {
        this.outstandingService = outstandingService;
        this.whatsAppService = whatsAppService;
    }

    /**
     * Runs every day at 9:00 AM.
     * We also run it periodically with a longer initial delay for demonstration/logging.
     */
    @Scheduled(cron = "0 0 9 * * ?")
    public void runDailyReminders() {
        System.out.println("Starting daily payment reminder check...");
        processOverdueReminders();
    }

    /**
     * Scheduled reminder check that runs every hour to check for new pending reminders
     * that haven't been sent in the last 3 days.
     */
    public void processOverdueReminders() {
        List<Invoice> pendingInvoices = outstandingService.getPendingInvoices();
        LocalDate today = LocalDate.now();

        // Filter invoices: Overdue and either never reminded, or reminded more than 3 days ago
        List<Invoice> overdueInvoices = pendingInvoices.stream()
                .filter(inv -> inv.getDueDate() != null && inv.getDueDate().isBefore(today))
                .filter(inv -> inv.getLastReminderSentDate() == null || inv.getLastReminderSentDate().isBefore(today.minusDays(3)))
                .toList();

        if (overdueInvoices.isEmpty()) {
            System.out.println("No overdue invoices requiring reminders today.");
            return;
        }

        System.out.println("Found " + overdueInvoices.size() + " overdue invoices. Processing WhatsApp reminders...");

        // Limit the number of automatic popups in one go to prevent browser flooding.
        // We limit to max 3 reminders per batch in the desktop browser simulation.
        int limit = Math.min(overdueInvoices.size(), 3);
        for (int i = 0; i < limit; i++) {
            Invoice inv = overdueInvoices.get(i);
            final int index = i;
            
            // Run on JavaFX Thread since Desktop.browse() might need the UI thread
            Platform.runLater(() -> {
                try {
                    // Stagger the browsers opening so they don't open simultaneously
                    Thread.sleep(index * 2500L);
                    System.out.println("Triggering payment reminder popup for Invoice: " + inv.getInvoiceNumber());
                    whatsAppService.sendPaymentReminder(inv);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    System.err.println("Failed to trigger reminder for " + inv.getInvoiceNumber() + ": " + e.getMessage());
                }
            });
        }

        if (overdueInvoices.size() > 3) {
            System.out.println("Warning: There are " + (overdueInvoices.size() - 3) + " more overdue invoices. " +
                    "Only the first 3 were triggered to prevent overloading the browser/operator.");
        }
    }
}
