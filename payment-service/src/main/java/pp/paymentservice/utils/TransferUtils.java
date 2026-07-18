package pp.paymentservice.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.experimental.UtilityClass;
import pp.EventType;
import pp.TransferInitiatedEvent;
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

    public OutboxEvent buildOutboxEvent(TransferInitiatedEvent event) throws JsonProcessingException {
        return OutboxEvent.builder()
                .eventId(event.eventId())
                .eventType(EventType.TRANSFER_INITIATED.name())
                .payload(objectMapper.writeValueAsString(event))
                .createdAt(Instant.now())
                .build();
    }
}
