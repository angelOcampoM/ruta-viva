# Dockerfile de ayuda del Notion de la materia:
# "(NUEVO) Dockerfile para un proyecto de React JS con NPM"

# =========================
# Etapa 1: Build
# =========================
FROM node:24.22.1-alpine AS build

WORKDIR /app

COPY package*.json ./

RUN npm ci

COPY . .

# Vienen del .env por docker-compose: Vite las deja fijas al compilar
ARG VITE_BASE
ARG VITE_API_URL
ARG VITE_AMBIENTE

RUN npm run build


# =========================
# Etapa 2: Runtime
# =========================
FROM nginx:alpine AS runtime

COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
