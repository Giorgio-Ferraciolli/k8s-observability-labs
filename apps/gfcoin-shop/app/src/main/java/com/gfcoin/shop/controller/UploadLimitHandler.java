package com.gfcoin.shop.controller;

import com.gfcoin.shop.dto.ApiDtos.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Trata uploads acima do limite do servlet (20 MB; o limite de 5 MB por foto é validado no StorageService). Essa exceção acontece antes de o controller
 * ser escolhido, por isso fica num advice global que decide entre JSON (API) e redirect (web).
 */
@ControllerAdvice
public class UploadLimitHandler {

    private static final String MSG = "O arquivo enviado é grande demais (máximo de 5 MB por foto).";

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object tooLarge(HttpServletRequest request) {
        if (request.getRequestURI().startsWith("/api/")) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(new ErrorResponse(413, MSG));
        }
        RequestContextUtils.getOutputFlashMap(request).put("error", MSG);
        return new ModelAndView("redirect:/products/new");
    }
}
