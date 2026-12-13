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
import lk.syntaurix.classkit.enums.BooklistStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "booklist_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BooklistRequest extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_number", nullable = false, unique = true, length = 40)
    private String requestNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "grade_label", nullable = false, length = 80)
    private String gradeLabel;

    @Column(name = "school_name", length = 160)
    private String schoolName;

    @Column(name = "customer_notes", length = 1500)
    private String customerNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private BooklistStatus status;

    @Column(name = "converted_order_number", length = 40)
    private String convertedOrderNumber;

    @OneToMany(mappedBy = "booklistRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BooklistAttachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "booklistRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versionNumber DESC")
    @Builder.Default
    private List<BooklistQuote> quotes = new ArrayList<>();
}
