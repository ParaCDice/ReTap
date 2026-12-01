package edu.neumont.rawmilkclub;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class MongoConnectionTests {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void mongoConnectionWorks() {

        Document result = mongoTemplate
                .getDb()
                .runCommand(new Document("ping", 1));

        assertEquals(1.0, result.getDouble("ok"));
    }
}
