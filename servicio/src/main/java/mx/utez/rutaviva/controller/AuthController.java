package mx.utez.rutaviva.controller;

import jakarta.validation.Valid;
import mx.utez.rutaviva.dto.ApiResponse;
import mx.utez.rutaviva.dto.LoginRequest;
import mx.utez.rutaviva.dto.RegistroRequest;
import mx.utez.rutaviva.dto.SesionDto;
import mx.utez.rutaviva.dto.UsuarioDto;
import mx.utez.rutaviva.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UsuarioService usuarios;

    public AuthController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping("/login")
    public ApiResponse<SesionDto> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.ok(usuarios.login(req));
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SesionDto> registro(@Valid @RequestBody RegistroRequest req) {
        return ApiResponse.created(usuarios.registrar(req));
    }

    @GetMapping("/yo")
    public ApiResponse<UsuarioDto> yo(Authentication sesion) {
        return ApiResponse.ok(usuarios.ver(Long.valueOf(sesion.getName())));
    }
}
