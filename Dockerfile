FROM ubuntu:jammy

COPY app-module/target/app-module /board_services

CMD ["/board_services"]
