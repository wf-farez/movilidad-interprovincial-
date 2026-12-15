package ec.movilidad.auth;

import ec.movilidad.usuarios.Rol;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Datos del usuario autenticado, leídos del JWT sin ir a la base de datos. */
public record UsuarioActual(Long id, Rol rol, Long cooperativaId) {

    public static UsuarioActual get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("No autenticado");
        }
        Number coop = jwt.getClaim("coop");
        return new UsuarioActual(Long.valueOf(jwt.getSubject()), Rol.valueOf(jwt.getClaimAsString("rol")),
                coop == null ? null : coop.longValue());
    }

    public boolean esSuperadmin() {
        return rol == Rol.SUPERADMIN;
    }

    /** Un admin de cooperativa solo puede tocar datos de su propia cooperativa. */
    public void exigirCooperativa(Long cooperativaId) {
        if (!esSuperadmin() && !cooperativaId.equals(this.cooperativaId)) {
            throw new AccessDeniedException("Recurso de otra cooperativa");
        }
    }
}
