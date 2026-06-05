package com.agrilink.chat.repository;

import com.agrilink.chat.model.Message;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface MessageRepository extends ReactiveMongoRepository<Message, String> {

    @Query("{ $or: [ { senderId: ?0, receiverId: ?1 }, { senderId: ?1, receiverId: ?0 } ] }")
    Flux<Message> findConversation(String userId1, String userId2);

    @Query("{ $or: [ { senderId: ?0 }, { receiverId: ?0 } ] }")
    Flux<Message> findAllByUserId(String userId);
}
