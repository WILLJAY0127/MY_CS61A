package com.ailab.api;

import com.ailab.extract.InvalidModelOutputException;
import com.ailab.llm.LlmException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(WebExchangeBindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(WebExchangeBindException ex) {
        String detail = ex.getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return Map.of("code", "INVALID_ARGUMENT", "message", detail);
    }

    @ExceptionHandler(LlmException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public Map<String, Object> handleLlm(LlmException ex) {
        return Map.of("code", "LLM_ERROR", "message", ex.getMessage() == null ? "" : ex.getMessage());
    }

    /** 模型能调通，但输出不符合契约，属于「数据不可用」而不是「服务不可用」。 */
    @ExceptionHandler(InvalidModelOutputException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public Map<String, Object> handleInvalidOutput(InvalidModelOutputException ex) {
        return Map.of("code", "INVALID_MODEL_OUTPUT",
                "message", ex.getMessage() == null ? "" : ex.getMessage());
    }
}
