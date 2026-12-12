CREATE TABLE user_oauth_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,
    provider VARCHAR(50) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_user_oauth_accounts_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_oauth_provider_subject
        UNIQUE (provider, provider_subject),

    CONSTRAINT uq_user_oauth_provider
        UNIQUE (user_id, provider)
);

CREATE INDEX idx_user_oauth_accounts_user_id
    ON user_oauth_accounts(user_id);
