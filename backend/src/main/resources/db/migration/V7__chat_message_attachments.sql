ALTER TABLE chat_messages
    ADD COLUMN attachment_file_name VARCHAR(260),
    ADD COLUMN attachment_content_type VARCHAR(160),
    ADD COLUMN attachment_size BIGINT,
    ADD COLUMN attachment_data BYTEA;

CREATE INDEX idx_chat_messages_attachment ON chat_messages(attachment_file_name)
WHERE attachment_file_name IS NOT NULL;
