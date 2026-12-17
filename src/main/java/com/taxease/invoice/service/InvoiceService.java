package com.taxease.invoice.service;

import com.taxease.auth.entity.User;
import com.taxease.auth.repository.UserRepository;
import com.taxease.common.ApiException;
import com.taxease.invoice.dto.InvoiceItemRequest;
import com.taxease.invoice.dto.InvoiceItemResponse;
import com.taxease.invoice.dto.InvoiceRequest;
import com.taxease.invoice.dto.InvoiceResponse;
import com.taxease.invoice.dto.InvoiceStatusRequest;
import com.taxease.invoice.dto.MonthlySummaryResponse;
import com.taxease.invoice.entity.Invoice;
import com.taxease.invoice.entity.InvoiceCounter;
import com.taxease.invoice.entity.InvoiceItem;
import com.taxease.invoice.entity.InvoiceStatus;
import com.taxease.invoice.repository.InvoiceCounterRepository;
import com.taxease.invoice.repository.InvoiceRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InvoiceService {
    private final InvoiceRepository invoiceRepository;
    private final InvoiceCounterRepository counterRepository;
    private final UserRepository userRepository;
    private final InvoiceCalculator calculator;
    private final Clock clock;

    public InvoiceService(InvoiceRepository invoiceRepository, InvoiceCounterRepository counterRepository,
            UserRepository userRepository, InvoiceCalculator calculator, Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.counterRepository = counterRepository;
        this.userRepository = userRepository;
        this.calculator = calculator;
        this.clock = clock;
    }

    @Transactional
    public InvoiceResponse create(Long ownerId, InvoiceRequest request) {
        validateDate(request.invoiceDate());
        // This row lock serializes number allocation for one user, including the first invoice in a financial year.
        User owner = userRepository.findByIdForUpdate(ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User was not found"));
        String financialYear = financialYear(request.invoiceDate());
        InvoiceCounter counter = counterRepository.findByOwnerIdAndFinancialYear(ownerId, financialYear)
                .orElseGet(() -> newCounter(ownerId, financialYear));
        int sequence = counter.getNextSequence();
        if (sequence > 9_999) {
            throw new ApiException(HttpStatus.CONFLICT, "Invoice sequence limit reached for this financial year");
        }
        counter.setNextSequence(sequence + 1);
        counterRepository.save(counter);

        Invoice invoice = new Invoice();
        invoice.setOwnerId(ownerId);
        invoice.setSellerStateCode(owner.getStateCode());
        invoice.setInvoiceNumber("INV-" + financialYear + "-" + String.format("%04d", sequence));
        invoice.setStatus(InvoiceStatus.DRAFT);
        applyRequest(invoice, request);
        return toResponse(invoiceRepository.saveAndFlush(invoice));
    }

    public Page<InvoiceResponse> list(Long ownerId, int page, int size, InvoiceStatus status,
            LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "from must be on or before to");
        }
        Specification<Invoice> specification = (root, query, builder) -> builder.equal(root.get("ownerId"), ownerId);
        if (status != null) {
            specification = specification.and((root, query, builder) -> builder.equal(root.get("status"), status));
        }
        if (from != null) {
            specification = specification.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.get("invoiceDate"), from));
        }
        if (to != null) {
            specification = specification.and((root, query, builder) -> builder.lessThanOrEqualTo(root.get("invoiceDate"), to));
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("invoiceDate"), Sort.Order.desc("id")));
        return invoiceRepository.findAll(specification, pageable).map(this::toResponse);
    }

    public InvoiceResponse get(Long ownerId, Long invoiceId) {
        return toResponse(findOwned(ownerId, invoiceId));
    }

    @Transactional
    public InvoiceResponse update(Long ownerId, Long invoiceId, InvoiceRequest request) {
        validateDate(request.invoiceDate());
        Invoice invoice = findOwnedForUpdate(ownerId, invoiceId);
        requireDraft(invoice, "Only DRAFT invoices can be edited");
        if (!financialYear(invoice.getInvoiceDate()).equals(financialYear(request.invoiceDate()))) {
            throw new ApiException(HttpStatus.CONFLICT, "invoiceDate cannot move to another financial year");
        }
        // Delete old item positions before inserting replacements with the same sort order.
        invoice.getItems().clear();
        invoiceRepository.flush();
        applyRequest(invoice, request);
        return toResponse(invoiceRepository.saveAndFlush(invoice));
    }

    @Transactional
    public void delete(Long ownerId, Long invoiceId) {
        Invoice invoice = findOwnedForUpdate(ownerId, invoiceId);
        requireDraft(invoice, "Only DRAFT invoices can be deleted");
        invoiceRepository.delete(invoice);
    }

    @Transactional
    public InvoiceResponse changeStatus(Long ownerId, Long invoiceId, InvoiceStatus requestedStatus) {
        Invoice invoice = findOwnedForUpdate(ownerId, invoiceId);
        if (!isAllowedTransition(invoice.getStatus(), requestedStatus)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Status can move from DRAFT to ISSUED, or from ISSUED to PAID or CANCELLED");
        }
        invoice.setStatus(requestedStatus);
        return toResponse(invoice);
    }

    public MonthlySummaryResponse summary(Long ownerId, String rawMonth) {
        YearMonth month;
        try {
            month = YearMonth.parse(rawMonth);
        } catch (RuntimeException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "month must use YYYY-MM format");
        }
        Object[] totals = invoiceRepository.monthTotals(ownerId, month.atDay(1), month.atEndOfMonth(),
                EnumSet.of(InvoiceStatus.ISSUED, InvoiceStatus.PAID)).get(0);
        return new MonthlySummaryResponse(month.toString(), ((Number) totals[0]).longValue(), money(totals[1]),
                money(totals[2]), money(totals[3]), money(totals[4]));
    }

    static String financialYear(LocalDate date) {
        int startYear = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return startYear + "-" + String.format("%02d", (startYear + 1) % 100);
    }

    private InvoiceCounter newCounter(Long ownerId, String financialYear) {
        InvoiceCounter counter = new InvoiceCounter();
        counter.setOwnerId(ownerId);
        counter.setFinancialYear(financialYear);
        counter.setNextSequence(1);
        return counter;
    }

    private void validateDate(LocalDate date) {
        if (date.isAfter(LocalDate.now(clock))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invoiceDate cannot be in the future");
        }
    }

    private void applyRequest(Invoice invoice, InvoiceRequest request) {
        invoice.setCustomerName(request.customerName().trim());
        invoice.setCustomerStateCode(request.customerStateCode());
        invoice.setInvoiceDate(request.invoiceDate());
        InvoiceCalculator.Calculation calculation = calculator.calculate(invoice.getSellerStateCode(),
                request.customerStateCode(), request.items());
        invoice.setSubTotal(calculation.subTotal());
        invoice.setTotalCgst(calculation.totalCgst());
        invoice.setTotalSgst(calculation.totalSgst());
        invoice.setTotalIgst(calculation.totalIgst());
        invoice.setGrandTotal(calculation.grandTotal());
        invoice.setRoundOff(calculation.roundOff());
        invoice.replaceItems(calculation.items().stream().map(this::toEntity).toList());
    }

    private InvoiceItem toEntity(InvoiceCalculator.CalculatedItem calculated) {
        InvoiceItemRequest request = calculated.request();
        InvoiceItem item = new InvoiceItem();
        item.setSortOrder(calculated.sortOrder());
        item.setDescription(request.description().trim());
        item.setQuantity(request.quantity());
        item.setUnitPrice(calculated.unitPrice());
        item.setGstRate(request.gstRate().setScale(2));
        item.setDiscountPercent(calculated.discountPercent());
        item.setLineAmount(calculated.lineAmount());
        item.setDiscountAmount(calculated.discountAmount());
        item.setTaxableValue(calculated.taxableValue());
        item.setGstAmount(calculated.gstAmount());
        item.setCgst(calculated.cgst());
        item.setSgst(calculated.sgst());
        item.setIgst(calculated.igst());
        return item;
    }

    private Invoice findOwned(Long ownerId, Long invoiceId) {
        return invoiceRepository.findByIdAndOwnerId(invoiceId, ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
    }

    private Invoice findOwnedForUpdate(Long ownerId, Long invoiceId) {
        return invoiceRepository.findForUpdateByIdAndOwnerId(invoiceId, ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invoice was not found"));
    }

    private void requireDraft(Invoice invoice, String message) {
        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, message);
        }
    }

    private boolean isAllowedTransition(InvoiceStatus current, InvoiceStatus requested) {
        return (current == InvoiceStatus.DRAFT && requested == InvoiceStatus.ISSUED)
                || (current == InvoiceStatus.ISSUED
                && (requested == InvoiceStatus.PAID || requested == InvoiceStatus.CANCELLED));
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        List<InvoiceItemResponse> items = invoice.getItems().stream().map(item -> new InvoiceItemResponse(item.getId(),
                item.getSortOrder(), item.getDescription(), item.getQuantity(), item.getUnitPrice(), item.getGstRate(),
                item.getDiscountPercent(), item.getLineAmount(), item.getDiscountAmount(), item.getTaxableValue(),
                item.getGstAmount(), item.getCgst(), item.getSgst(), item.getIgst())).toList();
        return new InvoiceResponse(invoice.getId(), invoice.getInvoiceNumber(), invoice.getCustomerName(),
                invoice.getSellerStateCode(), invoice.getCustomerStateCode(), invoice.getInvoiceDate(), invoice.getStatus(),
                items, invoice.getSubTotal(), invoice.getTotalCgst(), invoice.getTotalSgst(), invoice.getTotalIgst(),
                invoice.getGrandTotal(), invoice.getRoundOff());
    }

    private BigDecimal money(Object value) {
        return ((BigDecimal) value).setScale(2, RoundingMode.HALF_UP);
    }
}
