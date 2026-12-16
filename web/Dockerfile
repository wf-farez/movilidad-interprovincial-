# Compilación del panel
FROM node:22-alpine AS build
WORKDIR /src
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build

# Servido con nginx; API_URL y MAP_STYLE se leen al arrancar el contenedor
FROM nginx:1.29-alpine
COPY --from=build /src/dist/web/browser /usr/share/nginx/html
COPY docker-nginx.conf /etc/nginx/conf.d/default.conf
COPY docker-entrypoint.sh /docker-entrypoint-movilidad.sh
# Quita CRLF por si el repositorio se clonó en Windows.
RUN sed -i 's/\r$//' /docker-entrypoint-movilidad.sh && chmod +x /docker-entrypoint-movilidad.sh
ENV API_URL=http://localhost:8080
EXPOSE 80
ENTRYPOINT ["/docker-entrypoint-movilidad.sh"]
