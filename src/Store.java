import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

class Store {
    final Path dir;
    Store(Path dir) throws IOException { this.dir = dir; Files.createDirectories(dir); }

    void saveMaterial(Material m) throws IOException {
        Path file = dir.resolve("materials").resolve(m.id + ".txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "title:" + m.title + "\nnotes-json:" + new com.google.gson.JsonPrimitive(m.notes == null ? "" : m.notes) + "\n" + m.body, StandardCharsets.UTF_8);
        Path index = dir.resolve("materials.txt");
        String line = m.id + "|" + m.title.replace("|", "/") + "|materials/" + m.id + ".txt\n";
        if (!Files.isRegularFile(index) || !hasMaterial(index, m.id))
            Files.writeString(index, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private boolean hasMaterial(Path index, int id) throws IOException {
        try (var reader = Files.newBufferedReader(index)) {
            for (String line; (line = reader.readLine()) != null;)
                if (line.startsWith(id + "|")) return true;
        }
        return false;
    }

    void saveQuestions(Material m) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < m.questionCount; i++) {
            Question q = m.questions[i];
            String type = q instanceof ChoiceQuestion ? "choice" : "recall";
            sb.append(m.id).append("|").append(q.id).append("|").append(type).append("|")
              .append(q.prompt.replace("\n", " ")).append("|").append(q.answer).append("|");
            if (q instanceof ChoiceQuestion cq) {
                String joined = "";
                for (int j = 0; j < cq.options.length; j++) {
                    if (j > 0) joined += "~";
                    joined += cq.options[j];
                }
                sb.append(joined);
            }
            sb.append("\n");
        }
        Path file = dir.resolve("questions.txt");
        StringBuilder all = new StringBuilder();
        if (Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                for (String line; (line = reader.readLine()) != null;)
                    if (!line.startsWith(m.id + "|")) all.append(line).append('\n');
            }
        }
        Path temp = Files.createTempFile(dir, "questions-", ".txt");
        try {
            Files.writeString(temp, all.append(sb).toString());
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } finally { Files.deleteIfExists(temp); }
    }

    void saveAttempt(int materialId, String questionId, String correct) throws IOException {
        Files.writeString(dir.resolve("attempts.txt"),
            materialId + "|" + questionId + "|" + correct + "\n",
            StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
