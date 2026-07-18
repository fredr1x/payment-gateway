package pp.paymentservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import pp.*;
import pp.paymentservice.dto.TransferRequest;
import pp.paymentservice.entities.OutboxEvent;
import pp.paymentservice.entities.Transfer;
import pp.paymentservice.enums.TransferStatus;

import java.time.Instant;
import java.util.UUID;

@UtilityClass
public class TransferUtils {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Transfer buildTransfer(TransferRequest request) {
        return Transfer.builder()
                .fromAccountId(request.fromAccountId())
                .toAccountId(request.toAccountId())
                .amount(request.amount())
                .status(TransferStatus.INITIATED)
                .currency(request.currency())
                .createdAt(Instant.now())
                .build();
    }

    public TransferInitiatedEvent buildTransferInitiatedEvent(Transfer transfer) {
        return TransferInitiatedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transfer.getId())
                .fromAccountId(transfer.getFromAccountId())
                .toAccountId(transfer.getToAccountId())
                .amount(transfer.getAmount())
                .currency(transfer.getCurrency())
                .build();
    }

    public CreditRequestedEvent buildCreditRequestedEvent(UUID transferId) {
        return CreditRequestedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .build();
    }

    public TransferFailedEvent buildTransferFailedEvent(UUID transferId, String reason) {
        return TransferFailedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .reason(reason)
                .build();
    }

    public static TransferCompletedEvent buildTransferCompletedEvent(UUID transferId) {
        return TransferCompletedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .build();
    }

    public FundsReleaseRequestedEvent buildFundsReleaseRequestedEvent(UUID transferId) {
        return FundsReleaseRequestedEvent.builder()
                .eventId(UUID.randomUUID())
                .transferId(transferId)
                .build();
    }

    public OutboxEvent buildOutboxEvent(Object event, String eventType) throws JsonProcessingException {
        return OutboxEvent.builder()
                .eventId(UUID.randomUUID())
                .eventType(eventType)
                .payload(objectMapper.writeValueAsString(event))
                .createdAt(Instant.now())
                .build();
    }
}
