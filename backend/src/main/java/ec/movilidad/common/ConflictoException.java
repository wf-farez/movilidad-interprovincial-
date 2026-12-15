package ec.movilidad.common;

/** Regla de negocio violada: asiento ocupado, viaje cancelado, etc. */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
