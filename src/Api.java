import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

class Api {
    private final Library library = new Library();
    private final Store store;

    Api(Path directory) throws Exception {
        store = new Store(directory);
        library.loadAll(directory);
    }

    void listMaterials(HttpExchange ex) throws Exception {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < library.materialCount; i++) {
            Material m = library.materials[i];
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(m.id)
              .append(",\"title\":\"").append(App.escape(m.title)).append("\"")
              .append(",\"hasNotes\":").append(m.notes != null && !m.notes.isBlank())
              .append(",\"questionCount\":").append(m.questionCount).append("}");
        }
        sb.append("]");
        App.json(ex, 200, sb.toString());
    }

    static void previewFile(HttpExchange ex, String ext) throws Exception {
        if (!ext.matches("[a-z]+") || !Ocr.isSupported("file." + ext))
            throw new InvalidMaterialException("Unsupported file type.");
        Path file = Files.createTempFile("studytutor-preview", "." + ext);
        try {
            try (var in = ex.getRequestBody(); var out = Files.newOutputStream(file)) {
                byte[] buffer = new byte[8192];
                long total = 0;
                for (int n; (n = in.read(buffer)) != -1;) {
                    total += n;
                    if (total > 50_000_000) throw new InvalidMaterialException("File exceeds 50 MB.");
                    out.write(buffer, 0, n);
                }
            }
            String text = Ocr.extract(file);
            if (text.isBlank()) throw new InvalidMaterialException("No readable text found. Try a clearer scan.");
            if (text.length() > 200_000) throw new InvalidMaterialException("Material exceeds 200,000 characters.");
            App.json(ex, 200, "{\"text\":\"" + App.escape(text) + "\"}");
        } finally { Files.deleteIfExists(file); }
    }

    void uploadMaterial(HttpExchange ex) throws Exception {
        String body = App.readBody(ex);
        String title = jsonField(body, "title");
        String text = jsonField(body, "text");
        String fileData = jsonField(body, "fileData");     // base64-encoded file
        String fileName = jsonField(body, "fileName");
        if (title == null || title.isBlank()) throw new AppException(400, "Title is required.");

        // OCR path: a file was uploaded (image or PDF)
        if (fileData != null && !fileData.isBlank()) {
            if (fileName == null || fileName.isBlank()) throw new InvalidMaterialException("File name is required.");
            if (!Ocr.isSupported(fileName))
                throw new InvalidMaterialException("Unsupported file type: " + Ocr.extension(fileName)
                    + ". Supported: .txt, .md, .pdf, .png, .jpg, .jpeg, .gif, .bmp, .tiff, .webp");
            Path temp = Files.createTempFile("studytutor-upload", Ocr.extension(fileName));
            try {
                byte[] decoded = Base64Decoder.decode(fileData);
                if (decoded.length > 50_000_000) throw new InvalidMaterialException("File exceeds 50 MB.");
                Files.write(temp, decoded);
                text = Ocr.extract(temp);
            } finally { Files.deleteIfExists(temp); }
            if (text == null || text.isBlank())
                throw new InvalidMaterialException("OCR could not read any text from the file. Try a clearer image or a text-based PDF.");
        }

        if (text == null || text.isBlank()) throw new InvalidMaterialException("Study material text is required.");
        if (text.length() > 200_000) throw new InvalidMaterialException("Material exceeds 200,000 characters.");

        if (title.contains("\n") || title.contains("\r")) throw new InvalidMaterialException("Use a single-line title.");
        if (library.materialCount >= library.materials.length) throw new InvalidMaterialException("Library is full.");
        int id = nextId();
        Material m = new Material(id, title.strip(), text.strip());

        // Generate AI notes and quiz in one pass when the key is available.
        try {
            Progress.set(store.dir, "Generating simplified notes...");
            m.notes = App.AI.simplifyNotes(m.title, m.body);
            Progress.set(store.dir, "Notes ready. Asking for quiz questions...");
        } catch (Exception e) {
            Progress.set(store.dir, "AI notes unavailable, using offline notes...");
            m.notes = offlineNotes(m.body);
        }
        Question[] qs = null;
        try {
            qs = App.AI.generateQuiz(m);
            Progress.set(store.dir, "Quiz questions ready.");
        } catch (Exception e) {
            Progress.set(store.dir, "AI quiz unavailable, using offline questions...");
            qs = offlineQuiz(m);
        }
        for (int i = 0; i < qs.length; i++) m.addQuestion(qs[i]);
        Progress.set(store.dir, "Saving to files...");
        store.saveMaterial(m);
        store.saveQuestions(m);
        library.add(m);
        Progress.set(store.dir, "Done: " + m.title + " (" + m.questionCount + " questions)");
        App.json(ex, 201, "{\"id\":" + m.id + ",\"title\":\"" + App.escape(m.title) + "\",\"ai\":" + App.AI.available() + "}");
    }

    void rebuildQuiz(HttpExchange ex, String path) throws Exception {
        Material m = library.byId(pathId(path, "/api/rebuild-quiz/"));
        Material replacement = new Material(m.id, m.title, m.body);
        Question[] questions;
        try { questions = App.AI.generateQuiz(m); }
        catch (Exception e) { questions = offlineQuiz(m); }
        if (questions.length == 0) throw new InvalidMaterialException("No short quiz questions could be made from these notes.");
        int nextId = 0;
        for (int i = 0; i < m.questionCount; i++) nextId = Math.max(nextId, m.questions[i].id);
        for (Question q : questions) {
            replacement.addQuestion(q instanceof ChoiceQuestion choice
                ? new ChoiceQuestion(++nextId, q.prompt, q.answer, choice.options)
                : new RecallQuestion(++nextId, q.prompt, q.answer));
        }
        store.saveQuestions(replacement);
        m.questions = replacement.questions;
        m.questionCount = replacement.questionCount;
        App.json(ex, 200, "{}");
    }

    void deleteMaterial(HttpExchange ex, String path) throws Exception {
        int id = pathId(path, "/api/materials/");
        Material material = library.byId(id);
        store.deleteMaterial(id);
        library.remove(material);
        App.json(ex, 200, "{}");
    }

    void getMaterial(HttpExchange ex, String path) throws Exception {
        int id = pathId(path, "/api/materials/");
        Material m = library.byId(id);
        StringBuilder sb = new StringBuilder("{\"id\":").append(m.id)
          .append(",\"title\":\"").append(App.escape(m.title)).append("\",\"body\":\"")
          .append(App.escape(m.body)).append("\",\"notes\":\"").append(App.escape(m.notes)).append("\",\"questions\":[");
        for (int i = 0; i < m.questionCount; i++) {
            Question q = m.questions[i];
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(q.id).append(",\"prompt\":\"").append(App.escape(q.prompt))
              .append("\",\"type\":\"").append(q instanceof ChoiceQuestion ? "choice" : "recall").append("\"");
            if (q instanceof ChoiceQuestion cq) {
                sb.append(",\"options\":[");
                for (int j = 0; j < cq.options.length; j++) {
                    if (j > 0) sb.append(",");
                    sb.append("\"").append(App.escape(cq.options[j])).append("\"");
                }
                sb.append("]");
            }
            sb.append("}");
        }
        sb.append("]}");
        App.json(ex, 200, sb.toString());
    }

    void getQuiz(HttpExchange ex, String path) throws Exception {
        int id = pathId(path, "/api/quiz/");
        Material m = library.byId(id);
        getMaterial(ex, "/api/materials/" + id);
    }

    void getNotes(HttpExchange ex, String path) throws Exception {
        int id = pathId(path, "/api/notes/");
        Material m = library.byId(id);
        App.json(ex, 200, "{\"notes\":\"" + App.escape(m.notes) + "\"}");
    }

    void submitAnswer(HttpExchange ex, String path) throws Exception {
        int id = pathId(path, "/api/answer/");
        Material m = library.byId(id);
        String body = App.readBody(ex);
        String qidStr = jsonField(body, "questionId");
        String answer = jsonField(body, "answer");
        if (qidStr == null) throw new AppException(400, "questionId is required.");
        int qid;
        try { qid = Integer.parseInt(qidStr); }
        catch (NumberFormatException e) { throw new AppException(400, "Invalid question ID."); }
        Question q = m.questionById(qid);
        boolean correct;
        try {
            correct = q.matches(answer);
        } catch (InvalidAnswerException e) {
            store.saveAttempt(m.id, qidStr, "invalid");
            App.json(ex, 400, "{\"error\":\"" + App.escape(e.getMessage()) + "\"}");
            return;
        }
        store.saveAttempt(m.id, qidStr, correct ? "correct" : "wrong");
        App.json(ex, 200, "{\"correct\":" + correct + ",\"answer\":\"" + App.escape(q.answer) + "\"}");
    }

    void chat(HttpExchange ex) throws Exception {
        String body = App.readBody(ex);
        String materialId = jsonField(body, "materialId");
        String question = jsonField(body, "question");
        if (question == null || question.isBlank()) throw new InvalidAnswerException("Question cannot be empty.");
        if (materialId == null || materialId.isBlank())
            throw new AppException(400, "Open a study material before asking the tutor.");
        int id;
        try { id = Integer.parseInt(materialId); }
        catch (NumberFormatException e) { throw new AppException(400, "Invalid material ID."); }
        Material m = library.byId(id);
        if (!App.AI.available())
            throw new AppException(503, "Configure GEMINI_API_KEY or OPENROUTER_API_KEY on the server.");
        String reply;
        try {
            reply = App.AI.chat(m.body, question);
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            throw new AppException(502, "AI providers are unavailable. Try again shortly.");
        }
        if (reply == null || reply.isBlank())
            throw new AppException(502, "AI returned an empty reply. Try again.");
        App.json(ex, 200, "{\"reply\":\"" + App.escape(reply) + "\"}");
    }

    static int pathId(String path, String prefix) throws AppException {
        String rest = path.substring(prefix.length());
        int slash = rest.indexOf('/');
        if (slash >= 0) rest = rest.substring(0, slash);
        try { return Integer.parseInt(rest); }
        catch (NumberFormatException e) { throw new AppException(400, "Invalid id: " + rest); }
    }

    int nextId() {
        int max = 0;
        for (int i = 0; i < library.materialCount; i++)
            if (library.materials[i].id > max) max = library.materials[i].id;
        return max + 1;
    }

    static String jsonField(String json, String field) { return Json.field(json, field); }
    static String jsonFieldOld(String json, String field) {
        String marker = "\"" + field + "\":\"";
        int i = json.indexOf(marker);
        if (i < 0) {
            marker = "\"" + field + "\": ";
            i = json.indexOf(marker);
            if (i < 0) return null;
            i += marker.length();
            int end = json.indexOf(",", i);
            return end < 0 ? json.substring(i, json.length() - 1).strip() : json.substring(i, end).strip();
        }
        i += marker.length();
        StringBuilder sb = new StringBuilder();
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"' && json.charAt(i - 1) != '\\') break;
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(i + 1);
                if (n == 'n') { sb.append('\n'); i += 2; continue; }
                if (n == 't') { sb.append('\t'); i += 2; continue; }
                if (n == '"') { sb.append('"'); i += 2; continue; }
                if (n == '\\') { sb.append('\\'); i += 2; continue; }
            }
            sb.append(c); i++;
        }
        return sb.toString();
    }

    static String offlineNotes(String body) {
        StringBuilder notes = new StringBuilder("## Source excerpts (AI notes unavailable)\n");
        var headings = java.util.regex.Pattern.compile("^([\\p{L}][\\p{L}\\p{N} ()/-]{1,48}):\\s+(.+)$");
        for (String line : body.strip().split("\\R", -1)) {
            var match = headings.matcher(line.strip());
            if (match.matches()) notes.append("### ").append(match.group(1)).append("\n- ").append(match.group(2));
            else notes.append(line);
            notes.append('\n');
        }
        return notes.toString().stripTrailing();
    }

    void exportNotes(HttpExchange ex, String path) throws Exception {
        Material m = library.byId(pathId(path, "/api/export-notes/"));
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=studytutor-notes-" + m.id + ".md");
        App.respond(ex, 200, "# " + m.title.strip().replaceAll("\\R", " ") + "\n\n" + m.notes + "\n",
            "text/markdown; charset=utf-8");
    }

    void rebuildNotes(HttpExchange ex, String path) throws Exception {
        Material m = library.byId(pathId(path, "/api/rebuild-notes/"));
        String notes = App.AI.simplifyNotes(m.title, m.body);
        Material updated = new Material(m.id, m.title, m.body);
        updated.notes = notes;
        store.saveMaterial(updated);
        m.notes = notes;
        App.json(ex, 200, "{\"notes\":\"" + App.escape(notes) + "\"}");
    }

    static Question[] offlineQuiz(Material m) {
        Question[] questions = new Question[Material.suggestedQuestionCount(m.body)];
        int count = 0;
        // Only use labelled statements so each question has an identifiable subject.
        String[] terms = new String[questions.length];
        String[] descriptions = new String[questions.length];
        var definitions = java.util.regex.Pattern.compile(
            "(?m)^\\s*(?:[-•]\\s*)?([\\p{L}][\\p{L}\\p{N} ()/-]{1,48}?)\\s*(?::|\\s+[–—-]\\s+)\\s*([^\\r\\n]+)");
        var matches = definitions.matcher(m.body);
        while (count < questions.length && matches.find()) {
            String term = matches.group(1).strip();
            String description = matches.group(2).strip().split("\\s+[–—-]\\s+|(?<=[.!?])\\s+", 2)[0];
            if (description.length() < 12 || description.length() > 105 || description.matches(".*[|~].*")) continue;
            boolean duplicate = false;
            for (int i = 0; i < count; i++)
                if (terms[i].equalsIgnoreCase(term) || descriptions[i].equalsIgnoreCase(description)) duplicate = true;
            if (!duplicate) {
                terms[count] = term;
                descriptions[count++] = description;
            }
        }
        for (int i = 0; i < count; i++) {
            String description = descriptions[i];
            String lower = description.toLowerCase(java.util.Locale.ROOT);
            int reason = lower.indexOf(" because ");
            int mechanism = lower.indexOf(" by ");
            int separator = reason >= 0 ? reason : mechanism;
            int skip = reason >= 0 ? 9 : 4;
            if (separator >= 0 && description.length() > separator + skip) {
                String claim = description.substring(0, separator);
                String prompt = reason >= 0
                    ? "Why do the notes say this about " + terms[i] + ": “" + claim + "”?"
                    : "How does " + terms[i] + " achieve this: “" + claim + "”?";
                if (prompt.length() <= 160) {
                    questions[i] = new RecallQuestion(i + 1, prompt,
                        description.substring(separator + skip).replaceFirst("[.!?]$", ""));
                    continue;
                }
            }
            if (count >= 3 && i % 2 == 0) {
                String[] options = new String[3];
                for (int n = 0; n < options.length; n++)
                    options[(i + n) % options.length] = descriptions[(i + n) % count];
                questions[i] = new ChoiceQuestion(i + 1,
                    "What do the notes say about " + terms[i] + "?", description, options);
            } else {
                questions[i] = new RecallQuestion(i + 1,
                    "What is described here? “" + description + "”", terms[i]);
            }
        }
        return java.util.Arrays.copyOf(questions, count);
    }
}
