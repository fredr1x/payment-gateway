package pp.accountservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pp.accountservice.dto.AccountDto;
import pp.accountservice.dto.CreateAccountRequest;
import pp.accountservice.service.AccountService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/ids")
    public ResponseEntity<List<UUID>> getAllAccountIds() {
        return ResponseEntity.ok().body(accountService.findAllIds());
    }

    @GetMapping("/{userId}/all")
    public ResponseEntity<List<AccountDto>> findAllByUserId(@PathVariable UUID userId) {
        return ResponseEntity.ok(accountService.findAllByUserId(userId));
    }

    @PostMapping("/{userId}")
    public ResponseEntity<AccountDto> createAccount(@PathVariable UUID userId,
                                           @RequestBody CreateAccountRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.createAccount(userId, request.currency()));
    }
}
