package ec.movilidad.auth;

import ec.movilidad.config.AppProperties;
import ec.movilidad.usuarios.Usuario;
import org.springframework.security.oauth2.jose.jws.JwsAlgorithms;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final AppProperties props;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public String emitir(Usuario u) {
        Instant ahora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(props.jwt().emisor())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(props.jwt().duracion()))
                .subject(String.valueOf(u.getId()))
                .claim("rol", u.getRol().name())
                .claim("nombre", u.getNombre());
        if (u.getCooperativa() != null) {
            claims.claim("coop", u.getCooperativa().getId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
