package mx.utez.rutaviva.dto;

/** Mismo formato de respuesta que PMNG: data, message, status. */
public record ApiResponse<T>(T data, String message, int status) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(data, "OK", 200);
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(data, "Creado", 201);
    }

    public static <T> ApiResponse<T> error(String message, int status) {
        return new ApiResponse<>(null, message, status);
    }
}
