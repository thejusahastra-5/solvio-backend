package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.solvio.dto.QuotationRequest;
import com.solvio.dto.QuotationResponse;
import com.solvio.service.QuotationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/quotations")
@Validated
public class QuotationController {

    private final QuotationService quotationService;

    public QuotationController(
            QuotationService quotationService) {
        this.quotationService = quotationService;
    }

    // Provider submits a quotation
    @PostMapping
    public ResponseEntity<QuotationResponse> createQuotation(
            @Valid @RequestBody QuotationRequest request,
            Authentication authentication) {

        QuotationResponse quotation =
                quotationService.createQuotation(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quotation);
    }

    // Customer views quotations for own service request
    @GetMapping("/request/{requestId}")
    public ResponseEntity<List<QuotationResponse>> getQuotationsByRequest(
            @PathVariable Long requestId,
            Authentication authentication) {

        List<QuotationResponse> quotations =
                quotationService.getQuotationsByRequest(
                        requestId,
                        authentication.getName()
                );

        return ResponseEntity.ok(quotations);
    }

    // Customer views all quotations received across their requests
    @GetMapping("/received")
    public ResponseEntity<List<QuotationResponse>> getReceivedQuotations(
            Authentication authentication) {

        return ResponseEntity.ok(
                quotationService.getReceivedQuotations(
                        authentication.getName()
                )
        );
    }

    // Provider views own quotations
    @GetMapping("/my")
    public ResponseEntity<List<QuotationResponse>> getMyQuotations(
            Authentication authentication) {

        List<QuotationResponse> quotations =
                quotationService.getMyQuotations(
                        authentication.getName()
                );

        return ResponseEntity.ok(quotations);
    }

    // Customer rejects a pending quotation
    @PatchMapping("/{quotationId}/reject")
    public ResponseEntity<QuotationResponse> rejectQuotation(
            @PathVariable Long quotationId,
            Authentication authentication) {

        return ResponseEntity.ok(
                quotationService.rejectQuotation(quotationId, authentication.getName())
        );
    }
}
