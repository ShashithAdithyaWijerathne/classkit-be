package lk.syntaurix.classkit.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lk.syntaurix.classkit.enums.OrderStatus;
import lk.syntaurix.classkit.enums.PaymentMethod;
import lk.syntaurix.classkit.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Column(name = "currency", nullable = false, length = 5)
    @Builder.Default
    private String currency = "LKR";

    @Column(name = "subtotal_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotalLkr;

    @Column(name = "shipping_fee_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal shippingFeeLkr;

    @Column(name = "discount_lkr", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discountLkr = BigDecimal.ZERO;

    @Column(name = "total_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalLkr;

    @Column(name = "delivery_recipient_name", nullable = false, length = 120)
    private String deliveryRecipientName;

    @Column(name = "delivery_contact_mobile", nullable = false, length = 20)
    private String deliveryContactMobile;

    @Column(name = "delivery_address_line1", nullable = false, length = 200)
    private String deliveryAddressLine1;

    @Column(name = "delivery_address_line2", length = 200)
    private String deliveryAddressLine2;

    @Column(name = "delivery_city", nullable = false, length = 80)
    private String deliveryCity;

    @Column(name = "delivery_district", nullable = false, length = 80)
    private String deliveryDistrict;

    @Column(name = "delivery_postal_code", length = 20)
    private String deliveryPostalCode;

    @Column(name = "delivery_zone_name", nullable = false, length = 100)
    private String deliveryZoneName;

    @Column(name = "delivery_notes", length = 300)
    private String deliveryNotes;

    @Column(name = "estimated_delivery_date")
    private LocalDate estimatedDeliveryDate;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancellation_reason", length = 300)
    private String cancellationReason;

    @Column(name = "source_booklist_id")
    private Long sourceBooklistId;

    @Column(name = "staff_internal_notes", length = 1000)
    private String staffInternalNotes;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @Builder.Default
    private List<Parcel> parcels = new ArrayList<>();
}
