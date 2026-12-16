package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.entity.Order;

import java.util.List;

public interface CheckoutOrderService {
    CheckoutOrderDtos.CheckoutQuoteDto createCheckoutQuote(Long customerId, CheckoutOrderDtos.CheckoutQuoteRequest request);
    CheckoutOrderDtos.OrderDetailDto placeOrder(Long customerId, String requestId, CheckoutOrderDtos.CheckoutOrderRequest request);
    OrderPageResult listCustomerOrders(Long customerId, int page, int size);
    CheckoutOrderDtos.OrderDetailDto getCustomerOrder(Long customerId, String orderNumber);
    CheckoutOrderDtos.OrderDetailDto cancelCustomerOrder(Long customerId, String orderNumber, String reason);
    CheckoutOrderDtos.OrderDetailDto toOrderDetailDto(Order order, boolean includeStaffNotes);
    CheckoutOrderDtos.OrderSummaryDto toOrderSummaryDto(Order order);

    record OrderPageResult(List<CheckoutOrderDtos.OrderSummaryDto> items, StandardResponse.PaginationMeta pagination) {}
}
