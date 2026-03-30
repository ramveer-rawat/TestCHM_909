# Spring Boot API Template

## Description
This repository serves as a template for building new API applications using **Spring Boot**. The purpose of this template is to provide a standardized, pre-configured starting point for upcoming projects, ensuring consistency across different services.

## Features & Included Components
This template comes pre-configured with several essential features:
- **Spring Boot Actuator**: Includes a custom health indicator accessible via the `actuator/health` endpoint.
- **Security**: Pre-configured Spring Security with OAuth2 Resource Server support.
- **LocalStack Integration**: For local AWS service emulation (e.g., Cognito).
- **Quality & Security Analysis**:
  - **SonarCloud**: Integrated for continuous code quality and security analysis.
  - **CheckStyle**: Enforces coding standards.
  - **SpotBugs**: Static analysis to find bugs in Java code, including security vulnerabilities via the `findsecbugs` plugin.
  - **JaCoCo**: Generates code coverage reports.

## SonarCloud Configuration
The repository is configured to use **SonarCloud** for comprehensive code analysis. It specifically covers:
- **CheckStyle**: Reports from `maven-checkstyle-plugin` are sent to SonarCloud.
- **SpotBugs**: Bug reports are integrated into the Sonar analysis.
- **Code Coverage**: JaCoCo XML reports are used by SonarCloud to track test coverage.

### Enabling SonarCloud Coverage
To enable SonarCloud coverage, you need to configure the following properties in your `pom.xml`:

1.  **Uncomment** the following properties in the `<properties>` section of the `pom.xml`:
    - `sonar.projectKey`: A unique identifier for your project in SonarCloud. (typically `ZenobeEnergy_<APPLICATION-NAME>`)
    - `sonar.organization`: The organization key in SonarCloud. (typically `zenobe`)
    - `sonar.host.url`: The URL for SonarCloud (typically `https://sonarcloud.io`).
    - `sonar.qualitygate.wait`: Whether to wait for the Quality Gate result before finishing the analysis. (typically set to `true`)

2.  **Update the `APPLICATION-NAME` value** in the `<sonar.projectKey>` property. Ensure this matches the project key that exists in SonarCloud.

Example configuration in `pom.xml`:
```xml
<sonar.projectKey>ZenobeEnergy_your-application-name</sonar.projectKey>
<sonar.organization>zenobe</sonar.organization>
<sonar.host.url>https://sonarcloud.io</sonar.host.url>
<sonar.qualitygate.wait>true</sonar.qualitygate.wait>
```

To run the full analysis and upload to SonarCloud:
```bash
mvn verify -Pcoverage sonar:sonar -Dsonar.token=<your-sonar-token>
```

## Getting Started

### Configuration & Profiles
The application uses **Spring Boot Profiles** to manage different configurations.

- **`local` (Default)**: Used for local development and testing. It targets **LocalStack**'s Cognito service.
  - Required Environment Variables (set by `start-services.sh`):
    - `COGNITO_AUTHORITY`: Points to the local Cognito endpoint.
- **`live`**: Intended for production or live environments using AWS Cognito.
  - Required Environment Variables:
    - `COGNITO_USER_POOL_ID`: The ID of your AWS Cognito User Pool.
    - `COGNITO_AUTHORITY` (Optional): Overrides the default `https://cognito-idp.region.amazonaws.com/${COGNITO_USER_POOL_ID}` if provided.

### Starting the Application
The application and its dependencies (like LocalStack) can be started using the provided script.
The script defaults to the `local` profile.
**Note**: Ensure you have a `.env` file with `LOCALSTACK_AUTH_TOKEN` if required.

#### AWS Resource Initialization (`init-aws.sh`)
When LocalStack starts, it automatically initializes the necessary AWS resources using the `init-aws.sh` script. This script is mounted to `/etc/localstack/init/ready.d/` in the Docker container and performs the following:
- Creates a Cognito User Pool named `m2m-pool`.
- Configures a Resource Server with identifier `https://my-api.local` and scopes `read`/`write`.
- Creates a User Pool Client for machine-to-machine (M2M) communication.

These resources are essential for the `local` profile to function correctly with OAuth2.

```bash
./start-services.sh
```
This script will:
1. Spin up the required Docker containers (LocalStack).
2. Wait for LocalStack to be fully initialized.
3. Build the application using Maven.
4. Start the Spring Boot application using the `local` profile.

To run the application with the `live` profile manually:
```bash
export COGNITO_USER_POOL_ID=your-pool-id
mvn spring-boot:run -Dspring-boot.run.profiles=live
```

### Stopping the Application
To stop all running services and clean up containers:

```bash
./stop.services.sh
```

## Useful Maven Commands
Here are some common Maven commands used in this project:

- `mvn clean install`: Standard build and install.
- `mvn test`: Run unit tests.
- `mvn verify -Pcoverage`: Run tests and generate JaCoCo coverage and SpotBugs reports.
- `mvn checkstyle:checkstyle`: Run CheckStyle analysis.
- `mvn spring-boot:run`: Run the application directly via Maven (ensure dependencies are running).
