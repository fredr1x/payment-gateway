package pp.paymentservice.entities;

import jakarta.persistence.*;
import lombok.*;
import pp.enums.Currency;
import pp.paymentservice.enums.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "transfers")
public class Transfer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "from_account_id")
    private UUID fromAccountId;

    @Column(name = "to_account_id")
    private UUID toAccountId;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "status", length = 32)
    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    @Column(name = "currency", length = 3)
    @Enumerated(EnumType.STRING)
    private Currency currency;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
