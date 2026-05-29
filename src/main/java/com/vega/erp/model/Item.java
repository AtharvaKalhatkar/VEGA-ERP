package com.vega.erp.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "hsn_code", length = 20)
    private String hsnCode;

    @Column(name = "gst_rate", precision = 5, scale = 2)
    private BigDecimal gstRate;

    @Column(name = "base_price", precision = 15, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "stock_qty")
    private Integer stockQty = 0;

    @Column(name = "mrp", precision = 15, scale = 2)
    private BigDecimal mrp;

    @Column(name = "batch_no", length = 50)
    private String batchNo;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "scheme_details")
    private String schemeDetails;

    @Column(name = "short_name", length = 50)
    private String shortName = "";

    @Column(name = "barcode", length = 50)
    private String barcode = "";

    @Column(name = "alias_name", length = 100)
    private String aliasName = "";

    @Column(name = "company_name", length = 100)
    private String companyName = "";

    @Column(name = "category", length = 50)
    private String category = "";

    @Column(name = "brand", length = 50)
    private String brand = "";

    @Column(name = "unit", length = 20)
    private String unit = "PCS";

    @Column(name = "packing", length = 50)
    private String packing = "1x1";

    @Column(name = "cgst", precision = 5, scale = 2)
    private BigDecimal cgst = BigDecimal.ZERO;

    @Column(name = "sgst", precision = 5, scale = 2)
    private BigDecimal sgst = BigDecimal.ZERO;

    @Column(name = "igst", precision = 5, scale = 2)
    private BigDecimal igst = BigDecimal.ZERO;

    @Column(name = "purchase_rate", precision = 15, scale = 2)
    private BigDecimal purchaseRate = BigDecimal.ZERO;

    @Column(name = "dealer_rate", precision = 15, scale = 2)
    private BigDecimal dealerRate = BigDecimal.ZERO;

    @Column(name = "retail_rate", precision = 15, scale = 2)
    private BigDecimal retailRate = BigDecimal.ZERO;

    @Column(name = "landing_cost", precision = 15, scale = 2)
    private BigDecimal landingCost = BigDecimal.ZERO;

    @Column(name = "min_sale_rate", precision = 15, scale = 2)
    private BigDecimal minSaleRate = BigDecimal.ZERO;

    @Column(name = "batch_applicable")
    private Boolean batchApplicable = false;

    @Column(name = "expiry_applicable")
    private Boolean expiryApplicable = false;

    @Column(name = "allow_negative_stock")
    private Boolean allowNegativeStock = false;

    @Column(name = "reorder_level")
    private Integer reorderLevel = 0;

    @Column(name = "min_stock")
    private Integer minStock = 0;

    @Column(name = "max_stock")
    private Integer maxStock = 0;

    @Column(name = "shelf_life")
    private Integer shelfLife = 0;

    @Column(name = "fifo_applicable")
    private Boolean fifoApplicable = false;

    @Column(name = "scheme_type", length = 50)
    private String schemeType = "None";

    @Column(name = "free_qty")
    private Integer freeQty = 0;

    @Column(name = "discount_percent", precision = 5, scale = 2)
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @Column(name = "scheme_validity", length = 100)
    private String schemeValidity = "";

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getHsnCode() {
        return hsnCode;
    }

    public void setHsnCode(String hsnCode) {
        this.hsnCode = hsnCode;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public void setGstRate(BigDecimal gstRate) {
        this.gstRate = gstRate;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getStockQty() {
        return stockQty;
    }

    public void setStockQty(Integer stockQty) {
        this.stockQty = stockQty;
    }

    public BigDecimal getMrp() {
        return mrp;
    }

    public void setMrp(BigDecimal mrp) {
        this.mrp = mrp;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getSchemeDetails() {
        return schemeDetails;
    }

    public void setSchemeDetails(String schemeDetails) {
        this.schemeDetails = schemeDetails;
    }

    public String getShortName() {
        return shortName;
    }

    public void setShortName(String shortName) {
        this.shortName = shortName;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getAliasName() {
        return aliasName;
    }

    public void setAliasName(String aliasName) {
        this.aliasName = aliasName;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getPacking() {
        return packing;
    }

    public void setPacking(String packing) {
        this.packing = packing;
    }

    public BigDecimal getCgst() {
        return cgst;
    }

    public void setCgst(BigDecimal cgst) {
        this.cgst = cgst;
    }

    public BigDecimal getSgst() {
        return sgst;
    }

    public void setSgst(BigDecimal sgst) {
        this.sgst = sgst;
    }

    public BigDecimal getIgst() {
        return igst;
    }

    public void setIgst(BigDecimal igst) {
        this.igst = igst;
    }

    public BigDecimal getPurchaseRate() {
        return purchaseRate;
    }

    public void setPurchaseRate(BigDecimal purchaseRate) {
        this.purchaseRate = purchaseRate;
    }

    public BigDecimal getDealerRate() {
        return dealerRate;
    }

    public void setDealerRate(BigDecimal dealerRate) {
        this.dealerRate = dealerRate;
    }

    public BigDecimal getRetailRate() {
        return retailRate;
    }

    public void setRetailRate(BigDecimal retailRate) {
        this.retailRate = retailRate;
    }

    public BigDecimal getLandingCost() {
        return landingCost;
    }

    public void setLandingCost(BigDecimal landingCost) {
        this.landingCost = landingCost;
    }

    public BigDecimal getMinSaleRate() {
        return minSaleRate;
    }

    public void setMinSaleRate(BigDecimal minSaleRate) {
        this.minSaleRate = minSaleRate;
    }

    public Boolean getBatchApplicable() {
        return batchApplicable;
    }

    public void setBatchApplicable(Boolean batchApplicable) {
        this.batchApplicable = batchApplicable;
    }

    public Boolean getExpiryApplicable() {
        return expiryApplicable;
    }

    public void setExpiryApplicable(Boolean expiryApplicable) {
        this.expiryApplicable = expiryApplicable;
    }

    public Boolean getAllowNegativeStock() {
        return allowNegativeStock;
    }

    public void setAllowNegativeStock(Boolean allowNegativeStock) {
        this.allowNegativeStock = allowNegativeStock;
    }

    public Integer getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(Integer reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public Integer getMinStock() {
        return minStock;
    }

    public void setMinStock(Integer minStock) {
        this.minStock = minStock;
    }

    public Integer getMaxStock() {
        return maxStock;
    }

    public void setMaxStock(Integer maxStock) {
        this.maxStock = maxStock;
    }

    public Integer getShelfLife() {
        return shelfLife;
    }

    public void setShelfLife(Integer shelfLife) {
        this.shelfLife = shelfLife;
    }

    public Boolean getFifoApplicable() {
        return fifoApplicable;
    }

    public void setFifoApplicable(Boolean fifoApplicable) {
        this.fifoApplicable = fifoApplicable;
    }

    public String getSchemeType() {
        return schemeType;
    }

    public void setSchemeType(String schemeType) {
        this.schemeType = schemeType;
    }

    public Integer getFreeQty() {
        return freeQty;
    }

    public void setFreeQty(Integer freeQty) {
        this.freeQty = freeQty;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(BigDecimal discountPercent) {
        this.discountPercent = discountPercent;
    }

    public String getSchemeValidity() {
        return schemeValidity;
    }

    public void setSchemeValidity(String schemeValidity) {
        this.schemeValidity = schemeValidity;
    }
}
