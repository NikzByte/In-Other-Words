<div align="center">
  <img src="src/assets/inOtherWordsHeader.png" alt="In Other Words character banner" width="100%">

# In Other Words ♡

### A Philippine Regional Language Learning Visual Novel & Campus RPG

*“Every language has a story. Sometimes, finding the right words is where yours begins.”*

</div>

---

## ✦ Project Overview

**In Other Words** is a story-driven Java 2D campus RPG and visual novel where romance meets Philippine regional language learning.

Arriving at a new university, you meet three classmates from different regions of the Philippines: **Jessa** (*Bisaya / Cebuano*), **Inna** (*Ilokano*), and **Nikka** (*Central Bikol*). Explore seven interconnected maps, talk to your clubmates, build your vocabulary notebook, and test your fluency through interactive dialogue choices, Study Breaks, and typed responses. Your language mastery and choices shape your affection score and determine how your story ends.

<div align="center">
  <img src="src/assets/characters.png" alt="In Other Words characters" width="100%">
</div>

### Features

- Learn three Philippine regional languages: Cebuano, Ilokano, and Central Bikol
- Build relationships with three language partners through a four-chapter story
- Play through interactive dialogue choices and language challenges
- Explore a vocabulary dictionary with word search and language filters
- Use Gemini AI-powered answer checking with an offline fallback
- Enjoy an animated intro, custom pixel art, and a themed game interface
- Discover multiple endings based on your choices and performance

---

## ✦ Problem Description

The Philippines is home to a rich variety of regional languages and dialects, each representing the culture, identity, and heritage of different communities. However, many young Filipinos today are becoming less familiar with regional languages outside their own households or communities. As younger generations grow up using Filipino and English more frequently in their daily conversations, their exposure to languages such as Bisaya, Ilokano, and Bikol may become limited.

This growing unfamiliarity can create a communication gap between people from different regions and may lead to a gradual loss of appreciation for the country's linguistic diversity. Traditional learning methods may also feel less engaging to younger audiences, making it difficult to encourage them to explore and learn unfamiliar regional languages.

**In Other Words** addresses this problem by introducing Philippine regional language learning through an interactive and entertaining experience. By combining storytelling, campus exploration, character interactions, and language challenges, the game encourages young players to discover new words, understand their meanings, and appreciate the cultural significance of regional languages.

---

## ✦ Object-Oriented Programming Principles

**In Other Words** applies the four core pillars of object-oriented programming: encapsulation, inheritance, polymorphism, and abstraction.

### 1. Encapsulation

- **[`VocabularyEntry`](src/data/VocabularyEntry.java):** Keeps `word`, `meaning`, `dialect`, and `difficulty` private. Setters validate and normalize updates through `requireText(...)`.

```java
public class VocabularyEntry {
    private String word;
    private String meaning;
    private String dialect;
    private String difficulty;

    public String getWord() { return word; }

    public void setWord(String word) {
        this.word = requireText(word, "Word");
    }
}
```

### 2. Inheritance

- **[`Player`](src/entity/Player.java) and [`NPC_Courtyard`](src/entity/NPC_Courtyard.java) extend [`Entity`](src/entity/Entity.java):** They inherit shared world coordinates, speed, collision hitboxes (`solidArea`), rendering (`draw`), and image scaling (`setupImage`).

```java
public class NPC_Courtyard extends Entity {
    private final String spriteName;

    public NPC_Courtyard(GamePanel gp, String spriteName) {
        super(gp);
        this.spriteName = spriteName;
        direction = "down";
        speed = 0;
        getImage();
    }
}
```

### 3. Polymorphism

- **Subtype polymorphism through [`Entity`](src/entity/Entity.java):** `GamePanel` stores the player and non-player characters in an `ArrayList<Entity>`. It calls `update()` and `draw(Graphics2D)` on each entity, and Java dispatches to the implementation provided by the actual object at runtime.

```java
ArrayList<Entity> entityList = new ArrayList<>();
entityList.add(player);
entityList.add(npc[currentMap][i]);

for (Entity entity : entityList) {
    entity.draw(worldG);
}
```

### 4. Abstraction

- **[`AiTutor`](src/ai/AiTutor.java):** Defines the operations the game needs from an AI tutor, such as checking an answer and reporting availability, without exposing how those operations are carried out. [`GeminiTutor`](src/ai/GeminiTutor.java) and [`OfflineTutor`](src/ai/OfflineTutor.java) implement the same interface, so the game can use either through [`TutorService`](src/ai/TutorService.java) without depending on provider-specific details.

```java
public interface AiTutor {
    AiVerdict check(AnswerCheckRequest request) throws AiException;
    boolean isAvailable();
}

public class GeminiTutor implements AiTutor {
    // Checks answers with the Gemini service.
}

public class OfflineTutor implements AiTutor {
    // Represents the unavailable/offline tutor.
}
```

---

## ✦ UML Class Diagram

The UML class diagram is shown below. The [editable two-page draw.io source](diagrams/finaldiagram.drawio) is also included in the repository.

<div align="center">
  <img src="diagrams/PPG In other words.drawio.svg" alt="UML class diagram preview" width="100%">
</div>

---

## ✦ Project Structure

```text
In Other Words/
├── diagrams/
│   └── finaldiagram.drawio
├── notes/
│   └── runProgram.txt
├── resources/ & saves/
└── src/
    ├── ai/
    │   ├── AiTutor.java
    │   ├── GeminiTutor.java
    │   ├── OfflineTutor.java
    │   ├── TutorService.java
    │   └── ...
    ├── assets/
    │   ├── audio/
    │   ├── maps/
    │   ├── npc/
    │   ├── player/
    │   ├── sprites/
    │   └── tiles/
    ├── data/
    │   ├── Dictionary.java
    │   ├── FileManager.java
    │   ├── GameProgress.java
    │   └── VocabularyEntry.java
    ├── entity/
    │   ├── Entity.java
    │   ├── Player.java
    │   └── NPC_Courtyard.java
    ├── main/
    │   ├── Main.java
    │   ├── GamePanel.java
    │   ├── AssetSetter.java
    │   ├── CollisionChecker.java
    │   ├── EventHandler.java
    │   ├── EventRect.java
    │   ├── KeyHandler.java
    │   └── UtilityTool.java
    ├── mechanics/
    │   ├── AffectionManager.java
    │   ├── AnswerValidator.java
    │   ├── DialogueManager.java
    │   ├── EndingManager.java
    │   ├── PartnerManager.java
    │   └── StageManager.java
    ├── resources/story/
    │   ├── story.tsv
    │   └── sprites.tsv
    ├── story/
    │   ├── DialectHighlighter.java
    │   ├── StoryManager.java
    │   ├── StoryScript.java
    │   ├── StorySprites.java
    │   └── StoryView.java
    └── tile/
        ├── Tile.java
        └── TileManager.java
```

---

## ✦ Technologies Used

<p>
  <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17 or later">
  <img src="https://img.shields.io/badge/Java%20Swing%20%26%20AWT-UI-6A5ACD?style=for-the-badge" alt="Java Swing and AWT">
  <img src="https://img.shields.io/badge/Google-Gemini%20API-4285F4?style=for-the-badge&logo=google&logoColor=white" alt="Google Gemini API">
  <img src="https://img.shields.io/badge/TSV%20%26%20Text-Data-148A72?style=for-the-badge" alt="TSV and plain text data files">
</p>

---

## ✦ How to Run the Program

### Prerequisites

- **Java Development Kit (JDK) 17 or later** installed.
- **PowerShell / Windows Terminal** for executing the commands below.
- *(Optional)* Set `GEMINI_API_KEY` in your environment variables to enable the online AI tutor. Without it, the game automatically uses `OfflineTutor`.

  **To get your Gemini API Key:**
  - Visit [Google AI Studio](https://aistudio.google.com/apikey).
  - Sign in with your Google account.
  - Click **Create API Key**.
  - Copy your generated API key.
  - Set it as your `GEMINI_API_KEY` environment variable.

### Build and Run (PowerShell / Windows)

Run these commands from the project root directory (`In Other Words`):

1. Open PowerShell or Command Prompt.
3. Run the following command:

   ```powershell
   java -jar InOtherWords.jar

### Controls

| Input | Action |
|---|---|
| `W` `A` `S` `D` | Move your character around the map |
| `E` | Talk to a nearby classmate or resume the current scene |
| `Enter` / `Space` | Skip the intro or advance dialogue |
| `1`–`3` | Choose a dialogue option |
| Type + `Enter` | Submit a typed language answer |
| `Esc` | Toggle between dialogue view and campus map or go back |
| `Ctrl` + `S` / `Ctrl` + `L` | Quick save / quick load progress |

---

## ✦ Sample Output

| Dialogue Choices | AI Tutor Interaction |
|---|---|
| ![Dialogue Choices](src/assets/github/choicesSample.png) | ![AI Tutor](src/assets/github/AITutorSample.png) |

| Campus Hallway | Character Dialogue |
|---|---|
| ![Campus Hallway](src/assets/github/hallwaySample.png) | ![Character Dialogue](src/assets/github/dialogueSample.png) |

---

## ✦ Team Members

**PowerPuffGirls — Group 3 (CS2103)**

| Member | Role | GitHub |
|---|---|---|
| **Onikka Mae Buela** | Project Lead, Systems, Algorithm, Overworld Design | [![GitHub: NikzByte](https://img.shields.io/badge/GitHub-%40NikzByte-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/NikzByte) |
| **Aaron Dave Montealto** | File Handling, Database Management, and AI Integration | [![GitHub: 25-05897-Aaron](https://img.shields.io/badge/GitHub-%4025--05897--Aaron-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/25-05897-Aaron) |
| **Trisha Loraine Relativo** | UI/UX Design, Narrative Design and Visual Direction | [![GitHub: alstroemeriart](https://img.shields.io/badge/GitHub-%40alstroemeriart-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/alstroemeriart) |

---

## ✦ Acknowledgment

A special thank you to **Ma’am Fatima Marie Agdon** for her invaluable guidance, patience, and support throughout the development of **In Other Words**. ♡

We are grateful for the knowledge, encouragement, and constructive feedback you shared with us. Your guidance helped us learn, grow, and bring our ideas to life.

Thank you for being part of our journey and making this learning experience meaningful.

---

## ✦ Credits

A special thanks to the original creators of the music and audio resources used in **In Other Words**.

- **Music:** [YouTube](https://youtu.be/51-Ps5cUWgU?si=UxOxdzMYE0EF3LiK)
- - **Sound Effects:** [Kenney – Interface Sounds](https://kenney.nl/assets/interface-sounds)

We gratefully acknowledge the creators for sharing their work and helping bring our game to life. ♡

---

## With love, thank you ♡

Thank you for checking out **In Other Words**! Whether you came for the campus story, the Java 2D architecture, or to pick up a few new words in Bisaya, Ilokano, or Bicolano, we hope you enjoy playing it as much as we enjoyed building it.

*Every language has a story. Sometimes, finding the right words is where yours begins.*
