package com.vega.erp;

import com.vega.erp.model.Item;
import com.vega.erp.model.Party;
import com.vega.erp.model.Purchase;
import com.vega.erp.model.PurchaseLineItem;
import com.vega.erp.service.ItemService;
import com.vega.erp.service.PartyService;
import com.vega.erp.service.PurchaseService;
import com.vega.erp.repository.InvoiceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ItemService itemService;
    private final PartyService partyService;
    private final InvoiceRepository invoiceRepository;
    private final PurchaseService purchaseService;

    public DataInitializer(ItemService itemService, PartyService partyService, InvoiceRepository invoiceRepository, PurchaseService purchaseService) {
        this.itemService = itemService;
        this.partyService = partyService;
        this.invoiceRepository = invoiceRepository;
        this.purchaseService = purchaseService;
    }

    @Override
    public void run(String... args) throws Exception {
        // 1. Seed FMCG Products first
        if (itemService.getAllItems().isEmpty()) {
            System.out.println("Initializing Dummy FMCG Products...");

            addItem("CAD001", "Cadbury Dairy Milk 40g", "18069010", 18, 40.0, 40.0, 150, "BAT-CDM-101", LocalDate.now().plusMonths(6), "10+1 Free");
            addItem("CAD002", "Cadbury 5 Star 25g", "18069010", 18, 20.0, 20.0, 200, "BAT-C5S-201", LocalDate.now().plusMonths(8), "Buy 2 Get 1");
            addItem("CAD003", "Cadbury Silk Fruit & Nut 55g", "18069010", 18, 70.0, 80.0, 80, "BAT-SILK-03", LocalDate.now().plusMonths(9), "Flat 10% Off");
            addItem("CAD004", "Cadbury Bournville Dark 80g", "18069010", 18, 90.0, 100.0, 60, "BAT-BVL-04", LocalDate.now().plusMonths(10), "Buy 5 Get 1");
            addItem("CAD005", "Cadbury Celebrations Box 120g", "18069010", 18, 150.0, 180.0, 40, "BAT-CEL-05", LocalDate.now().plusMonths(12), "No Scheme");

            addItem("NES001", "Nestle Maggi 70g", "19023010", 12, 14.0, 14.0, 500, "BAT-MAG-301", LocalDate.now().plusMonths(4), "Flat 5% Off");
            addItem("NES002", "Nestle Kitkat 3-Finger 38g", "18069010", 18, 25.0, 30.0, 250, "BAT-KIT-02", LocalDate.now().plusMonths(6), "15+1 Free");
            addItem("NES003", "Nestle Munch Chocolate 10g", "18069010", 18, 9.0, 10.0, 400, "BAT-MNC-03", LocalDate.now().plusMonths(7), "Buy 10 Get 1");
            addItem("NES004", "Nestle Milkybar 15g", "18069010", 18, 18.0, 20.0, 180, "BAT-MKB-04", LocalDate.now().plusMonths(5), "No Scheme");

            addItem("DAB001", "Dabur Honey 250g", "04090000", 5, 120.0, 150.0, 50, "BAT-DAB-401", LocalDate.now().plusMonths(12), "No Scheme");
            addItem("DAB002", "Dabur Red Toothpaste 150g", "33061020", 12, 85.0, 95.0, 120, "BAT-RED-02", LocalDate.now().plusMonths(18), "Flat 5% Off");
            addItem("DAB003", "Dabur Chyawanprash 500g", "30049011", 5, 210.0, 245.0, 75, "BAT-CP-03", LocalDate.now().plusMonths(24), "Free Dabur Honey 50g");
            addItem("DAB004", "Dabur Vatika Hair Oil 200ml", "33059011", 18, 110.0, 130.0, 90, "BAT-VAT-04", LocalDate.now().plusMonths(24), "No Scheme");

            addItem("BRI001", "Britannia Good Day 60g", "19053100", 18, 25.0, 25.0, 300, "BAT-GD-501", LocalDate.now().plusMonths(5), "2+1 Free");
            addItem("FEN001", "Fena Detergent Powder 1kg", "34029019", 18, 85.0, 95.0, 100, "BAT-FEN-601", LocalDate.now().plusMonths(24), "Extra 100g inside");

            // Dynamically add remaining items up to 52 products total
            String[] companies = {"Cadbury", "Nestle", "Dabur", "Britannia", "Colgate", "P&G", "Unilever"};
            String[] categories = {"Chocolates", "Packaged Food", "Health & Hygiene", "Biscuits", "Oral Care", "Household", "Personal Care"};
            String[] productPrefixes = {"Choco Delite", "Premium Noodles", "Herbal Tonic", "Butter Cookies", "Active Dental", "Super Clean Detergent", "Gentle Body Wash"};
            double[] basePrices = {15.0, 30.0, 120.0, 20.0, 45.0, 90.0, 180.0};
            double[] mrps = {20.0, 35.0, 140.0, 25.0, 50.0, 100.0, 200.0};
            int[] gstRates = {18, 12, 5, 18, 18, 18, 18};

            for (int i = 1; i <= 38; i++) {
                int index = i % companies.length;
                String comp = companies[index];
                double price = basePrices[index] + (i % 5) * 5;
                double mrp = mrps[index] + (i % 5) * 5 + 5;
                String code = comp.substring(0, 3).toUpperCase() + String.format("%03d", i + 10);
                String name = comp + " " + productPrefixes[index] + " " + (i + 1) * 100 + "g";
                addItem(code, name, "19023010", gstRates[index], price, mrp, 100 + (i * 5), "BAT-GEN-" + i, LocalDate.now().plusMonths(6 + (i % 12)), "Buy 5 Get 1");
            }
        }

        // 2. Seed Parties (Customers & Suppliers)
        if (partyService.getAllParties().isEmpty()) {
            System.out.println("Initializing Dummy Parties (Customers & Suppliers)...");
            
            // Customers
            Party p1 = new Party();
            p1.setName("Cash Sales");
            p1.setPartyType("CUSTOMER");
            p1.setCreditDays(0);
            p1.setOutstandingBalance(BigDecimal.ZERO);
            p1.setCreditLimit(BigDecimal.ZERO);
            partyService.saveParty(p1);

            Party p2 = new Party();
            p2.setName("Sharma General Store");
            p2.setPartyType("CUSTOMER");
            p2.setOwnerName("Ram Sharma");
            p2.setCreditDays(15);
            p2.setMobileNumber("919876543210");
            p2.setAlternateNumber("919876543211");
            p2.setGstin("27ABCDE1234F1Z5");
            p2.setPanNumber("ABCDE1234F");
            p2.setCity("Bhiwandi");
            p2.setPincode("421302");
            p2.setCustomerCategory("Retailer");
            p2.setSalesmanAssigned("Sanjay Patil");
            p2.setDeliveryRoute("Bhiwandi Route");
            p2.setAreaRoute("Bhiwandi Route");
            p2.setPaymentType("CREDIT");
            p2.setCreditLimit(new BigDecimal("50000.00"));
            p2.setOutstandingBalance(new BigDecimal("15450.00"));
            p2.setLastPaymentDate(LocalDate.now().minusDays(10));
            partyService.saveParty(p2);

            Party p3 = new Party();
            p3.setName("Verma Traders");
            p3.setPartyType("CUSTOMER");
            p3.setOwnerName("Suresh Verma");
            p3.setCreditDays(30);
            p3.setMobileNumber("918765432109");
            p3.setAlternateNumber("918765432108");
            p3.setGstin("27FGHIJ5678K2Z6");
            p3.setPanNumber("FGHIJ5678K");
            p3.setCity("Bhiwandi");
            p3.setPincode("421302");
            p3.setCustomerCategory("Wholesaler");
            p3.setSalesmanAssigned("Sanjay Patil");
            p3.setDeliveryRoute("Bhiwandi Route");
            p3.setAreaRoute("Bhiwandi Route");
            p3.setPaymentType("CREDIT");
            p3.setCreditLimit(new BigDecimal("75000.00"));
            p3.setOutstandingBalance(new BigDecimal("24100.00"));
            p3.setLastPaymentDate(LocalDate.now().minusDays(5));
            partyService.saveParty(p3);

            Party p4 = new Party();
            p4.setName("Om Kirana Bhandar");
            p4.setPartyType("CUSTOMER");
            p4.setOwnerName("Om Prakash");
            p4.setCreditDays(7);
            p4.setMobileNumber("917654321098");
            p4.setGstin("27KLMNO9012L3Z7");
            p4.setPanNumber("KLMNO9012L");
            p4.setCity("Wada");
            p4.setPincode("421303");
            p4.setCustomerCategory("Retailer");
            p4.setSalesmanAssigned("Rajesh Kumar");
            p4.setDeliveryRoute("Wada Route");
            p4.setAreaRoute("Wada Route");
            p4.setPaymentType("CASH");
            p4.setCreditLimit(new BigDecimal("30000.00"));
            p4.setOutstandingBalance(BigDecimal.ZERO);
            partyService.saveParty(p4);

            // Dynamically add remaining customers up to 32 total
            String[] shopPrefixes = {"New", "Radhe", "Krishna", "Balaji", "Ganesh", "Sai", "Durga", "Laxmi"};
            String[] shopSuffixes = {"Kirana Store", "Supermarket", "Provisions", "Mart", "General Store", "Traders"};
            String[] owners = {"Sanjay", "Anil", "Deepak", "Vijay", "Rahul", "Pankaj", "Amit", "Rajesh"};
            String[] routes = {"Bhiwandi Route", "Wada Route", "Kalyan Route", "Thane Route"};
            String[] salesmen = {"Rajesh Kumar", "Amit Singh", "Sanjay Patil", "Vijay Sharma"};
            String[] cities = {"Bhiwandi", "Wada", "Kalyan", "Thane"};

            for (int i = 1; i <= 28; i++) {
                Party customer = new Party();
                String shopName = shopPrefixes[i % shopPrefixes.length] + " " + shopSuffixes[i % shopSuffixes.length] + " " + i;
                customer.setName(shopName);
                customer.setPartyType("CUSTOMER");
                customer.setOwnerName(owners[i % owners.length] + " Patel");
                customer.setCreditDays(7 + (i % 4) * 7);
                customer.setMobileNumber("91" + (9000000000L + (long)(Math.random() * 1000000000L)));
                customer.setGstin("27ABCDE" + String.format("%04d", i) + "F1Z" + (i % 9));
                customer.setPanNumber("ABCDE" + String.format("%04d", i) + "F");
                customer.setCity(cities[i % cities.length]);
                customer.setPincode("42130" + (2 + (i % 3)));
                customer.setCustomerCategory(i % 3 == 0 ? "Wholesaler" : "Retailer");
                customer.setSalesmanAssigned(salesmen[i % salesmen.length]);
                customer.setDeliveryRoute(routes[i % routes.length]);
                customer.setAreaRoute(routes[i % routes.length]);
                customer.setPaymentType(i % 2 == 0 ? "CREDIT" : "CASH");
                customer.setCreditLimit(new BigDecimal("50000.00"));
                customer.setOutstandingBalance(new BigDecimal((i % 5) * 2500 + ".00"));
                customer.setLastPaymentDate(LocalDate.now().minusDays(i % 15));
                partyService.saveParty(customer);
            }

            // Suppliers
            Party s1 = new Party();
            s1.setName("Cadbury India Distributors");
            s1.setPartyType("SUPPLIER");
            s1.setCreditDays(30);
            s1.setOutstandingBalance(BigDecimal.ZERO);
            s1.setCreditLimit(BigDecimal.ZERO);
            s1.setMobileNumber("919999988888");
            partyService.saveParty(s1);

            Party s2 = new Party();
            s2.setName("Nestle India Agency");
            s2.setPartyType("SUPPLIER");
            s2.setCreditDays(21);
            s2.setOutstandingBalance(BigDecimal.ZERO);
            s2.setCreditLimit(BigDecimal.ZERO);
            s2.setMobileNumber("919999977777");
            partyService.saveParty(s2);

            Party s3 = new Party();
            s3.setName("Dabur Super Stockist");
            s3.setPartyType("SUPPLIER");
            s3.setCreditDays(45);
            s3.setOutstandingBalance(BigDecimal.ZERO);
            s3.setCreditLimit(BigDecimal.ZERO);
            s3.setMobileNumber("919999966666");
            partyService.saveParty(s3);

            Party s4 = new Party();
            s4.setName("Britannia Wholesalers");
            s4.setPartyType("SUPPLIER");
            s4.setCreditDays(15);
            s4.setOutstandingBalance(BigDecimal.ZERO);
            s4.setCreditLimit(BigDecimal.ZERO);
            s4.setMobileNumber("919999955555");
            partyService.saveParty(s4);

            // Seed Customer Outstanding Invoices
            System.out.println("Initializing Outstanding Invoices...");
            List<Item> items = itemService.getAllItems();
            Item nestleMaggi = items.stream().filter(i -> i.getCode().equals("NES001")).findFirst().orElse(null);
            Item cadburyMilk = items.stream().filter(i -> i.getCode().equals("CAD001")).findFirst().orElse(null);
            
            com.vega.erp.model.Invoice inv1 = new com.vega.erp.model.Invoice();
            inv1.setInvoiceNumber("INV-2026-001");
            inv1.setParty(p2);
            inv1.setInvoiceDate(LocalDate.now().minusDays(20).atStartOfDay());
            inv1.setTotalAmount(new BigDecimal("9000.00"));
            inv1.setTotalGst(new BigDecimal("1000.00"));
            inv1.setGrandTotal(new BigDecimal("10000.00"));
            inv1.setPaidAmount(BigDecimal.ZERO);
            inv1.setPaymentStatus("PENDING");
            inv1.setDeliveryStatus("PENDING");
            inv1.setTotalBoxes(3);
            inv1.setDueDate(LocalDate.now().minusDays(5)); // Overdue by 5 days!
            
            if (nestleMaggi != null) {
                com.vega.erp.model.InvoiceLineItem line = new com.vega.erp.model.InvoiceLineItem();
                line.setItem(nestleMaggi);
                line.setQuantity(24);
                line.setUnitPrice(new BigDecimal("14.00"));
                line.setDiscountAmount(BigDecimal.ZERO);
                line.setGstAmount(new BigDecimal("40.32"));
                line.setTotalPrice(new BigDecimal("376.32"));
                inv1.addLineItem(line);
            }
            invoiceRepository.save(inv1);

            com.vega.erp.model.Invoice inv2 = new com.vega.erp.model.Invoice();
            inv2.setInvoiceNumber("INV-2026-002");
            inv2.setParty(p2);
            inv2.setInvoiceDate(LocalDate.now().minusDays(15).atStartOfDay());
            inv2.setTotalAmount(new BigDecimal("5000.00"));
            inv2.setTotalGst(new BigDecimal("450.00"));
            inv2.setGrandTotal(new BigDecimal("5450.00"));
            inv2.setPaidAmount(BigDecimal.ZERO);
            inv2.setPaymentStatus("PENDING");
            inv2.setDeliveryStatus("PENDING");
            inv2.setTotalBoxes(2);
            inv2.setDueDate(LocalDate.now().plusDays(0)); // Due today!

            if (cadburyMilk != null) {
                com.vega.erp.model.InvoiceLineItem line = new com.vega.erp.model.InvoiceLineItem();
                line.setItem(cadburyMilk);
                line.setQuantity(48);
                line.setUnitPrice(new BigDecimal("40.00"));
                line.setDiscountAmount(BigDecimal.ZERO);
                line.setGstAmount(new BigDecimal("345.60"));
                line.setTotalPrice(new BigDecimal("2265.60"));
                inv2.addLineItem(line);
            }
            invoiceRepository.save(inv2);

            com.vega.erp.model.Invoice inv3 = new com.vega.erp.model.Invoice();
            inv3.setInvoiceNumber("INV-2026-003");
            inv3.setParty(p3);
            inv3.setInvoiceDate(LocalDate.now().minusDays(10).atStartOfDay());
            inv3.setTotalAmount(new BigDecimal("22000.00"));
            inv3.setTotalGst(new BigDecimal("2100.00"));
            inv3.setGrandTotal(new BigDecimal("24100.00"));
            inv3.setPaidAmount(BigDecimal.ZERO);
            inv3.setPaymentStatus("PENDING");
            inv3.setDeliveryStatus("PENDING");
            inv3.setTotalBoxes(5);
            inv3.setDueDate(LocalDate.now().minusDays(2)); // Overdue by 2 days!

            if (cadburyMilk != null) {
                com.vega.erp.model.InvoiceLineItem line1 = new com.vega.erp.model.InvoiceLineItem();
                line1.setItem(cadburyMilk);
                line1.setQuantity(60);
                line1.setUnitPrice(new BigDecimal("40.00"));
                line1.setDiscountAmount(BigDecimal.ZERO);
                line1.setGstAmount(new BigDecimal("432.00"));
                line1.setTotalPrice(new BigDecimal("2832.00"));
                inv3.addLineItem(line1);
            }
            invoiceRepository.save(inv3);
        }

        // 3. Seed Purchase Bills
        if (purchaseService.getAllPurchases().isEmpty()) {
            System.out.println("Initializing Seed Purchase Bills...");
            
            List<Party> suppliers = partyService.getAllParties().stream()
                    .filter(p -> "SUPPLIER".equals(p.getPartyType()))
                    .toList();
            List<Item> items = itemService.getAllItems();
            
            if (!suppliers.isEmpty() && !items.isEmpty()) {
                // Purchase Bill 1: from Cadbury India Distributors
                Party supplier1 = suppliers.stream().filter(s -> s.getName().contains("Cadbury")).findFirst().orElse(suppliers.get(0));
                Item item1 = items.stream().filter(i -> i.getCode().equals("CAD001")).findFirst().orElse(items.get(0));
                Item item2 = items.stream().filter(i -> i.getCode().equals("CAD002")).findFirst().orElse(items.get(0));

                Purchase pEntry1 = new Purchase();
                pEntry1.setSupplier(supplier1);
                pEntry1.setSupplierInvoiceNumber("PUR-CAD-789");
                pEntry1.setInvoiceDate(LocalDate.now().minusDays(5));
                pEntry1.setLrNumber("LR-9988");
                pEntry1.setTransportName("V-Trans");

                PurchaseLineItem li1 = new PurchaseLineItem();
                li1.setItem(item1);
                li1.setBatchNo("BAT-CDM-SEED");
                li1.setExpiryDate(LocalDate.now().plusMonths(6));
                li1.setQuantity(50);
                li1.setFreeQuantity(5);
                li1.setPurchaseRate(new BigDecimal("35.00"));
                li1.setDiscountPercent(new BigDecimal("5.00"));
                li1.setGstPercent(new BigDecimal("18.00"));
                
                BigDecimal base1 = li1.getPurchaseRate().multiply(new BigDecimal(li1.getQuantity()));
                BigDecimal disc1 = base1.multiply(li1.getDiscountPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                BigDecimal tax1 = base1.subtract(disc1);
                BigDecimal gst1 = tax1.multiply(li1.getGstPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                li1.setTaxableAmount(tax1);
                li1.setGstAmount(gst1);
                li1.setTotalAmount(tax1.add(gst1));
                pEntry1.addLineItem(li1);

                PurchaseLineItem li2 = new PurchaseLineItem();
                li2.setItem(item2);
                li2.setBatchNo("BAT-C5S-SEED");
                li2.setExpiryDate(LocalDate.now().plusMonths(8));
                li2.setQuantity(100);
                li2.setFreeQuantity(10);
                li2.setPurchaseRate(new BigDecimal("16.00"));
                li2.setDiscountPercent(new BigDecimal("2.00"));
                li2.setGstPercent(new BigDecimal("18.00"));
                
                BigDecimal base2 = li2.getPurchaseRate().multiply(new BigDecimal(li2.getQuantity()));
                BigDecimal disc2 = base2.multiply(li2.getDiscountPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                BigDecimal tax2 = base2.subtract(disc2);
                BigDecimal gst2 = tax2.multiply(li2.getGstPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                li2.setTaxableAmount(tax2);
                li2.setGstAmount(gst2);
                li2.setTotalAmount(tax2.add(gst2));
                pEntry1.addLineItem(li2);

                pEntry1.setTotalAmount(tax1.add(tax2));
                pEntry1.setTotalGst(gst1.add(gst2));
                pEntry1.setGrandTotal(pEntry1.getTotalAmount().add(pEntry1.getTotalGst()));

                purchaseService.savePurchase(pEntry1);

                // Purchase Bill 2: from Nestle India Agency
                Party supplier2 = suppliers.stream().filter(s -> s.getName().contains("Nestle")).findFirst().orElse(suppliers.get(0));
                Item item3 = items.stream().filter(i -> i.getCode().equals("NES001")).findFirst().orElse(items.get(0));

                Purchase pEntry2 = new Purchase();
                pEntry2.setSupplier(supplier2);
                pEntry2.setSupplierInvoiceNumber("PUR-NES-456");
                pEntry2.setInvoiceDate(LocalDate.now().minusDays(3));
                pEntry2.setLrNumber("LR-1122");
                pEntry2.setTransportName("Safexpress");

                PurchaseLineItem li3 = new PurchaseLineItem();
                li3.setItem(item3);
                li3.setBatchNo("BAT-MAG-SEED");
                li3.setExpiryDate(LocalDate.now().plusMonths(4));
                li3.setQuantity(200);
                li3.setFreeQuantity(0);
                li3.setPurchaseRate(new BigDecimal("12.00"));
                li3.setDiscountPercent(new BigDecimal("0.00"));
                li3.setGstPercent(new BigDecimal("12.00"));
                
                BigDecimal base3 = li3.getPurchaseRate().multiply(new BigDecimal(li3.getQuantity()));
                BigDecimal disc3 = BigDecimal.ZERO;
                BigDecimal tax3 = base3.subtract(disc3);
                BigDecimal gst3 = tax3.multiply(li3.getGstPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
                li3.setTaxableAmount(tax3);
                li3.setGstAmount(gst3);
                li3.setTotalAmount(tax3.add(gst3));
                pEntry2.addLineItem(li3);

                pEntry2.setTotalAmount(tax3);
                pEntry2.setTotalGst(gst3);
                pEntry2.setGrandTotal(tax3.add(gst3));

                purchaseService.savePurchase(pEntry2);
            }
        }
    }

    private void addItem(String code, String name, String hsn, double gst, double price, double mrp, int stock, String batch, LocalDate expiry, String scheme) {
        Item item = new Item();
        item.setCode(code);
        item.setName(name);
        item.setHsnCode(hsn);
        item.setGstRate(BigDecimal.valueOf(gst));
        item.setBasePrice(BigDecimal.valueOf(price));
        item.setMrp(BigDecimal.valueOf(mrp));
        item.setStockQty(stock);
        item.setBatchNo(batch);
        item.setExpiryDate(expiry);
        item.setSchemeDetails(scheme);

        // Prepopulate distributor fields
        item.setShortName(name.length() > 10 ? name.substring(0, 10) : name);
        item.setBarcode("890" + (1000000000L + (long) (Math.random() * 9000000000L)));
        item.setAliasName(name.toLowerCase().replace(" ", ""));
        item.setCompanyName(code.startsWith("CAD") ? "Cadbury India" : (code.startsWith("NES") ? "Nestle" : (code.startsWith("DAB") ? "Dabur" : (code.startsWith("BRI") ? "Britannia" : "Fena"))));
        item.setCategory("FMCG");
        item.setBrand(code.startsWith("CAD") ? "Dairy Milk" : "General");
        item.setUnit("PCS");
        item.setPacking("1x1");
        
        BigDecimal base = BigDecimal.valueOf(price);
        item.setPurchaseRate(base.multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP));
        item.setDealerRate(base);
        item.setRetailRate(base.multiply(new BigDecimal("1.10")).setScale(2, RoundingMode.HALF_UP));
        item.setLandingCost(item.getPurchaseRate().multiply(new BigDecimal("1.12")).setScale(2, RoundingMode.HALF_UP));
        item.setMinSaleRate(item.getPurchaseRate().multiply(new BigDecimal("1.02")).setScale(2, RoundingMode.HALF_UP));
        
        item.setCgst(BigDecimal.valueOf(gst / 2.0));
        item.setSgst(BigDecimal.valueOf(gst / 2.0));
        item.setIgst(BigDecimal.valueOf(gst));

        item.setBatchApplicable(true);
        item.setExpiryApplicable(true);
        item.setAllowNegativeStock(false);
        item.setReorderLevel(50);
        item.setMinStock(10);
        item.setMaxStock(1000);
        item.setShelfLife(365);
        item.setFifoApplicable(true);

        item.setSchemeType("Quantity Discount");
        item.setFreeQty(0);
        item.setDiscountPercent(BigDecimal.ZERO);
        item.setSchemeValidity("31-May-2026");

        itemService.saveItem(item);
    }
}
