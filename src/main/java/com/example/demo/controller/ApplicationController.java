package com.example.demo.controller;

import com.example.demo.dto.ApplicationRequest;
import com.example.demo.dto.ApplicationResponse;
import com.example.demo.dto.ErrorResponse;
import com.example.demo.entity.UserAccount;
import com.example.demo.service.AccountService;
import com.example.demo.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Tag(name = "Applications")
public class ApplicationController {

    private final ApplicationService applicationService;
    private final AccountService accountService;

    @PostMapping
    @Operation(summary = "Submit a credit card application")
    @ApiResponse(responseCode = "201", description = "Processed: approved or rejected",
            content = @Content(schema = @Schema(implementation = ApplicationResponse.class)))
    @ApiResponse(responseCode = "400", description = "Invalid input",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Approved application already exists",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<ApplicationResponse> apply(
            @Valid @RequestBody ApplicationRequest request,
            @CookieValue(name = "cardline_session", required = false) String token) {
        if (token != null && !token.isBlank()) {
            UserAccount account = accountService.requireAccount(token);
            if (!account.getEmail().equalsIgnoreCase(request.email().trim())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Applications must use the email address linked to your account.");
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.apply(request));
    }
}