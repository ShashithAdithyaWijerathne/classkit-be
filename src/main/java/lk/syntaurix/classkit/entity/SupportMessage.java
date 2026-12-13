package lk.syntaurix.classkit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "support_messages")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportMessage extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "support_case_id", nullable = false)
    private SupportCase supportCase;

    @Column(name = "sender_type", nullable = false, length = 20)
    private String senderType; // CUSTOMER or STAFF

    @Column(name = "sender_name", nullable = false, length = 120)
    private String senderName;

    @Column(name = "body", nullable = false, length = 2000)
    private String body;

    @Column(name = "internal_note", nullable = false)
    @Builder.Default
    private boolean internalNote = false;
}
