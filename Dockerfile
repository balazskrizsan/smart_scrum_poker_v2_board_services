FROM ubuntu:jammy

COPY target/board_services /board_services

CMD ["/board_services"]
