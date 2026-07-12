package com.itinerarybuilder.chat;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {
    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    List<ChatConversation> findAllByOrderByLastMessageAtDesc();

    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    List<ChatConversation> findByAgentIdOrderByLastMessageAtDesc(Long agentId);

    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    Optional<ChatConversation> findFirstByAgentIdOrderByLastMessageAtDesc(Long agentId);

    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    @Query("select c from ChatConversation c where c.id = :id")
    Optional<ChatConversation> findWithParticipantsById(@Param("id") Long id);

    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    @Query("""
            select distinct c
            from ChatConversation c
            left join ChatMessage m on m.conversation = c
            where lower(c.subject) like :query
               or lower(c.agent.fullName) like :query
               or lower(c.agent.email) like :query
               or lower(m.body) like :query
            order by c.lastMessageAt desc
            """)
    List<ChatConversation> searchAll(@Param("query") String query);

    @EntityGraph(attributePaths = {"agent", "assignedAdmin"})
    @Query("""
            select distinct c
            from ChatConversation c
            left join ChatMessage m on m.conversation = c
            where c.agent.id = :agentId
              and (
                lower(c.subject) like :query
                or lower(c.agent.fullName) like :query
                or lower(c.agent.email) like :query
                or lower(m.body) like :query
              )
            order by c.lastMessageAt desc
            """)
    List<ChatConversation> searchByAgent(@Param("agentId") Long agentId, @Param("query") String query);
}

interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    @EntityGraph(attributePaths = {"sender"})
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    @EntityGraph(attributePaths = {"sender"})
    Optional<ChatMessage> findTopByConversationIdOrderByCreatedAtDesc(Long conversationId);

    long countByConversationIdAndSenderIdNotAndReadAtIsNull(Long conversationId, Long senderId);

    @EntityGraph(attributePaths = {"conversation", "conversation.agent", "conversation.assignedAdmin", "sender"})
    @Query("select m from ChatMessage m where m.id = :id")
    Optional<ChatMessage> findWithConversationById(@Param("id") Long id);
}
