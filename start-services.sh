#!/bin/bash

if [ -f .env ]; then
  token=$(grep -m1 '^LOCALSTACK_AUTH_TOKEN=' .env | cut -d= -f2-)
  [ -n "$token" ] && export LOCALSTACK_AUTH_TOKEN="$token"
fi

if [ -z "${LOCALSTACK_AUTH_TOKEN:-}" ]; then
    echo "Error: LOCALSTACK_AUTH_TOKEN is undefined or empty."
    exit 1
fi

docker compose up -d --build

while ! curl -s localhost:4566/_localstack/init/ready | jq -e '.completed == true' > /dev/null; do
    echo "Waiting for LocalStack to be ready..."
    sleep 3
done
echo "LocalStack is ready!"

USER_POOL=$(awslocal cognito-idp list-user-pools --max-results 1 --query 'UserPools[0].Id' --output text);
export COGNITO_AUTHORITY=http://localhost.localstack.cloud:4566/${USER_POOL}

mvn clean package -DskipTests
java -jar target/spring-boot-api-template-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
