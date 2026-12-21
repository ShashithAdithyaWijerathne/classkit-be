package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.config.AppProperties;
import lk.syntaurix.classkit.dto.BooklistSupportDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.BooklistAttachment;
import lk.syntaurix.classkit.entity.BooklistQuote;
import lk.syntaurix.classkit.entity.BooklistQuoteItem;
import lk.syntaurix.classkit.entity.BooklistRequest;
import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.ProductSku;
import lk.syntaurix.classkit.entity.SupportCase;
import lk.syntaurix.classkit.entity.SupportMessage;
import lk.syntaurix.classkit.enums.BooklistStatus;
import lk.syntaurix.classkit.enums.SupportCaseStatus;
import lk.syntaurix.classkit.exceptions.ApiException;
import lk.syntaurix.classkit.mappers.ClassKitMapper;
import lk.syntaurix.classkit.repo.BooklistAttachmentRepository;
import lk.syntaurix.classkit.repo.OrderRepository;
import lk.syntaurix.classkit.repo.BooklistQuoteRepository;
import lk.syntaurix.classkit.repo.BooklistRequestRepository;
import lk.syntaurix.classkit.repo.CustomerRepository;
import lk.syntaurix.classkit.repo.ProductSkuRepository;
import lk.syntaurix.classkit.repo.SupportCaseRepository;
import lk.syntaurix.classkit.service.BooklistSupportService;
import lk.syntaurix.classkit.service.IdempotencyService;
import lk.syntaurix.classkit.service.NotificationService;
import lk.syntaurix.classkit.util.TimeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BooklistSupportServiceImpl implements BooklistSupportService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf", "image/jpeg", "image/png", "image/webp"
    );

    private final AppProperties appProperties;
    private final CustomerRepository customerRepository;
    private final BooklistRequestRepository booklistRequestRepository;
    private final BooklistAttachmentRepository attachmentRepository;
    private final BooklistQuoteRepository quoteRepository;
    private final ProductSkuRepository skuRepository;
    private final OrderRepository orderRepository;
    private final SupportCaseRepository supportCaseRepository;
    private final IdempotencyService idempotencyService;
    private final NotificationService notificationService;
    private final ClassKitMapper mapper;

    @Override
    @Transactional
    public BooklistSupportDtos.BooklistRequestDto submitBooklist(Long customerId, String gradeLabel, String schoolName,
                                                                 String customerNotes, MultipartFile file) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));

        if (gradeLabel == null || gradeLabel.isBlank()) {
            throw ApiException.badRequest("GRADE_REQUIRED", "Please select a grade for your booklist.");
        }

        String reqNumber = "BL-" + LocalDate.now(TimeUtil.COLOMBO).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();

        BooklistRequest req = BooklistRequest.builder()
                .requestNumber(reqNumber)
                .customer(customer)
                .gradeLabel(gradeLabel.trim())
                .schoolName(schoolName != null && !schoolName.isBlank() ? schoolName.trim() : null)
                .customerNotes(customerNotes != null && !customerNotes.isBlank() ? customerNotes.trim() : null)
                .status(BooklistStatus.SUBMITTED)
                .build();

        if (file != null && !file.isEmpty()) {
            String ct = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
            if (!ALLOWED_CONTENT_TYPES.contains(ct)) {
                throw ApiException.badRequest("INVALID_FILE_TYPE",
                        "Only PDF, JPEG, PNG, or WEBP files are accepted for booklists.");
            }
            if (file.getSize() > 10L * 1024L * 1024L) {
                throw ApiException.badRequest("FILE_TOO_LARGE", "Booklist file must be 10 MB or smaller.");
            }
            String ext = switch (ct) {
                case "application/pdf" -> ".pdf";
                case "image/png" -> ".png";
                case "image/webp" -> ".webp";
                default -> ".jpg";
            };
            String storageKey = UUID.randomUUID() + ext;
            saveFileToPrivateStorage(storageKey, file);

            String orig = file.getOriginalFilename() != null ? file.getOriginalFilename() : "booklist" + ext;
            req.getAttachments().add(BooklistAttachment.builder()
                    .booklistRequest(req)
                    .storageKey(storageKey)
                    .originalFilename(orig)
                    .contentType(ct)
                    .sizeBytes(file.getSize())
                    .build());
        }

        BooklistRequest saved = booklistRequestRepository.save(req);
        return toBooklistDto(saved, false);
    }

    @Override
    @Transactional(readOnly = true)
    public BooklistPageResult listCustomerBooklists(Long customerId, int page, int size) {
        Page<BooklistRequest> res = booklistRequestRepository.findByCustomerIdOrderByCreatedAtDesc(
                customerId, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new BooklistPageResult(
                res.getContent().stream().map(b -> toBooklistDto(b, false)).toList(),
                StandardResponse.PaginationMeta.builder()
                        .pageNumber(res.getNumber())
                        .pageSize(res.getSize())
                        .totalRecords(res.getTotalElements())
                        .pageCount(res.getTotalPages())
                        .build()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BooklistSupportDtos.BooklistRequestDto getCustomerBooklist(Long customerId, Long id) {
        BooklistRequest req = booklistRequestRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> ApiException.notFound("BOOKLIST_NOT_FOUND", "Booklist request not found."));
        return toBooklistDto(req, false);
    }

    @Override
    @Transactional
    public BooklistSupportDtos.BooklistRequestDto requestRevision(Long customerId, Long id, String note) {
        BooklistRequest req = booklistRequestRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> ApiException.notFound("BOOKLIST_NOT_FOUND", "Booklist request not found."));
        if (req.getStatus() != BooklistStatus.QUOTED) {
            throw ApiException.conflict("REVISION_NOT_ALLOWED", "Revision can only be requested on a quoted booklist.");
        }
        req.getQuotes().stream().findFirst().ifPresent(q -> q.setRevisionRequestNote(note.trim()));
        req.setStatus(BooklistStatus.REVISION_REQUESTED);
        return toBooklistDto(booklistRequestRepository.save(req), false);
    }

    @Override
    @Transactional
    public BooklistSupportDtos.BooklistRequestDto acceptQuote(Long customerId, Long id, String requestId,
                                                              BooklistSupportDtos.BooklistAcceptRequest request) {
        return idempotencyService.executeIdempotent(
                "CUSTOMER:" + customerId,
                "BOOKLIST_ACCEPT:" + id,
                requestId,
                request,
                200,
                BooklistSupportDtos.BooklistRequestDto.class,
                () -> doAcceptQuote(customerId, id, request)
        );
    }

    private BooklistSupportDtos.BooklistRequestDto doAcceptQuote(Long customerId, Long id,
                                                                 BooklistSupportDtos.BooklistAcceptRequest request) {
        BooklistRequest req = booklistRequestRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> ApiException.notFound("BOOKLIST_NOT_FOUND", "Booklist request not found."));
        if (req.getStatus() == BooklistStatus.CONVERTED) {
            throw ApiException.conflict("BOOKLIST_ALREADY_CONVERTED", "This booklist has already been converted to an order.");
        }

        BooklistQuote quote = quoteRepository.findByIdAndBooklistRequestId(request.getQuoteId(), id)
                .orElseThrow(() -> ApiException.notFound("QUOTE_NOT_FOUND", "Quote version not found."));

        if (quote.isSuperseded()) {
            throw ApiException.conflict("QUOTE_SUPERSEDED", "This quote version has been superseded by a newer revision.");
        }
        if (quote.getExpiresAt().isBefore(Instant.now())) {
            req.setStatus(BooklistStatus.EXPIRED);
            booklistRequestRepository.save(req);
            throw ApiException.conflict("QUOTE_EXPIRED", "This quote has expired. Please request a revision.");
        }

        boolean hasSubs = quote.getItems().stream().anyMatch(BooklistQuoteItem::isSubstitute);
        if (hasSubs && !request.isApproveSubstitutions()) {
            throw ApiException.badRequest("SUBSTITUTIONS_APPROVAL_REQUIRED",
                    "Please review and approve the suggested substitute items before accepting this quote.");
        }

        quote.setAccepted(true);
        quote.setSubstitutionsApproved(hasSubs && request.isApproveSubstitutions());
        req.setStatus(BooklistStatus.ACCEPTED);
        return toBooklistDto(booklistRequestRepository.save(req), false);
    }

    @Override
    @Transactional(readOnly = true)
    public AttachmentDownload downloadAttachment(Long attachmentId, Long customerIdOrNull, boolean isStaff) {
        BooklistAttachment att = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> ApiException.notFound("ATTACHMENT_NOT_FOUND", "Attachment not found."));

        if (!isStaff) {
            if (customerIdOrNull == null || !att.getBooklistRequest().getCustomer().getId().equals(customerIdOrNull)) {
                throw ApiException.forbidden("FORBIDDEN", "You do not have permission to download this file.");
            }
        }

        Path path = Paths.get(appProperties.getStorage().getUploadDir()).resolve(att.getStorageKey()).normalize();
        if (!Files.exists(path)) {
            throw ApiException.notFound("FILE_MISSING", "Attachment file is missing on storage.");
        }
        return new AttachmentDownload(new FileSystemResource(path), att.getOriginalFilename(), att.getContentType());
    }

    @Override
    @Transactional(readOnly = true)
    public BooklistPageResult listAdminBooklists(String status, String q, int page, int size) {
        BooklistStatus st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = BooklistStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        String cleanQ = (q == null || q.isBlank()) ? null : q.trim();
        Page<BooklistRequest> res = booklistRequestRepository.searchAdmin(
                st, cleanQ, PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50)));
        return new BooklistPageResult(
                res.getContent().stream().map(b -> toBooklistDto(b, true)).toList(),
                StandardResponse.PaginationMeta.builder()
                        .pageNumber(res.getNumber())
                        .pageSize(res.getSize())
                        .totalRecords(res.getTotalElements())
                        .pageCount(res.getTotalPages())
                        .build()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BooklistSupportDtos.BooklistRequestDto getAdminBooklist(Long id) {
        BooklistRequest req = booklistRequestRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("BOOKLIST_NOT_FOUND", "Booklist request not found."));
        return toBooklistDto(req, true);
    }

    @Override
    @Transactional
    public BooklistSupportDtos.BooklistRequestDto issueQuote(Long id, String staffName,
                                                             BooklistSupportDtos.BooklistQuoteCreateRequest request) {
        BooklistRequest req = booklistRequestRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("BOOKLIST_NOT_FOUND", "Booklist request not found."));
        if (req.getStatus() == BooklistStatus.CONVERTED || req.getStatus() == BooklistStatus.CANCELLED) {
            throw ApiException.conflict("QUOTE_NOT_ALLOWED", "Cannot issue a quote for a converted or cancelled booklist.");
        }

        int nextVersion = req.getQuotes().stream()
                .mapToInt(BooklistQuote::getVersionNumber)
                .max().orElse(0) + 1;

        for (BooklistQuote old : req.getQuotes()) {
            old.setSuperseded(true);
        }

        BooklistQuote quote = BooklistQuote.builder()
                .booklistRequest(req)
                .versionNumber(nextVersion)
                .staffNotes(request.getStaffNotes())
                .subtotalLkr(BigDecimal.ZERO)
                .expiresAt(Instant.now().plusSeconds(request.getValidDays() * 86400L))
                .superseded(false)
                .accepted(false)
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        for (BooklistSupportDtos.BooklistQuoteItemInput itemIn : request.getItems()) {
            ProductSku sku = skuRepository.findById(itemIn.getSkuId())
                    .filter(ProductSku::isActive)
                    .orElseThrow(() -> ApiException.badRequest("SKU_UNAVAILABLE", "Selected SKU is inactive or missing."));
            BigDecimal lineTotal = sku.getPriceLkr().multiply(BigDecimal.valueOf(itemIn.getQuantity()));
            subtotal = subtotal.add(lineTotal);
            quote.getItems().add(BooklistQuoteItem.builder()
                    .quote(quote)
                    .sku(sku)
                    .requestedItemText(itemIn.getRequestedItemText().trim())
                    .quantity(itemIn.getQuantity())
                    .unitPriceLkr(sku.getPriceLkr())
                    .lineTotalLkr(lineTotal)
                    .substitute(itemIn.isSubstitute())
                    .substituteReason(itemIn.getSubstituteReason())
                    .build());
        }
        quote.setSubtotalLkr(subtotal);
        req.getQuotes().add(0, quote);
        req.setStatus(BooklistStatus.QUOTED);

        BooklistRequest saved = booklistRequestRepository.save(req);

        notificationService.notifyCustomer(
                req.getCustomer(),
                "BOOKLIST_QUOTED",
                "Booklist quote v" + nextVersion + " ready",
                req.getRequestNumber() + " පොත් ලැයිස්තු මිල ගණන සූදානම්",
                "We prepared quote v" + nextVersion + " for " + req.getRequestNumber() + " (LKR " + mapper.money(subtotal) + ").",
                req.getRequestNumber() + " සඳහා මිල ගණන් සූදානම් කර ඇත.",
                "/account/booklists/" + req.getId()
        );

        return toBooklistDto(saved, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BooklistSupportDtos.SupportCaseDto> listCustomerSupportCases(Long customerId, String orderNumber) {
        List<SupportCase> cases = (orderNumber != null && !orderNumber.isBlank())
                ? supportCaseRepository.findByCustomerIdAndOrderNumberOrderByCreatedAtDesc(customerId, orderNumber.trim())
                : supportCaseRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        return cases.stream().map(c -> toSupportCaseDto(c, false)).toList();
    }

    @Override
    @Transactional
    public BooklistSupportDtos.SupportCaseDto createCustomerSupportCase(Long customerId, BooklistSupportDtos.SupportCaseCreateRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Customer not found."));

        String type = request.getCaseType() == null ? "GENERAL"
                : request.getCaseType().strip().toUpperCase(java.util.Locale.ROOT);
        String number = request.getOrderNumber() == null ? "" : request.getOrderNumber().strip();
        if (!java.util.Set.of("GENERAL", "RETURN", "CANCELLATION").contains(type)) {
            throw ApiException.badRequest("INVALID_CASE_TYPE", "Unsupported case type.");
        }
        if (number.isBlank() && !"GENERAL".equals(type)) {
            throw ApiException.badRequest("ORDER_REQUIRED", "Select an order.");
        }
        if (!number.isBlank()) {
            var order = orderRepository.findByOrderNumberAndCustomerId(number, customerId)
                    .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Order not found."));
            if ("RETURN".equals(type) && !ReturnEligibility.allows(order.getStatus())) {
                throw ApiException.badRequest("RETURN_NOT_ELIGIBLE", "This order is not eligible for return.");
            }
            number = order.getOrderNumber();
        }

        String caseNumber = "SUP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        SupportCase sc = SupportCase.builder()
                .caseNumber(caseNumber)
                .customer(customer)
                .orderNumber(number.isBlank() ? null : number)
                .subject(request.getSubject().trim())
                .caseType(type)
                .status(SupportCaseStatus.OPEN)
                .build();

        sc.getMessages().add(SupportMessage.builder()
                .supportCase(sc)
                .senderType("CUSTOMER")
                .senderName(customer.getFullName())
                .body(request.getMessage().trim())
                .internalNote(false)
                .build());

        return toSupportCaseDto(supportCaseRepository.save(sc), false);
    }

    @Override
    @Transactional
    public BooklistSupportDtos.SupportCaseDto replyCustomerSupportCase(Long customerId, Long caseId, String body) {
        SupportCase sc = supportCaseRepository.findByIdAndCustomerId(caseId, customerId)
                .orElseThrow(() -> ApiException.notFound("CASE_NOT_FOUND", "Support case not found."));
        sc.getMessages().add(SupportMessage.builder()
                .supportCase(sc)
                .senderType("CUSTOMER")
                .senderName(sc.getCustomer().getFullName())
                .body(body.trim())
                .internalNote(false)
                .build());
        if (sc.getStatus() == SupportCaseStatus.AWAITING_CUSTOMER || sc.getStatus() == SupportCaseStatus.RESOLVED) {
            sc.setStatus(SupportCaseStatus.OPEN);
        }
        return toSupportCaseDto(supportCaseRepository.save(sc), false);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportPageResult listAdminSupportCases(String status, int page, int size) {
        PageRequest pr = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<SupportCase> res;
        if (status != null && !status.isBlank()) {
            SupportCaseStatus st = SupportCaseStatus.valueOf(status.trim().toUpperCase());
            res = supportCaseRepository.findByStatusOrderByCreatedAtDesc(st, pr);
        } else {
            res = supportCaseRepository.findAllByOrderByCreatedAtDesc(pr);
        }
        return new SupportPageResult(
                res.getContent().stream().map(c -> toSupportCaseDto(c, true)).toList(),
                StandardResponse.PaginationMeta.builder()
                        .pageNumber(res.getNumber())
                        .pageSize(res.getSize())
                        .totalRecords(res.getTotalElements())
                        .pageCount(res.getTotalPages())
                        .build()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BooklistSupportDtos.SupportCaseDto getAdminSupportCase(Long caseId) {
        SupportCase sc = supportCaseRepository.findById(caseId)
                .orElseThrow(() -> ApiException.notFound("CASE_NOT_FOUND", "Support case not found."));
        return toSupportCaseDto(sc, true);
    }

    @Override
    @Transactional
    public BooklistSupportDtos.SupportCaseDto replyAdminSupportCase(Long caseId, String staffName,
                                                                    BooklistSupportDtos.SupportMessageRequest request) {
        SupportCase sc = supportCaseRepository.findById(caseId)
                .orElseThrow(() -> ApiException.notFound("CASE_NOT_FOUND", "Support case not found."));
        sc.getMessages().add(SupportMessage.builder()
                .supportCase(sc)
                .senderType("STAFF")
                .senderName(staffName)
                .body(request.getBody().trim())
                .internalNote(request.isInternalNote())
                .build());
        if (request.getNewStatus() != null && !request.getNewStatus().isBlank()) {
            sc.setStatus(SupportCaseStatus.valueOf(request.getNewStatus().trim().toUpperCase()));
        } else if (!request.isInternalNote()) {
            sc.setStatus(SupportCaseStatus.AWAITING_CUSTOMER);
        }
        return toSupportCaseDto(supportCaseRepository.save(sc), true);
    }

    private void saveFileToPrivateStorage(String storageKey, MultipartFile file) {
        try {
            Path dir = Paths.get(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(storageKey).normalize();
            file.transferTo(target);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store booklist upload", ex);
        }
    }

    private BooklistSupportDtos.BooklistRequestDto toBooklistDto(BooklistRequest req, boolean isStaff) {
        String downloadPrefix = isStaff ? "/api/v1/admin/booklists/attachments/" : "/api/v1/me/booklists/attachments/";
        List<BooklistSupportDtos.BooklistAttachmentDto> atts = req.getAttachments().stream()
                .map(a -> BooklistSupportDtos.BooklistAttachmentDto.builder()
                        .id(a.getId())
                        .originalFilename(a.getOriginalFilename())
                        .contentType(a.getContentType())
                        .sizeBytes(a.getSizeBytes())
                        .downloadUrl(downloadPrefix + a.getId())
                        .build())
                .toList();

        Instant now = Instant.now();
        List<BooklistSupportDtos.BooklistQuoteDto> quoteDtos = req.getQuotes().stream()
                .map(q -> {
                    boolean hasSubs = q.getItems().stream().anyMatch(BooklistQuoteItem::isSubstitute);
                    List<BooklistSupportDtos.BooklistQuoteItemDto> items = q.getItems().stream()
                            .map(qi -> BooklistSupportDtos.BooklistQuoteItemDto.builder()
                                    .id(qi.getId())
                                    .skuId(qi.getSku().getId())
                                    .skuCode(qi.getSku().getSkuCode())
                                    .productTitle(qi.getSku().getProduct().getTitleEn())
                                    .brandName(qi.getSku().getBrand().getName())
                                    .variantLabel(qi.getSku().getVariantLabel())
                                    .requestedItemText(qi.getRequestedItemText())
                                    .quantity(qi.getQuantity())
                                    .unitPriceLkr(mapper.money(qi.getUnitPriceLkr()))
                                    .lineTotalLkr(mapper.money(qi.getLineTotalLkr()))
                                    .substitute(qi.isSubstitute())
                                    .substituteReason(qi.getSubstituteReason())
                                    .availableStock(qi.getSku().getAvailableStock())
                                    .build())
                            .toList();
                    return BooklistSupportDtos.BooklistQuoteDto.builder()
                            .id(q.getId())
                            .versionNumber(q.getVersionNumber())
                            .staffNotes(q.getStaffNotes())
                            .revisionRequestNote(q.getRevisionRequestNote())
                            .subtotalLkr(mapper.money(q.getSubtotalLkr()))
                            .expiresAt(TimeUtil.formatColombo(q.getExpiresAt()))
                            .expired(q.getExpiresAt().isBefore(now))
                            .superseded(q.isSuperseded())
                            .accepted(q.isAccepted())
                            .substitutionsApproved(q.isSubstitutionsApproved())
                            .hasSubstitutions(hasSubs)
                            .createdAt(TimeUtil.formatColombo(q.getCreatedAt()))
                            .items(items)
                            .build();
                })
                .toList();

        return BooklistSupportDtos.BooklistRequestDto.builder()
                .id(req.getId())
                .requestNumber(req.getRequestNumber())
                .customerId(req.getCustomer().getId())
                .customerName(req.getCustomer().getFullName())
                .customerMobile(req.getCustomer().getMobileNumber())
                .gradeLabel(req.getGradeLabel())
                .schoolName(req.getSchoolName())
                .customerNotes(req.getCustomerNotes())
                .status(req.getStatus().name())
                .convertedOrderNumber(req.getConvertedOrderNumber())
                .createdAt(TimeUtil.formatColombo(req.getCreatedAt()))
                .attachments(atts)
                .quotes(quoteDtos)
                .build();
    }

    private BooklistSupportDtos.SupportCaseDto toSupportCaseDto(SupportCase sc, boolean includeInternal) {
        List<BooklistSupportDtos.SupportMessageDto> msgs = sc.getMessages().stream()
                .filter(m -> includeInternal || !m.isInternalNote())
                .map(m -> BooklistSupportDtos.SupportMessageDto.builder()
                        .id(m.getId())
                        .senderType(m.getSenderType())
                        .senderName(m.getSenderName())
                        .body(m.getBody())
                        .internalNote(m.isInternalNote())
                        .createdAt(TimeUtil.formatColombo(m.getCreatedAt()))
                        .build())
                .toList();

        return BooklistSupportDtos.SupportCaseDto.builder()
                .id(sc.getId())
                .caseNumber(sc.getCaseNumber())
                .customerId(sc.getCustomer().getId())
                .customerName(sc.getCustomer().getFullName())
                .customerMobile(sc.getCustomer().getMobileNumber())
                .orderNumber(sc.getOrderNumber())
                .subject(sc.getSubject())
                .caseType(sc.getCaseType())
                .status(sc.getStatus().name())
                .createdAt(TimeUtil.formatColombo(sc.getCreatedAt()))
                .messages(msgs)
                .build();
    }
}
