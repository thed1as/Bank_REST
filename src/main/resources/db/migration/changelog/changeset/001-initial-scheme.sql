CREATE TABLE users
(
    id uuid NOT NULL PRIMARY KEY DEFAULT gen_random_uuid(),
    email varchar(255) NOT NULL UNIQUE,
    username varchar(255) NOT NULL,
    password varchar(255) NOT NULL,
    role varchar(255) NOT NULL,
    created_at timestamp,

    CONSTRAINT users_role_check
        CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE card(
    id uuid NOT NULL PRIMARY KEY DEFAULT gen_random_uuid(),
    userid uuid NOT NULL,
    enc_number VARCHAR NOT NULL unique,
    last_four VARCHAR(4) NOT NULL,
    exp_date DATE,
    status VARCHAR(255) NOT NULL,
    balance NUMERIC(19,2) NOT NULL,
    version BIGINT,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,

        CONSTRAINT card_status_check
                 CHECK (status IN ('ACTIVE', 'BLOCKED', 'EXPIRED')),
    CONSTRAINT fk_card_user
                 FOREIGN KEY (userid) REFERENCES users(id)
);

CREATE TABLE refresh_tokens(
    id UUID NOT NULL PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE,
    token VARCHAR(512) NOT NULL,
    expiry_date TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_refresh_token_user
                           FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_token_token ON refresh_tokens(token);
CREATE INDEX idx_card_user_id ON card(userid);
CREATE INDEX idx_users_email ON users(email);