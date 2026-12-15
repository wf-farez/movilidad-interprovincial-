package ec.movilidad.auth;

import ec.movilidad.common.ConflictoException;
import ec.movilidad.common.NoEncontradoException;
import ec.movilidad.usuarios.Rol;
import ec.movilidad.usuarios.Usuario;
import ec.movilidad.usuarios.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder encoder, TokenService tokens) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public record RegistroRequest(@NotBlank @Email String email,
                                  @NotBlank @Size(min = 8, max = 72) String password,
                                  @NotBlank @Size(max = 120) String nombre,
                                  @Size(max = 20) String telefono) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record PerfilDto(Long id, String email, String nombre, String telefono, Rol rol,
                            Long cooperativaId, String cooperativa) {
        static PerfilDto de(Usuario u) {
            return new PerfilDto(u.getId(), u.getEmail(), u.getNombre(), u.getTelefono(), u.getRol(),
                    u.getCooperativa() == null ? null : u.getCooperativa().getId(),
                    u.getCooperativa() == null ? null : u.getCooperativa().getNombre());
        }
    }

    public record SesionDto(String token, PerfilDto usuario) {
    }

    /** Registro abierto solo para pasajeros; el personal lo crea un administrador. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SesionDto registro(@Valid @RequestBody RegistroRequest req) {
        if (usuarios.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictoException("Ya existe una cuenta con ese correo");
        }
        Usuario u = new Usuario(req.email(), encoder.encode(req.password()), req.nombre(), Rol.PASAJERO, null);
        u.setTelefono(req.telefono());
        usuarios.save(u);
        return new SesionDto(tokens.emitir(u), PerfilDto.de(u));
    }

    @PostMapping("/login")
    @Transactional(readOnly = true)
    public SesionDto login(@Valid @RequestBody LoginRequest req) {
        Usuario u = usuarios.findByEmailIgnoreCase(req.email().trim())
                .filter(Usuario::isActivo)
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciales"));
        return new SesionDto(tokens.emitir(u), PerfilDto.de(u));
    }

    @GetMapping("/yo")
    @Transactional(readOnly = true)
    public PerfilDto yo() {
        Long id = UsuarioActual.get().id();
        return PerfilDto.de(usuarios.findById(id).orElseThrow(() -> new NoEncontradoException("Usuario", id)));
    }
}
