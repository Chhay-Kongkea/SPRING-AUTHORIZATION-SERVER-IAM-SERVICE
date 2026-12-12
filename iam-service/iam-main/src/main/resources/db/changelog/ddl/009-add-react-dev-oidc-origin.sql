-- The Vite dev server has a different origin from the backend. Register it so
-- the PKCE transaction remains on the same browser origin through the callback.
UPDATE oauth2_registered_client
SET redirect_uris = CASE
        WHEN redirect_uris LIKE '%http://localhost:5173/oidc/callback%'
            THEN redirect_uris
        ELSE redirect_uris || ',http://localhost:5173/oidc/callback'
    END,
    post_logout_redirect_uris = CASE
        WHEN post_logout_redirect_uris LIKE '%http://localhost:5173/login%'
            THEN post_logout_redirect_uris
        ELSE COALESCE(post_logout_redirect_uris || ',', '') || 'http://localhost:5173/login'
    END
WHERE client_id = 'iam-react';
