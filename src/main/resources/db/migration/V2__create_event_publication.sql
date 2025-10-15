-- Table required by Spring Modulith for event publication tracking
CREATE TABLE IF NOT EXISTS event_publication
(
    id
    UUID
    PRIMARY
    KEY
    DEFAULT
    gen_random_uuid
(
),
    listener_id VARCHAR
(
    512
) NOT NULL,
    event_type VARCHAR
(
    512
) NOT NULL,
    serialized_event TEXT NOT NULL,
    publication_date TIMESTAMPTZ NOT NULL,
    completion_date TIMESTAMPTZ,
    CONSTRAINT event_publication_listener_event_type_serialized_event_key UNIQUE
(
    listener_id,
    event_type,
    serialized_event
)
    );

-- Index to improve query performance
CREATE INDEX IF NOT EXISTS event_publication_date_idx ON event_publication (publication_date);
