FROM node:24-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM nginxinc/nginx-unprivileged:1.29-alpine
# nginx replaces these two variables, and nothing else, when the container starts
ENV TRUSTED_PROXY=127.0.0.1/32 API_UPSTREAM=api:8081 NGINX_ENVSUBST_FILTER="TRUSTED_PROXY|API_UPSTREAM"
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 8080
