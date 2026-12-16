#!/bin/sh
# Escribe la configuración del panel a partir de variables de entorno, sin recompilar.
set -e
cat > /usr/share/nginx/html/config.js <<CFG
window.MOVILIDAD_CONFIG = {
  apiUrl: '${API_URL:-http://localhost:8080}',
  estiloMapa: '${MAP_STYLE:-https://tiles.openfreemap.org/styles/liberty}',
};
CFG
exec nginx -g 'daemon off;'
