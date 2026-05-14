# ParkEase Backend Testing and SonarQube Guide

## Project Structure

ParkEase backend is an aggregate Maven build made of independent Spring Boot 3 services:

- `eureka-server`: service discovery
- `api-gateway`: Spring Cloud Gateway and JWT validation
- `auth-service`: user, JWT, OAuth2 and profile management
- `booking-service`: booking orchestration and events
- `parkinglot-service`: lot management and geo utilities
- `spot-service`: parking spot management
- `vehicle-service`: driver vehicle management
- `payment-service`: payment order, verification and refund flow
- `notification-service`: email, SMS and notification records
- `analytics-service`: reporting over booking and occupancy logs

## Run Tests

From `ParkEase-Backend`:

```powershell
.\vehicle-service\mvnw.cmd -f pom.xml test
```

The repository root is an aggregate Maven build. It intentionally reuses an existing service Maven wrapper, because there was no wrapper checked in at the backend root.

To run one service directly:

```powershell
cd vehicle-service
.\mvnw.cmd test
```

Run a single test class:

```powershell
.\vehicle-service\mvnw.cmd -f pom.xml -pl vehicle-service -Dtest=VehicleServiceImplTest test
```

## Generate JaCoCo Coverage

```powershell
.\vehicle-service\mvnw.cmd -f pom.xml clean verify
```

Open the HTML reports:

```text
<service>/target/site/jacoco/index.html
```

SonarQube reads the XML reports at:

```text
<service>/target/site/jacoco/jacoco.xml
```

## Start SonarQube Locally

1. Install Java 17.
2. Download SonarQube Community Build from `https://www.sonarsource.com/products/sonarqube/downloads/`.
3. Extract it, for example to `C:\sonarqube`.
4. Start it:

```powershell
C:\sonarqube\bin\windows-x86-64\StartSonar.bat
```

5. Open `http://localhost:9000`.
6. Sign in with `admin` / `admin` and set a new password.

## Generate a Sonar Token

1. In SonarQube, open your avatar menu.
2. Go to `My Account` > `Security`.
3. Enter a token name such as `parkease-local`.
4. Choose a project analysis token if prompted.
5. Copy the token immediately.

## Run Sonar Analysis

First create coverage:

```powershell
.\vehicle-service\mvnw.cmd -f pom.xml clean verify
```

Then run analysis:

```powershell
.\vehicle-service\mvnw.cmd -f pom.xml sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<YOUR_TOKEN>
```

Alternative with standalone scanner:

```powershell
sonar-scanner -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<YOUR_TOKEN>
```

## Check Reports

Open `http://localhost:9000/dashboard?id=parkease-backend`.

Review:

- Quality Gate
- Coverage
- Duplications
- Bugs
- Vulnerabilities
- Code Smells
- Security Hotspots

## Microservices Testing Practices

- Keep controller tests focused with `MockMvc` or `WebTestClient`; mock service dependencies.
- Keep service tests fast with Mockito and cover business branches, failures and side effects.
- Use `@DataJpaTest` with H2 for repository query coverage.
- Use Testcontainers for contract or integration tests that depend on MySQL-specific SQL behavior.
- Do not start Eureka, RabbitMQ, Razorpay or external services in unit tests; mock clients and publishers.
- Add one or two smoke `@SpringBootTest` tests per service with discovery disabled.
- Keep reusable sample data in test fixtures instead of duplicating object setup in each test.
- Treat gateway header filters and JWT utilities as security-critical and cover accepted, missing and invalid inputs.
