package com.swarmresearch;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class Neo4jConnectionTest {

    @Test
    public void testNeo4jConnection() {
        Driver driver = GraphDatabase.driver(
            "neo4j://localhost:7687",
            AuthTokens.basic("neo4j", "password")
        );

        try (Session session = driver.session()) {
            Result result = session.run("RETURN 'Connection successful' as message");
            assertTrue(result.hasNext());
            System.out.println(result.next().get("message").asString());
        } finally {
            driver.close();
        }
    }
}
