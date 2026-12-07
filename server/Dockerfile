FROM eclipse-temurin:17-jre-jammy
WORKDIR /opt/aircraftwar
COPY server/build/install/aircraftwar-server/ ./
RUN mkdir /data && chown 10001:10001 /data
ENV AIRCRAFTWAR_DB=/data/ranks.sqlite
USER 10001:10001
EXPOSE 8888 8080
ENTRYPOINT ["./bin/aircraftwar-server"]
