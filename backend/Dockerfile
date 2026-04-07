

FROM eclipse-temurin:25-jdk AS build


WORKDIR /app

# Accept required OAuth and Recaptcha build arguments
ARG GOOGLE_CLIENT_ID
ARG GOOGLE_CLIENT_SECRET
ARG GOOGLE_REDIRECT_URI
ARG RECAPTCHA_V3_SECRET
ARG RECAPTCHA_V2_SECRET

# Accept only required OAuth and Recaptcha build arguments
ARG GOOGLE_REDIRECT_URI
ARG RECAPTCHA_SECRET_KEY

# Install Maven in the build image so builds work even if `maven:` tags are unavailable
RUN apt-get update && apt-get install -y maven && rm -rf /var/lib/apt/lists/*

# Copy pom and download dependencies
COPY pom.xml .
RUN mvn -B dependency:go-offline || true

# Copy source code
COPY src src

# Build the application
RUN mvn -B package -DskipTests



# Runtime stage
FROM eclipse-temurin:25-jre-alpine


WORKDIR /app

# Accept required OAuth and Recaptcha build arguments
ARG GOOGLE_CLIENT_ID
ARG GOOGLE_CLIENT_SECRET
ARG GOOGLE_REDIRECT_URI
ARG RECAPTCHA_V3_SECRET
ARG RECAPTCHA_V2_SECRET

# Set required environment variables (if passed at build time)
ENV GOOGLE_CLIENT_ID=$GOOGLE_CLIENT_ID
ENV GOOGLE_CLIENT_SECRET=$GOOGLE_CLIENT_SECRET
ENV GOOGLE_REDIRECT_URI=$GOOGLE_REDIRECT_URI
ENV RECAPTCHA_V3_SECRET=$RECAPTCHA_V3_SECRET
ENV RECAPTCHA_V2_SECRET=$RECAPTCHA_V2_SECRET

# Accept only required OAuth and Recaptcha build arguments
ARG GOOGLE_REDIRECT_URI
ARG RECAPTCHA_SECRET_KEY

# Set only required environment variables (if passed at build time)
ENV GOOGLE_REDIRECT_URI=$GOOGLE_REDIRECT_URI
ENV RECAPTCHA_SECRET_KEY=$RECAPTCHA_SECRET_KEY

# Copy the built jar
COPY --from=build /app/target/*.jar app.jar

# Create writable upload directories. `/app/uploads` supports `.env` overrides
# and `/app/backend/uploads` supports compose defaults.
RUN mkdir -p /app/backend/uploads /app/uploads && \
    chmod 777 /app/backend/uploads /app/uploads

USER root

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
