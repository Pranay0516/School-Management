ALTER TABLE school_subscriptions
    ADD COLUMN feature_overrides_configured BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE school_subscription_feature_overrides (
    subscription_id BIGINT NOT NULL,
    feature_code VARCHAR(40) NOT NULL,
    CONSTRAINT pk_school_subscription_feature_overrides PRIMARY KEY (subscription_id, feature_code),
    CONSTRAINT fk_subscription_feature_overrides_subscription
        FOREIGN KEY (subscription_id) REFERENCES school_subscriptions (id)
);
