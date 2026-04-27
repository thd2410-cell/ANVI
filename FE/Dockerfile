FROM node:24-alpine AS builder
WORKDIR /app

COPY FE/package.json FE/package-lock.json ./
RUN npm ci

COPY FE/ ./
RUN npm run build

FROM nginx:1.27-alpine
WORKDIR /usr/share/nginx/html

COPY INFRA/nginx/fe/default.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80