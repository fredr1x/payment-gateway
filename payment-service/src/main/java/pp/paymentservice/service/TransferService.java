package pp.paymentservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pp.paymentservice.dto.TransferRequest;
import pp.paymentservice.dto.TransferResponse;
import pp.paymentservice.mapper.TransferMapper;
import pp.paymentservice.repository.OutboxEventRepository;
import pp.paymentservice.repository.TransferRepository;
import pp.paymentservice.utils.TransferUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class TransferService {

    private final TransferRepository transferRepository;
    private final OutboxEventRepository outboxEventRepository;

    private final TransferMapper transferMapper;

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
            var outboxEvent = TransferUtils.buildOutboxEvent(transferInitiatedEvent);
            outboxEventRepository.save(outboxEvent);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to convert event into JSON format", e);
        }

        return transferMapper.toTransferResponse(saved);
    }
}
