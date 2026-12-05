import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

class Material {
    final int id;
    final String title;
    final String body;
    String notes = "";
    int questionCount = 0;
    Question[] questions = new Question[20];

    Material(int id, String title, String body) {
        this.id = id;
        this.title = title;
        this.body = body;
    }

    void addQuestion(Question q) throws InvalidMaterialException {
        if (questionCount >= questions.length)
            throw new InvalidMaterialException("Question limit reached for this material.");
        questions[questionCount] = q;
        questionCount++;
    }

    Question questionById(int qid) throws InvalidMaterialException {
        for (int i = 0; i < questionCount; i++)
            if (questions[i].id == qid) return questions[i];
        throw new InvalidMaterialException("Question not found: " + qid);
    }

    static int suggestedQuestionCount(String body) {
        int words = body.split("\\s+").length;
        if (words < 100) return 3;
        if (words < 300) return 5;
        if (words < 800) return 8;
        return 12;
    }

    static Material fromStorage(int id, Path file) throws Exception {
        String raw = Files.readString(file, StandardCharsets.UTF_8);
        String[] lines = raw.split("\n", 3);
        String title = lines[0].startsWith("title:") ? lines[0].substring(6).strip() : "Untitled";
        String notes = lines.length > 1 && lines[1].startsWith("notes:") ? lines[1].substring(6) : "";
        if (lines.length > 1 && lines[1].startsWith("notes-json:"))
            notes = com.google.gson.JsonParser.parseString(lines[1].substring(11)).getAsString();
        String body = lines.length > 2 ? lines[2] : "";
        Material m = new Material(id, title, body);
        m.notes = notes;
        return m;
    }
}
