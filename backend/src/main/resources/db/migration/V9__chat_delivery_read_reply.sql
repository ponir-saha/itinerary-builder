ALTER TABLE chat_messages
    ADD COLUMN delivered_at TIMESTAMPTZ,
    ADD COLUMN read_at TIMESTAMPTZ,
    ADD COLUMN reply_to_message_id BIGINT REFERENCES chat_messages(id) ON DELETE SET NULL;

UPDATE chat_messages
SET delivered_at = created_at
WHERE delivered_at IS NULL;

CREATE INDEX idx_chat_messages_unread
    ON chat_messages(conversation_id, sender_user_id, read_at)
    WHERE read_at IS NULL;
