package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.BooklistSupportDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface BooklistSupportService {
    BooklistSupportDtos.BooklistRequestDto submitBooklist(Long customerId, String gradeLabel, String schoolName,
                                                          String customerNotes, MultipartFile file);
    BooklistPageResult listCustomerBooklists(Long customerId, int page, int size);
    BooklistSupportDtos.BooklistRequestDto getCustomerBooklist(Long customerId, Long id);
    BooklistSupportDtos.BooklistRequestDto requestRevision(Long customerId, Long id, String note);
    BooklistSupportDtos.BooklistRequestDto acceptQuote(Long customerId, Long id, String requestId, BooklistSupportDtos.BooklistAcceptRequest request);
    AttachmentDownload downloadAttachment(Long attachmentId, Long customerIdOrNull, boolean isStaff);

    BooklistPageResult listAdminBooklists(String status, String q, int page, int size);
    BooklistSupportDtos.BooklistRequestDto getAdminBooklist(Long id);
    BooklistSupportDtos.BooklistRequestDto issueQuote(Long id, String staffName, BooklistSupportDtos.BooklistQuoteCreateRequest request);

    List<BooklistSupportDtos.SupportCaseDto> listCustomerSupportCases(Long customerId, String orderNumber);
    BooklistSupportDtos.SupportCaseDto createCustomerSupportCase(Long customerId, BooklistSupportDtos.SupportCaseCreateRequest request);
    BooklistSupportDtos.SupportCaseDto replyCustomerSupportCase(Long customerId, Long caseId, String body);

    SupportPageResult listAdminSupportCases(String status, int page, int size);
    BooklistSupportDtos.SupportCaseDto getAdminSupportCase(Long caseId);
    BooklistSupportDtos.SupportCaseDto replyAdminSupportCase(Long caseId, String staffName, BooklistSupportDtos.SupportMessageRequest request);

    record BooklistPageResult(List<BooklistSupportDtos.BooklistRequestDto> items, StandardResponse.PaginationMeta pagination) {}
    record SupportPageResult(List<BooklistSupportDtos.SupportCaseDto> items, StandardResponse.PaginationMeta pagination) {}
    record AttachmentDownload(Resource resource, String filename, String contentType) {}
}
