import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

class Library {
    Material[] materials = new Material[100];
    int materialCount = 0;

    void add(Material m) throws InvalidMaterialException {
        if (materialCount >= materials.length)
            throw new InvalidMaterialException("Library is full (100 materials).");
        materials[materialCount] = m;
        materialCount++;
    }

    Material byId(int id) throws InvalidMaterialException {
        for (int i = 0; i < materialCount; i++)
            if (materials[i].id == id) return materials[i];
        throw new InvalidMaterialException("Material not found: " + id);
    }

    void remove(Material material) {
        for (int i = 0; i < materialCount; i++) {
            if (materials[i] != material) continue;
            System.arraycopy(materials, i + 1, materials, i, materialCount - i - 1);
            materials[--materialCount] = null;
            return;
        }
    }

    void loadAll(Path dir) throws Exception {
        if (!Files.isDirectory(dir)) return;
        Path index = dir.resolve("materials.txt");
        if (!Files.isRegularFile(index)) return;
        String raw = Files.readString(index, StandardCharsets.UTF_8);
        String[] lines = raw.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\|");
            int id = Integer.parseInt(parts[0]);
            String title = parts.length > 1 ? parts[1] : "Untitled";
            String filename = parts.length > 2 ? parts[2] : (id + ".txt");
            Path file = dir.resolve(filename).normalize();
            if (!file.startsWith(dir) || Path.of(filename).isAbsolute())
                throw new InvalidMaterialException("Invalid material file.");
            Material m = Material.fromStorage(id, file);
            add(m);
        }
        Path questions = dir.resolve("questions.txt");
        if (!Files.isRegularFile(questions)) return;
        try (var reader = Files.newBufferedReader(questions)) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] fields = line.split("\\|", -1);
                if (fields.length != 6) continue;
                int materialId = Integer.parseInt(fields[0]);
                int questionId = Integer.parseInt(fields[1]);
                for (int i = 0; i < materialCount; i++) {
                    Material m = materials[i];
                    if (m.id != materialId) continue;
                    m.addQuestion(fields[2].equals("choice")
                        ? new ChoiceQuestion(questionId, fields[3], fields[4], fields[5].split("~"))
                        : new RecallQuestion(questionId, fields[3], fields[4]));
                    break;
                }
            }
        }
    }
}
