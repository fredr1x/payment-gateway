package pp.paymentservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.EventType;
import pp.paymentservice.constants.PaymentConstants;
import pp.paymentservice.dto.TransferRequest;
import pp.paymentservice.dto.TransferResponse;
import pp.paymentservice.entities.Transfer;
import pp.paymentservice.enums.TransferStatus;
import pp.paymentservice.mapper.TransferMapper;
import pp.paymentservice.observability.TransferMetrics;
import pp.paymentservice.repository.OutboxEventRepository;
import pp.paymentservice.repository.TransferRepository;
import pp.paymentservice.utils.TransferUtils;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class TransferService {

    private final TransferRepository transferRepository;
    private final OutboxEventRepository outboxEventRepository;

    private final TransferMapper transferMapper;
    private final TransferMetrics transferMetrics;

    public Transfer findEntityById(UUID id) {
        return transferRepository
                .findById(id)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));
    }

    public TransferResponse findById(UUID id) {
        return transferRepository.findById(id)
                .map(transferMapper::toTransferResponse)
                .orElseThrow(() -> new RuntimeException("Transfer not found"));
    }

    @Transactional
    public TransferResponse initiateTransfer(TransferRequest request) {
        var transfer = TransferUtils.buildTransfer(request);
        var saved = transferRepository.save(transfer);

        var transferInitiatedEvent = TransferUtils.buildTransferInitiatedEvent(saved);
        try {
            var outboxEvent = TransferUtils.buildOutboxEvent(transferInitiatedEvent, EventType.TRANSFER_INITIATED.getTopicName());
            outboxEventRepository.save(outboxEvent);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert event into JSON format", e);
        }

        return transferMapper.toTransferResponse(saved);
    }

    @Transactional
    public void updateStatus(UUID transferId, TransferStatus transferStatus, EventType eventType) {
        var transfer = findEntityById(transferId);
        transfer.setStatus(transferStatus);
        transfer.setUpdatedAt(Instant.now());
        var saved = transferRepository.save(transfer);

        if (transferStatus == TransferStatus.RESERVED) {
            saveCreditRequestedEvent(saved.getId());
        }

        else if (transferStatus == TransferStatus.FAILED) {
            String reason = "";
            if (eventType == EventType.FUNDS_RESERVATION_FAILED) {
                reason = PaymentConstants.FUNDS_RESERVATION_FAILED_MESSAGE;
                saveTransferFailedEvent(transferId, reason);
            }

            else if (eventType == EventType.CREDIT_FAILED) {
                reason = PaymentConstants.CREDIT_FAILED_MESSAGE;
                saveFundsReleaseRequestedEvent(transferId);
                saveTransferFailedEvent(transferId, reason);
                transferMetrics.recordCompensationTriggered(reason);
            }
            transferMetrics.recordFailed(reason);
        }

        else if (transferStatus == TransferStatus.COMPLETED) {
            saveTransferCompletedEvent(transferId);
            transferMetrics.recordCompleted();
            transferMetrics.recordDuration(transfer.getCreatedAt());
        }
    }

    private void saveCreditRequestedEvent(UUID transferId) {
        var event = TransferUtils.buildCreditRequestedEvent(transferId);
        try {
            outboxEventRepository.save(TransferUtils.buildOutboxEvent(event, EventType.CREDIT_REQUESTED.getTopicName()));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    private void saveTransferCompletedEvent(UUID transferId) {
        var event = TransferUtils.buildTransferCompletedEvent(transferId);
        try {
            outboxEventRepository.save(TransferUtils.buildOutboxEvent(event, EventType.TRANSFER_COMPLETED.getTopicName()));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    private void saveFundsReleaseRequestedEvent(UUID transferId) {
        var event = TransferUtils.buildFundsReleaseRequestedEvent(transferId);
        try {
            outboxEventRepository.save(TransferUtils.buildOutboxEvent(event, EventType.FUNDS_RELEASE_REQUESTED.getTopicName()));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    private void saveTransferFailedEvent(UUID transferId, String message) {
        var event = TransferUtils.buildTransferFailedEvent(transferId, message);
        try {
            outboxEventRepository.save(TransferUtils.buildOutboxEvent(event, EventType.TRANSFER_FAILED.getTopicName()));
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
