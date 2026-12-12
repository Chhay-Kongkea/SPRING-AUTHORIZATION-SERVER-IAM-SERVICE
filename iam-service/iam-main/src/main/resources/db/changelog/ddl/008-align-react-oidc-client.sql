-- Keep the persisted public SPA client aligned with the React OIDC configuration.
-- RegisteredClientSeeder only creates missing clients, so an older row can retain
-- a redirect URI that Spring Authorization Server correctly rejects.
UPDATE oauth2_registered_client
SET client_name = 'IAM React Application',
    client_authentication_methods = 'none',
    authorization_grant_types = 'authorization_code,refresh_token',
    redirect_uris = 'http://localhost:9000/oidc/callback',
    post_logout_redirect_uris = 'http://localhost:9000/login',
    scopes = 'openid,profile,email,phone,address'
WHERE client_id = 'iam-react';
