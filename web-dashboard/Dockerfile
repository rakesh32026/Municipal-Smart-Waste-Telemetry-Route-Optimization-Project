FROM nginx:1.27-alpine
COPY web-dashboard/nginx.conf /etc/nginx/conf.d/default.conf
COPY web-dashboard/*.html /usr/share/nginx/html/
COPY web-dashboard/*.css /usr/share/nginx/html/
COPY web-dashboard/*.js /usr/share/nginx/html/
EXPOSE 80
