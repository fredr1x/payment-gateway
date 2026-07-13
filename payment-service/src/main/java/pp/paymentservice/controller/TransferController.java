package pp.paymentservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pp.paymentservice.dto.TransferRequest;
import pp.paymentservice.dto.TransferResponse;
import pp.paymentservice.service.TransferService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transferService;

    @GetMapping("/{id}")
    public ResponseEntity<TransferResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok().body(transferService.findById(id));
    }

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(@RequestBody TransferRequest request) {
        return ResponseEntity.accepted().body(transferService.initiateTransfer(request));
    }
}
