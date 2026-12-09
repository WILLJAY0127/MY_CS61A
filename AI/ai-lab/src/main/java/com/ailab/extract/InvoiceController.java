package com.ailab.extract;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/ai/extract")
public class InvoiceController {

    private final InvoiceExtractor extractor;

    public InvoiceController(InvoiceExtractor extractor) {
        this.extractor = extractor;
    }

    @PostMapping("/invoice")
    public Mono<InvoiceFields> invoice(@Valid @RequestBody InvoiceRequest request) {
        return extractor.extract(request.text());
    }
}
