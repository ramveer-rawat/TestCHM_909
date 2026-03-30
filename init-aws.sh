#!/bin/bash

USER_POOL_ID=$(awslocal cognito-idp create-user-pool \
  --pool-name m2m-pool \
  --query UserPool.Id \
  --output text
)

awslocal configure set cli_follow_urlparam false

awslocal cognito-idp create-resource-server \
  --user-pool-id $USER_POOL_ID \
  --identifier "https://my-api.local" \
  --name "My Local API" \
  --scopes ScopeName=read,ScopeDescription="Read access" \
      ScopeName=write,ScopeDescription="Write access";

awslocal cognito-idp create-user-pool-client \
  --user-pool-id $USER_POOL_ID \
  --client-name m2m-client \
  --generate-secret \
  --allowed-o-auth-flows client_credentials \
  --allowed-o-auth-scopes "https://my-api.local/read" "https://my-api.local/write" \
  --allowed-o-auth-flows-user-pool-client;
