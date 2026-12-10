package com.medicare.service;

import com.medicare.dto.OperationsDtos.*;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.repository.*;
import com.medicare.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class PharmacyService {
    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final PharmacySaleRepository saleRepository;
    private final PatientRepository patientRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public PharmacyService(
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            PharmacySaleRepository saleRepository,
            PatientRepository patientRepository,
            PrescriptionRepository prescriptionRepository,
            UserRepository userRepository,
            AuditService auditService) {
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.saleRepository = saleRepository;
        this.patientRepository = patientRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<MedicineDto> listMedicines(String search, String category) {
        return medicineRepository.searchMedicines(search, category)
                .stream()
                .map(this::toMedicineDto)
                .toList();
    }

    @Transactional
    public MedicineDto createMedicine(MedicineRequest req) {
        if (req == null) throw new BadRequestException("Medicine request is required");
        Medicine m = new Medicine();
        m.setMedicineCode(generateMedicineCode());
        applyMedicineRequest(m, req);
        m = medicineRepository.save(m);
        auditService.log("CREATE_MEDICINE", "MEDICINE", m.getMedicineCode(), "Added medicine " + m.getName());
        return toMedicineDto(m);
    }

    @Transactional
    public MedicineDto updateMedicine(Long id, MedicineRequest req) {
        if (req == null) throw new BadRequestException("Medicine request is required");
        validateId(id, "Medicine ID");
        Medicine m = medicineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine not found"));
        applyMedicineRequest(m, req);
        m = medicineRepository.save(m);
        auditService.log("UPDATE_MEDICINE", "MEDICINE", m.getMedicineCode(), "Updated medicine " + m.getName());
        return toMedicineDto(m);
    }

    public List<MedicineBatchDto> listBatches(Long medicineId) {
        List<MedicineBatch> batches = (medicineId != null)
                ? batchRepository.findByMedicineIdOrderByExpiryDateAsc(medicineId)
                : batchRepository.findAll();
        return batches.stream().map(this::toBatchDto).toList();
    }

    @Transactional
    public MedicineBatchDto addBatch(MedicineBatchRequest req) {
        if (req == null) throw new BadRequestException("Medicine batch request is required");
        if (req.medicineId() == null || req.medicineId() <= 0 || req.expiryDate() == null || req.batchNumber() == null || req.batchNumber().isBlank()) {
            throw new BadRequestException("A valid medicine ID, batch number, and expiry date are required");
        }
        Medicine med = medicineRepository.findById(req.medicineId())
                .orElseThrow(() -> new ResourceNotFoundException("Medicine not found"));
        if (req.expiryDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot add an already expired medicine batch");
        }
        if (batchRepository.findByMedicineIdAndBatchNumber(med.getId(), req.batchNumber().trim()).isPresent()) {
            throw new ConflictException("Batch number already exists for this medicine");
        }
        MedicineBatch b = new MedicineBatch();
        b.setMedicine(med);
        b.setBatchNumber(req.batchNumber().trim().toUpperCase());
        b.setExpiryDate(req.expiryDate());
        b.setQuantityReceived(req.quantityReceived());
        b.setQuantityAvailable(req.quantityReceived());
        b.setPurchasePrice(req.purchasePrice());
        b.setSellingPrice(req.sellingPrice());
        b.setSupplierName(req.supplierName());
        b.setPurchaseDate(req.purchaseDate() != null ? req.purchaseDate() : LocalDate.now());
        b = batchRepository.save(b);

        auditService.log("ADD_MEDICINE_BATCH", "MEDICINE_BATCH", b.getBatchNumber(),
                "Received " + b.getQuantityReceived() + " units of " + med.getName());
        return toBatchDto(b);
    }

    @Transactional
    public MedicineBatchDto adjustStock(StockAdjustmentRequest req) {
        if (req == null || req.batchId() == null || req.batchId() <= 0) throw new BadRequestException("Stock adjustment and a valid batch ID are required");
        MedicineBatch b = batchRepository.findById(req.batchId())
                .orElseThrow(() -> new ResourceNotFoundException("Medicine batch not found"));
        int nextQty = b.getQuantityAvailable() + req.adjustmentDelta();
        if (nextQty < 0) {
            throw new BadRequestException("Stock adjustment would result in negative inventory");
        }
        b.setQuantityAvailable(nextQty);
        b = batchRepository.save(b);
        auditService.log("ADJUST_MEDICINE_STOCK", "MEDICINE_BATCH", b.getBatchNumber(),
                "Adjusted stock by " + req.adjustmentDelta() + " (" + req.reason() + ")");
        return toBatchDto(b);
    }

    public Map<String, Object> getAlerts() {
        List<MedicineDto> lowStock = medicineRepository.findAll().stream()
                .map(this::toMedicineDto)
                .filter(MedicineDto::lowStock)
                .toList();
        List<MedicineBatchDto> expiringSoon = batchRepository.findExpiringSoon(LocalDate.now().plusDays(60))
                .stream()
                .map(this::toBatchDto)
                .toList();
        return Map.of("lowStockMedicines", lowStock, "expiringBatches", expiringSoon);
    }

    public List<PharmacySaleDto> listSales() {
        return saleRepository.findAllByOrderBySaleDateDesc().stream().map(this::toSaleDto).toList();
    }

    @Transactional
    public PharmacySaleDto createSale(PharmacySaleRequest req, UserPrincipal principal) {
        if (req == null) throw new BadRequestException("Pharmacy sale request is required");
        if (req.patientId() != null && req.patientId() <= 0) throw new BadRequestException("Patient ID must be a positive integer");
        if (req.prescriptionId() != null && req.prescriptionId() <= 0) throw new BadRequestException("Prescription ID must be a positive integer");
        if (req.paymentMethod() == null || req.paymentMethod().isBlank()) throw new BadRequestException("Payment method is required");
        if (req.items() == null || req.items().isEmpty()) {
            throw new BadRequestException("Sale must contain at least one medicine item");
        }

        PharmacySale sale = new PharmacySale();
        sale.setSaleCode(generateSaleCode());
        if (req.patientId() != null) {
            Patient p = patientRepository.findById(req.patientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
            sale.setPatient(p);
            sale.setCustomerName(p.getFullName());
        } else {
            sale.setCustomerName(req.customerName() != null && !req.customerName().isBlank() ? req.customerName().trim() : "Walk-in Customer");
        }
        if (req.prescriptionId() != null) {
            Prescription rx = prescriptionRepository.findById(req.prescriptionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
            if (rx.isDispensed()) {
                throw new BadRequestException("Prescription has already been dispensed");
            }
            sale.setPrescription(rx);
            rx.setDispensed(true);
            prescriptionRepository.save(rx);
        }
        if (principal != null) {
            userRepository.findById(principal.getId()).ifPresent(sale::setSoldBy);
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        LocalDate today = LocalDate.now();

        for (PharmacySaleItemRequest itemReq : req.items()) {
            if (itemReq == null || itemReq.medicineId() == null || itemReq.medicineId() <= 0) {
                throw new BadRequestException("Medicine ID must be a positive integer");
            }
            if (itemReq.batchId() != null && itemReq.batchId() <= 0) {
                throw new BadRequestException("Batch ID must be a positive integer");
            }
            Medicine med = medicineRepository.findById(itemReq.medicineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Medicine not found: " + itemReq.medicineId()));

            int remainingToDispense = itemReq.quantity();
            if (remainingToDispense <= 0) {
                throw new BadRequestException("Quantity must be at least 1");
            }

            if (itemReq.batchId() != null) {
                MedicineBatch batch = batchRepository.findById(itemReq.batchId())
                        .orElseThrow(() -> new ResourceNotFoundException("Batch not found"));
                if (!batch.getMedicine().getId().equals(med.getId())) {
                    throw new BadRequestException("Batch does not belong to selected medicine");
                }
                if (batch.getExpiryDate().isBefore(today)) {
                    throw new BadRequestException("Cannot dispense expired batch " + batch.getBatchNumber());
                }
                if (batch.getQuantityAvailable() < remainingToDispense) {
                    throw new BadRequestException("Insufficient stock in batch " + batch.getBatchNumber()
                            + ". Available: " + batch.getQuantityAvailable() + ", requested: " + remainingToDispense);
                }
                batch.setQuantityAvailable(batch.getQuantityAvailable() - remainingToDispense);
                batchRepository.save(batch);

                subtotal = subtotal.add(addSaleLineItem(sale, med, batch, remainingToDispense));
            } else {
                List<MedicineBatch> batches = batchRepository.findAvailableBatchesFefo(med.getId(), today);
                int totalAvailable = batches.stream().mapToInt(MedicineBatch::getQuantityAvailable).sum();
                if (totalAvailable < remainingToDispense) {
                    throw new BadRequestException("Insufficient stock for " + med.getName()
                            + ". Available: " + totalAvailable + ", requested: " + remainingToDispense);
                }
                for (MedicineBatch batch : batches) {
                    if (remainingToDispense == 0) break;
                    int take = Math.min(remainingToDispense, batch.getQuantityAvailable());
                    batch.setQuantityAvailable(batch.getQuantityAvailable() - take);
                    batchRepository.save(batch);
                    subtotal = subtotal.add(addSaleLineItem(sale, med, batch, take));
                    remainingToDispense -= take;
                }
            }
        }

        BigDecimal discount = req.discount() != null ? req.discount() : BigDecimal.ZERO;
        if (discount.compareTo(BigDecimal.ZERO) < 0 || discount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount must be between 0 and subtotal");
        }
        BigDecimal tax = req.tax() != null ? req.tax() : BigDecimal.ZERO;
        if (tax.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Tax cannot be negative");
        }
        BigDecimal total = subtotal.subtract(discount).add(tax).max(BigDecimal.ZERO);

        sale.setSubtotal(subtotal);
        sale.setDiscount(discount);
        sale.setTax(tax);
        sale.setTotalAmount(total);
        sale.setPaymentMethod(req.paymentMethod().trim().toUpperCase());
        sale.setSaleDate(LocalDateTime.now());
        sale = saleRepository.save(sale);

        auditService.log("DISPENSE_MEDICINE", "PHARMACY_SALE", sale.getSaleCode(),
                "Completed pharmacy sale total=" + sale.getTotalAmount());
        return toSaleDto(sale);
    }

    private void validateId(Long id, String fieldName) {
        if (id == null || id <= 0) throw new BadRequestException(fieldName + " must be a positive integer");
    }

    private String generateMedicineCode() {
        long seq = medicineRepository.count() + 1;
        String code;
        do {
            code = String.format("MED-%04d", seq++);
        } while (medicineRepository.existsByMedicineCode(code));
        return code;
    }

    private String generateSaleCode() {
        int year = LocalDate.now().getYear();
        long seq = saleRepository.count() + 1;
        String code;
        do {
            code = String.format("PHM-%d-%04d", year, seq++);
        } while (saleRepository.existsBySaleCode(code));
        return code;
    }

    private BigDecimal addSaleLineItem(PharmacySale sale, Medicine med, MedicineBatch batch, int qty) {
        BigDecimal unitPrice = batch.getSellingPrice() != null ? batch.getSellingPrice() : med.getUnitPrice();
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
        PharmacySaleItem si = new PharmacySaleItem();
        si.setSale(sale);
        si.setMedicine(med);
        si.setBatch(batch);
        si.setQuantity(qty);
        si.setUnitPrice(unitPrice);
        si.setLineTotal(lineTotal);
        sale.getItems().add(si);
        return lineTotal;
    }

    private void applyMedicineRequest(Medicine m, MedicineRequest req) {
        m.setName(req.name().trim());
        m.setGenericName(req.genericName());
        m.setCategory(req.category().trim());
        m.setManufacturer(req.manufacturer());
        m.setUnit(req.unit().trim());
        m.setReorderLevel(req.reorderLevel());
        m.setUnitPrice(req.unitPrice());
        m.setDescription(req.description());
        m.setActive(req.active() == null || req.active());
    }

    private MedicineDto toMedicineDto(Medicine m) {
        int available = batchRepository.sumAvailableStock(m.getId(), LocalDate.now());
        return new MedicineDto(
                m.getId(), m.getMedicineCode(), m.getName(), m.getGenericName(), m.getCategory(),
                m.getManufacturer(), m.getUnit(), m.getReorderLevel(), m.getUnitPrice(),
                m.getDescription(), m.isActive(), available, available <= m.getReorderLevel()
        );
    }

    private MedicineBatchDto toBatchDto(MedicineBatch b) {
        LocalDate today = LocalDate.now();
        boolean expired = b.getExpiryDate().isBefore(today);
        boolean expiringSoon = !expired && !b.getExpiryDate().isAfter(today.plusDays(60));
        return new MedicineBatchDto(
                b.getId(), b.getMedicine().getId(), b.getMedicine().getName(), b.getBatchNumber(),
                b.getExpiryDate(), b.getQuantityReceived(), b.getQuantityAvailable(),
                b.getPurchasePrice(), b.getSellingPrice(), b.getSupplierName(), b.getPurchaseDate(),
                expiringSoon, expired
        );
    }

    private PharmacySaleDto toSaleDto(PharmacySale s) {
        List<PharmacySaleItemDto> items = s.getItems().stream()
                .map(i -> new PharmacySaleItemDto(
                        i.getId(), i.getMedicine().getId(), i.getMedicine().getName(),
                        i.getBatch().getId(), i.getBatch().getBatchNumber(),
                        i.getQuantity(), i.getUnitPrice(), i.getLineTotal()))
                .toList();
        return new PharmacySaleDto(
                s.getId(), s.getSaleCode(),
                s.getPatient() != null ? s.getPatient().getId() : null,
                s.getPatient() != null ? s.getPatient().getFullName() : null,
                s.getPrescription() != null ? s.getPrescription().getId() : null,
                s.getCustomerName(), s.getSubtotal(), s.getDiscount(), s.getTax(),
                s.getTotalAmount(), s.getPaymentMethod(), s.getSaleDate(), items
        );
    }
}
