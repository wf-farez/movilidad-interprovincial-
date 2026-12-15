package ec.movilidad.common;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

import java.util.Arrays;
import java.util.List;

/** Utilidades de geometría. JTS usa (x = longitud, y = latitud), igual que GeoJSON. */
public final class Geo {

    public static final int WGS84 = 4326;
    private static final GeometryFactory FACTORY = new GeometryFactory(new PrecisionModel(), WGS84);

    private Geo() {
    }

    public static Point punto(double lat, double lon) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Coordenadas fuera de rango");
        }
        return FACTORY.createPoint(new Coordinate(lon, lat));
    }

    public static LineString linea(List<double[]> latLons) {
        Coordinate[] coords = latLons.stream().map(p -> new Coordinate(p[1], p[0])).toArray(Coordinate[]::new);
        return FACTORY.createLineString(coords);
    }

    /** Coordenadas de una línea como pares [lat, lon], cómodos para MapLibre y flutter_map. */
    public static List<double[]> latLons(LineString linea) {
        if (linea == null) {
            return List.of();
        }
        return Arrays.stream(linea.getCoordinates()).map(c -> new double[]{c.y, c.x}).toList();
    }

    public record LatLon(double lat, double lon) {
        public static LatLon de(Point p) {
            return p == null ? null : new LatLon(p.getY(), p.getX());
        }
    }
}
