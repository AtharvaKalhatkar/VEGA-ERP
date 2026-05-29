package com.vega.erp.service;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.Party;
import com.vega.erp.model.ReminderLog;
import com.vega.erp.repository.ReminderLogRepository;
import org.springframework.stereotype.Service;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Service
public class WhatsAppService {

    private final ReminderLogRepository reminderLogRepository;

    public WhatsAppService(ReminderLogRepository reminderLogRepository) {
        this.reminderLogRepository = reminderLogRepository;
    }

    public void sendPaymentReminder(Invoice invoice) {
        Party party = invoice.getParty();
        String mobile = party.getMobileNumber();
        
        if (mobile == null || mobile.trim().isEmpty()) {
            System.err.println("Cannot send WhatsApp reminder: Mobile number missing for party " + party.getName());
            return;
        }

        // Clean up mobile number
        mobile = mobile.replaceAll("[^0-9]", "");
        if (!mobile.startsWith("91") && mobile.length() == 10) {
            mobile = "91" + mobile; // Assuming India default
        }

        // Calculate pending amount
        java.math.BigDecimal pendingAmount = invoice.getGrandTotal().subtract(invoice.getPaidAmount());

        // Construct message
        String message = String.format(
            "Dear %s,\n\nYour payment is pending for the following invoice:\n\n" +
            "Invoice: %s\nDate: %s\nPending Amount: ₹%s\n\n" +
            "Please clear the payment at the earliest.\n\nThank you.",
            party.getName(),
            invoice.getInvoiceNumber(),
            invoice.getInvoiceDate().toLocalDate().toString(),
            pendingAmount.toString()
        );

        try {
            String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8.toString());
            String whatsappUrl = "https://wa.me/" + mobile + "?text=" + encodedMessage;
            
            // Open default browser to send WhatsApp message
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(whatsappUrl));
                
                // Log reminder
                ReminderLog log = new ReminderLog();
                log.setInvoice(invoice);
                log.setParty(party);
                log.setReminderType("WHATSAPP");
                log.setSentAt(LocalDateTime.now());
                log.setMessagePreview(message.substring(0, Math.min(message.length(), 250)));
                log.setStatus("DELIVERED");
                reminderLogRepository.save(log);
                
                // Update Invoice
                invoice.setLastReminderSentDate(java.time.LocalDate.now());
                // Note: The caller (OutstandingService) should save the invoice if needed.
            } else {
                System.err.println("Desktop browsing is not supported. Could not open WhatsApp link.");
            }
        } catch (Exception e) {
            System.err.println("Error sending WhatsApp reminder: " + e.getMessage());
        }
    }

    public void sendInvoice(Long invoiceId, String mobileNumber) {
        if (mobileNumber == null || mobileNumber.trim().isEmpty()) {
            System.err.println("Cannot send WhatsApp invoice: Mobile number missing.");
            return;
        }

        String mobile = mobileNumber.replaceAll("[^0-9]", "");
        if (!mobile.startsWith("91") && mobile.length() == 10) {
            mobile = "91" + mobile;
        }

        String message = String.format(
            "Dear Customer,\n\nYour invoice #%d has been generated. Thank you for your business!",
            invoiceId
        );

        try {
            String encodedMessage = java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8.toString());
            String whatsappUrl = "https://wa.me/" + mobile + "?text=" + encodedMessage;
            
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new java.net.URI(whatsappUrl));
            } else {
                System.err.println("Desktop browsing is not supported. Could not open WhatsApp link.");
            }
        } catch (Exception e) {
            System.err.println("Error sending WhatsApp invoice: " + e.getMessage());
        }
    }

    public void sendOutstandingReminder(Party party, String language) {
        String mobile = party.getMobileNumber();
        if (mobile == null || mobile.trim().isEmpty()) {
            System.err.println("Cannot send WhatsApp: Mobile number missing for party " + party.getName());
            return;
        }

        mobile = mobile.replaceAll("[^0-9]", "");
        if (!mobile.startsWith("91") && mobile.length() == 10) {
            mobile = "91" + mobile;
        }

        java.math.BigDecimal outstanding = party.getOutstandingBalance();
        if (outstanding == null) outstanding = java.math.BigDecimal.ZERO;
        String message;
        if ("HINDI".equalsIgnoreCase(language)) {
            message = String.format(
                "प्रिय %s,\n\nआपका कुल बकाया भुगतान (Outstanding) ₹%s लंबित है।\n\nकृपया इसे जल्द से जल्द भुगतान करें।\n\nधन्यवाद,\nVEGA ERP",
                party.getName(), outstanding.toString()
            );
        } else if ("MARATHI".equalsIgnoreCase(language)) {
            message = String.format(
                "प्रिय %s,\n\nआपले एकूण थकीत पेमेंट (Outstanding) ₹%s प्रलंबित आहे।\n\nकृपया त्वरित भरणा करावा।\n\nधन्यवाद,\nVEGA ERP",
                party.getName(), outstanding.toString()
            );
        } else {
            message = String.format(
                "Dear %s,\n\nYour total outstanding balance of ₹%s is pending.\n\nPlease clear it at your earliest convenience.\n\nThank you,\nVEGA ERP",
                party.getName(), outstanding.toString()
            );
        }

        try {
            String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8.toString());
            String whatsappUrl = "https://wa.me/" + mobile + "?text=" + encodedMessage;
            
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(whatsappUrl));
            } else {
                System.err.println("Desktop browsing is not supported. Could not open WhatsApp link. URL: " + whatsappUrl);
            }
        } catch (Exception e) {
            System.err.println("Error sending WhatsApp outstanding reminder: " + e.getMessage());
        }
    }
}
