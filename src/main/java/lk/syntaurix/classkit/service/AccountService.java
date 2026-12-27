package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.dto.AccountDtos;
import lk.syntaurix.classkit.dto.AuthDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;

import java.util.List;

public interface AccountService {
    AuthDtos.CustomerProfileDto getProfile(Long customerId);
    AuthDtos.CustomerProfileDto updateProfile(Long customerId, AccountDtos.UpdateProfileRequest request);

    List<AccountDtos.AddressDto> listAddresses(Long customerId);
    AccountDtos.AddressDto createAddress(Long customerId, AccountDtos.AddressRequest request);
    AccountDtos.AddressDto updateAddress(Long customerId, Long addressId, AccountDtos.AddressRequest request);
    void deleteAddress(Long customerId, Long addressId);
    AccountDtos.AddressDto setDefaultAddress(Long customerId, Long addressId);

    AccountDtos.CartDto getCart(Long customerId);
    AccountDtos.CartDto addCustomPack(Long customerId, AccountDtos.CustomPackRequest request);
    AccountDtos.CartDto addCartItem(Long customerId, AccountDtos.CartItemRequest request);
    AccountDtos.CartDto updateCartItemQuantity(Long customerId, Long itemId, int quantity);
    AccountDtos.CartDto removeCartItem(Long customerId, Long itemId);
    AccountDtos.CartDto mergeGuestCart(Long customerId, AccountDtos.MergeCartRequest request);

    NotificationPageResult listNotifications(Long customerId, int page, int size);
    void markNotificationRead(Long customerId, Long notificationId);

    record NotificationPageResult(List<AccountDtos.NotificationDto> items, StandardResponse.PaginationMeta pagination) {}
}
