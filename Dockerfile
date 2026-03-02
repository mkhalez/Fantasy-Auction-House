FROM openjdk:26-ea-21-jdk-slim-trixie


WORKDIR /app

COPY target/FantasyAuctionHouse-1.0-SNAPSHOT-jar-with-dependencies.jar .

RUN ls -la /app

CMD [ "java", "-jar", "FantasyAuctionHouse-1.0-SNAPSHOT-jar-with-dependencies.jar"]

