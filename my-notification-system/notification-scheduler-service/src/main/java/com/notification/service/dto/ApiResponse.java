package com.notification.service.dto;

/**
 * Consistent envelope for every controller response, so API consumers always
 * see the same {@code message}/{@code data} shape regardless of endpoint.
 */
public class ApiResponse<T> {

    private String message;
    private T data;

    public ApiResponse() {
    }

    private ApiResponse(String message, T data) {
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResponse<T> of(String message, T data) {
        return new ApiResponse<>(message, data);
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
