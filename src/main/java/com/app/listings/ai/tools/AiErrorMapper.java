package com.app.listings.ai.tools;

import com.app.listings.domain.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;

public class AiErrorMapper {

    public static RuntimeException map(RuntimeException e) {
        if (e instanceof ResourceNotFoundException) {
            return new RuntimeException("404 " + e.getMessage());
        }
        if (e instanceof AccessDeniedException) {
            return new RuntimeException("403 " + e.getMessage());
        }
        return e;
    }
}
