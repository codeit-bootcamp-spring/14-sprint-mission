FROM nginx:1.27-alpine

# Nginx 설정
COPY nginx/nginx.conf /etc/nginx/conf.d/default.conf

# 프론트 정적 파일을 Nginx가 직접 서빙
COPY src/main/resources/static /usr/share/nginx/html

EXPOSE 3000