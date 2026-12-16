package lk.syntaurix.classkit.service;

import lk.syntaurix.classkit.entity.Customer;

public interface NotificationService {
    void notifyCustomer(Customer customer, String eventType,
                        String titleEn, String titleSi,
                        String messageEn, String messageSi,
                        String linkUrl);
}
