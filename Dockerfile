FROM eclipse-temurin:17-jre
 
WORKDIR /app
 
COPY target/*.jar app.jar
 
EXPOSE 8082
 
ENTRYPOINT ["java", \
  "-XX:StartFlightRecording=name=production,settings=default,disk=true,maxage=6h,maxsize=256m", \
  "-jar", "app.jar"]