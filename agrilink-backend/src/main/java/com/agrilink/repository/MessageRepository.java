package com.agrilink.repository;

import com.agrilink.model.Message;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import reactor.core.publisher.Flux;

public interface MessageRepository extends ReactiveMongoRepository<Message, String> {

    @Query("{ $or: [ { senderId: ?0, receiverId: ?1 }, { senderId: ?1, receiverId: ?0 } ] }")
    Flux<Message> findConversation(String userId1, String userId2);

    Flux<Message> findByReceiverIdAndReadFalse(String receiverId);

    /** All messages where the user is sender or receiver, sorted newest first */
    @Query("{ $or: [ { senderId: ?0 }, { receiverId: ?0 } ] }")
    Flux<Message> findAllByUserId(String userId);
}
