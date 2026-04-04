# PHASE 1: PROJECT BOOTSTRAP & DEPENDENCY SETUP

**Objective**: Initialize Maven project, declare dependencies, configure Spring Boot, set up local Neo4j  
**Estimated Time**: 3–5 days  
**Blocks**: All subsequent phases  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Initialize Maven project structure
  - [ ] Create `pom.xml` with Java 21, Spring Boot 3.3, Spring WebFlux 6.1
  - [ ] Declare core dependencies
  - [ ] Add testing dependencies
  - [ ] Configure build plugins

- [ ] Create folder structure
  - [ ] `src/main/java/com/swarmresearch/`
  - [ ] `src/main/resources/`
  - [ ] `src/main/resources/prompts/` (for agent system prompts)
  - [ ] `src/main/resources/static/` (for UI files)
  - [ ] `src/test/java/com/swarmresearch/`

- [ ] Configure Spring Boot
  - [ ] `application.yml` with server, Neo4j, logging config
  - [ ] `SwarmApplication.java` entry point
  - [ ] Spring Boot auto-configuration verified

- [ ] Set up local Neo4j
  - [ ] Download or Docker: Neo4j Community 5.x
  - [ ] Initialize empty graph
  - [ ] Verify connectivity from Java

- [ ] Git setup
  - [ ] `.gitignore` (Maven, IDE, OS files)
  - [ ] Initial commit

---

## 📋 DETAILED STEPS

### **Step 1: Create Maven Project Structure**

**Option A: CLI (Quick)**
```bash
mvn archetype:generate \
  -DgroupId=com.swarmresearch \
  -DartifactId=swarm-research \
  -DarchetypeArtifactId=maven-archetype-quickstart \
  -DinteractiveMode=false

cd swarm-research
```

**Option B: Manual (Fine-grained control)**
```
swarm-research/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/com/swarmresearch/
│   │   │   └── SwarmApplication.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── prompts/
│   │       │   ├── prospector-academic.txt
│   │       │   ├── prospector-social.txt
│   │       │   ├── prospector-technical.txt
│   │       │   └── skeptic-logical.txt
│   │       ├── static/
│   │       │   ├── index.html
│   │       │   ├── styles.css
│   │       │   └── app.js
│   │       └── neo4j-schema.cypher
│   └── test/
│       └── java/com/swarmresearch/
└── .gitignore
```

### **Step 2: Configure pom.xml**

**Template** (copy and customize):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.swarmresearch</groupId>
    <artifactId>swarm-research</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <name>Swarm-of-Swarms Research Engine</name>
    <description>Deep research workflow using LangGraph4j, Neo4j, Spring WebFlux, Virtual Threads</description>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.0</version>
        <relativePath/>
    </parent>

    <properties>
        <java.version>21</java.version>
        <maven.compiler.source>21</maven.compiler.source>
        <maven.compiler.target>21</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        
        <!-- Dependency versions -->
        <langraph4j.version>0.2.0</langraph4j.version>
        <neo4j-driver.version>5.24.0</neo4j-driver.version>
        <spring-boot.version>3.3.0</spring-boot.version>
    </properties>

    <dependencies>
        <!-- Spring Boot -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>

        <!-- LangGraph4j (LangChain for Java) -->
        <dependency>
            <groupId>dev.langchain4j</groupId>
            <artifactId>langraph4j</artifactId>
            <version>${langraph4j.version}</version>
        </dependency>

        <dependency>
            <groupId>dev.langchain4j</groupId>
            <artifactId>langchain4j-open-ai</artifactId>
            <version>0.28.0</version>
        </dependency>

        <!-- Neo4j Driver -->
        <dependency>
            <groupId>org.neo4j.driver</groupId>
            <artifactId>neo4j-java-driver</artifactId>
            <version>${neo4j-driver.version}</version>
        </dependency>

        <!-- Web scraping (for Google Search via jsoup) -->
        <dependency>
            <groupId>org.jsoup</groupId>
            <artifactId>jsoup</artifactId>
            <version>1.17.2</version>
        </dependency>

        <!-- Lombok (optional, for @Data, @Slf4j) -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>

        <dependency>
            <groupId>io.projectreactor</groupId>
            <artifactId>reactor-test</artifactId>
            <scope>test</scope>
        </dependency>

        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>testcontainers</artifactId>
            <version>1.19.7</version>
            <scope>test</scope>
        </dependency>

        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>neo4j</artifactId>
            <version>1.19.7</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <!-- Spring Boot Maven Plugin -->
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>

            <!-- Compiler Plugin (Java 21) -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.11.0</version>
                <configuration>
                    <source>21</source>
                    <target>21</target>
                    <release>21</release>
                </configuration>
            </plugin>

            <!-- Shade Plugin (for fat JAR) -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.5.0</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals>
                            <goal>shade</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

### **Step 3: Create Spring Boot Entry Point**

**File**: `src/main/java/com/swarmresearch/SwarmApplication.java`

```java
package com.swarmresearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SwarmApplication {

    public static void main(String[] args) {
        SpringApplication.run(SwarmApplication.class, args);
    }
}
```

### **Step 4: Configure application.yml**

**File**: `src/main/resources/application.yml`

```yaml
spring:
  application:
    name: swarm-research-engine
  
  webflux:
    base-path: /api
    
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}

server:
  port: ${SERVER_PORT:8080}
  servlet:
    context-path: /

# Neo4j Configuration
neo4j:
  driver:
    uri: ${NEO4J_URI:neo4j://localhost:7687}
    username: ${NEO4J_USERNAME:neo4j}
    password: ${NEO4J_PASSWORD:password}
    encrypted: false
    trust-strategy: TRUST_ALL_CERTIFICATES
  config:
    pool-size: 50
    connection-timeout: 30000
    request-timeout: 30000

# LLM Configuration
llm:
  openai:
    api-key: ${OPENAI_API_KEY:}
    model: ${OPENAI_MODEL:gpt-4-turbo}
    timeout-seconds: 30
  
  google-search:
    api-key: ${GOOGLE_SEARCH_API_KEY:}
    engine-id: ${GOOGLE_SEARCH_ENGINE_ID:}

# Concurrency Configuration
concurrency:
  virtual-threads:
    enabled: true
    core-pool-size: -1  # unbounded
    max-pool-size: -1   # unbounded
    queue-size: 1000
  agent-timeout-seconds: 35

# Logging
logging:
  level:
    root: INFO
    com.swarmresearch: DEBUG
    org.neo4j.driver: INFO
    org.springframework.web: INFO
  pattern:
    console: "%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"

# Spring Boot Actuator
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,info,env
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      simple:
        enabled: true
```

### **Step 5: Set Up Local Neo4j**

**Option A: Docker (Recommended)**

```bash
docker pull neo4j:5.24

docker run \
  --name neo4j-swarm \
  -p 7687:7687 \
  -p 7474:7474 \
  -e NEO4J_AUTH=neo4j/password \
  -e NEO4J_INITIAL_SERVER_MODE_CONSTRAINT=REQUIRE_SERVER_SETTING \
  -d \
  neo4j:5.24

# Verify:
# Browser: http://localhost:7474 (username: neo4j, password: password)
```

**Option B: Standalone Download**

```bash
# Download from https://neo4j.com/download/
# Extract and run:
./bin/neo4j start

# Browser: http://localhost:7474
```

### **Step 6: Create .gitignore**

**File**: `.gitignore`

```
# IDE
.idea/
.vscode/
*.iml
*.swp
*.swo
*~

# Build
target/
build/
*.class
*.jar
*.war

# Maven
.m2/
dependency-reduced-pom.xml

# Node (if using npm)
node_modules/
package-lock.json

# OS
.DS_Store
Thumbs.db

# Environment
.env
.env.local
.env.*.local

# Application
logs/
*.log
```

### **Step 7: Git Initialize & First Commit**

```bash
git init
git add .
git commit -m "Initial project structure: Maven, Spring Boot, Neo4j config"
```

---

## 🧪 VERIFICATION STEPS

### **1. Build project**
```bash
mvn clean install
```
**Expected**: Build success, all dependencies downloaded.

### **2. Verify Java version**
```bash
java -version
```
**Expected**: `java version "21.x.x"`

### **3. Verify Neo4j connection**

Create a test class: `src/test/java/com/swarmresearch/Neo4jConnectionTest.java`

```java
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
```

Run:
```bash
mvn test -Dtest=Neo4jConnectionTest
```
**Expected**: Test passes, prints "Connection successful"

### **4. Start Spring Boot application**
```bash
mvn spring-boot:run
```
**Expected**: 
```
Tomcat started on port(s): 8080
Started SwarmApplication in X.XXX seconds
```

### **5. Verify Actuator health endpoint**
```bash
curl http://localhost:8080/api/actuator/health
```
**Expected**:
```json
{
  "status": "UP",
  "components": {
    "neo4jHealthIndicator": {
      "status": "UP"
    }
  }
}
```

---

## 📦 DEPENDENCIES INSTALLED

| Dependency | Version | Purpose |
|-----------|---------|---------|
| Spring Boot | 3.3.0 | Application framework |
| Spring WebFlux | 6.1 | Reactive, non-blocking API |
| LangGraph4j | 0.2.0 | State graph orchestration |
| LangChain4j | 0.28.0 | LLM integration |
| Neo4j Driver | 5.24.0 | Graph database client |
| Reactor | 2022.0.x | Reactive streams |
| Lombok | Latest | Boilerplate reduction (optional) |
| JUnit 5 | Latest | Testing framework |
| Testcontainers | 1.19.7 | Docker-based integration tests |

---

## 🎯 SUCCESS CRITERIA

- [ ] `mvn clean install` completes without errors
- [ ] `java -version` returns 21.x
- [ ] Spring Boot application starts without errors
- [ ] `/api/actuator/health` returns UP status
- [ ] Neo4j connection test passes
- [ ] All files in place (pom.xml, application.yml, SwarmApplication.java, .gitignore)

---

## 🚀 NEXT PHASE

Once Phase 1 is complete, proceed to **[PHASE_2_NEO4J_SCHEMA.md](PHASE_2_NEO4J_SCHEMA.md)**

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________  
**Notes**: ___________________________________________________________________________
