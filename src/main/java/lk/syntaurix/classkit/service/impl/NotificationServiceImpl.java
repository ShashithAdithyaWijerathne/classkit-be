package lk.syntaurix.classkit.service.impl;

import lk.syntaurix.classkit.entity.Customer;
import lk.syntaurix.classkit.entity.NotificationItem;
import lk.syntaurix.classkit.repo.NotificationItemRepository;
import lk.syntaurix.classkit.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationItemRepository notificationRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void notifyCustomer(Customer customer, String eventType,
                               String titleEn, String titleSi,
                               String messageEn, String messageSi,
                               String linkUrl) {
        try {
            NotificationItem item = NotificationItem.builder()
                    .customer(customer)
                    .eventType(eventType)
                    .titleEn(titleEn)
                    .titleSi(titleSi)
                    .messageEn(messageEn)
                    .messageSi(messageSi)
                    .linkUrl(linkUrl)
                    .read(false)
                    .build();
            notificationRepository.save(item);
        } catch (Exception ex) {
            // Never fail checkout or fulfilment if notification persistence fails
            log.warn("Failed to record customer notification {}: {}", eventType, ex.getMessage());
        }
    }
}
