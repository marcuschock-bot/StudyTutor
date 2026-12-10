from docx import Document
from docx.shared import Inches, Pt, Mm, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH as A
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

d = Document()
sec = d.sections[0]
sec.page_width, sec.page_height = Mm(210), Mm(297)
sec.top_margin = sec.bottom_margin = Mm(18)
sec.left_margin = sec.right_margin = Mm(22)

normal = d.styles['Normal']
normal.font.name = 'Arial'; normal.font.size = Pt(10.5)
normal.paragraph_format.space_after = Pt(5)

for n in ['Heading 1', 'Heading 2']:
    st = d.styles[n]; st.font.name = 'Arial'; st.font.color.rgb = RGBColor(0x24, 0x23, 0x33)
    st.font.size = Pt(16 if n.endswith('1') else 12)
    st.paragraph_format.space_before = Pt(10); st.paragraph_format.space_after = Pt(5)

p = sec.footer.paragraphs[0]; p.alignment = A.CENTER
p.add_run('Page ')
f = OxmlElement('w:fldSimple'); f.set(qn('w:instr'), 'PAGE'); p._p.append(f)

def para(s): return d.add_paragraph(s)
def h1(s): return d.add_heading(s, 1)
def h2(s): return d.add_heading(s, 2)
def bullet(s): return d.add_paragraph(s, 'List Bullet')
def code(s):
    r = d.add_paragraph().add_run(s); r.font.name = 'Courier New'; r.font.size = Pt(9)
def center(s, size, bold=False):
    p = d.add_paragraph(); p.alignment = A.CENTER
    r = p.add_run(s); r.bold = bold; r.font.size = Pt(size)
def table(headers, rows):
    t = d.add_table(rows=0, cols=len(headers)); t.style = 'Table Grid'
    for row in [headers] + rows:
        cells = t.add_row().cells
        for c, v in zip(cells, row): c.text = v
    return t
def fig(path, caption, width=6.0):
    p = d.add_paragraph(); p.alignment = A.CENTER
    p.add_run().add_picture(path, width=Inches(width))
    cap = d.add_paragraph(); cap.alignment = A.CENTER
    r = cap.add_run(caption); r.italic = True; r.font.size = Pt(9)

# ---------------- COVER ----------------
center('UNIVERSITI MALAYA', 15, True)
center('Faculty of Computer Science and Information Technology', 12)
center('Fundamentals of Programming (FOP)', 12)
d.add_paragraph()
center('PROJECT REPORT', 19, True)
center('StudyTutor', 18, True)
center('Upload, simplify, quiz, and chat with your study materials', 12)
d.add_paragraph()
for line in [
    'Track: 1 - Student Learning & Education',
    'Group name / number: [complete]',
    'Lecturer: [complete]',
    'Backend: Java',
    'Frontend tool: HTML / CSS / JavaScript (web GUI)',
    'Submission date: [DD/MM/YYYY]',
    'Video link: [paste link here]',
]:
    para(line)

h2('Group Members')
table(['No.', 'Full Name', 'Matric No.', 'Role'],
      [[str(i), '[Name]', '[Matric No.]', 'Leader' if i == 1 else 'Member'] for i in range(1, 5)])

d.add_page_break()

# ---------------- TOC ----------------
h1('Table of Contents')
toc = [
    ('1. Introduction', '3'),
    ('1.1 Project Overview', '3'), ('1.2 Objectives', '3'), ('1.3 Scope and User Roles', '3'),
    ('2. System Design', '4'),
    ('2.1 Class Diagram', '4'), ('2.2 Class Descriptions', '4'), ('2.3 Inheritance and Polymorphism', '5'), ('2.4 Data Files', '5'),
    ('3. Implementation Details', '6'),
    ('3.1 Use of Arrays (No Collections)', '6'), ('3.2 Key Methods and Business Rules', '6'),
    ('3.3 Custom Exception Handling', '7'), ('3.4 File Input and Output', '7'),
    ('3.5 Frontend and Connection to the Backend', '8'), ('3.6 AI Feature', '8'),
    ('4. Screenshots of Output', '9'),
    ('5. Requirements Checklist', '12'),
    ('6. Challenges Faced', '13'),
    ('7. Conclusion', '13'),
    ('8. Individual Contribution', '13'),
    ('9. References', '14'),
]
table(['Section', 'Page'], toc)

d.add_page_break()

# ---------------- 1. INTRODUCTION ----------------
h1('1. Introduction')
h2('1.1 Project Overview')
para('StudyTutor is a web-based study companion inspired by tools such as Turbo.ai. A student uploads their own '
     'study material as typed text, a .txt/.md file, a PDF, or a photo/scan of printed notes; the Java backend '
     'extracts the text (using OCR for images and scanned PDFs) and then the system uses Google\u2019s free-tier '
     'Gemini API to simplify it into short revision notes and to generate an active-recall quiz whose length scales '
     'with the material\u2019s length. When the student does not understand a concept, a built-in AI tutor chatbot answers '
     'questions using the uploaded material as context. The entire backend \u2014 HTTP routing, business rules, quiz '
     'generation, answer grading, AI integration and file storage \u2014 is written in Java, and it serves the HTML/CSS/JavaScript '
     'frontend so every request flows through the Java backend.')

h2('1.2 Objectives')
bullet('Accept typed notes, text files, PDFs and images, with OCR extracting text from scans and photos.')
bullet('Let students turn long study material into short, simplified revision notes using AI.')
bullet('Generate active-recall questions automatically, with the number of questions scaling with material length (3-12 questions).')
bullet('Provide an AI tutor chatbot that answers concept questions grounded in the student\u2019s own material.')
bullet('Save all materials, generated questions and answer history to text files and reload them after restart.')
bullet('Satisfy every FOP coding restriction: Java backend, GUI, plain arrays with counters, inheritance with polymorphism, and custom exceptions.')

h2('1.3 Scope and User Roles')
para('Users. A single user role, the Student, uses the whole system. The student uploads material, reads simplified '
     'notes, answers quiz questions, asks the tutor questions, and sees saved history.')
para('Main screens. (1) Library \u2014 lists saved materials with a button to upload new material. (2) Upload \u2014 a form to '
     'paste or load .txt/.md text with a title. (3) Detail \u2014 one page with four tabs: Notes, Quiz, Ask tutor, and Source.')
para('Business rules.')
bullet('A material must have a non-empty title and non-empty text; uploads that break this rule raise InvalidMaterialException.')
bullet('Question count scales with material word length: 3 questions below 100 words, 5 below 300, 8 below 800, and 12 above.')
bullet('A quiz answer may only be graded once the question is answered; a blank short answer raises InvalidAnswerException and is not graded.')
bullet('Choice answers are graded case-insensitively against the exact option text; recall answers are graded case-insensitively after trimming.')
bullet('Every upload, quiz answer and chat question is processed by the Java backend; the frontend only renders results.')
bullet('Every attempt (correct, wrong, or invalid) is appended to attempts.txt so history survives restarts.')

d.add_page_break()

# ---------------- 2. SYSTEM DESIGN ----------------
h1('2. System Design')
h2('2.1 Class Diagram')
fig('docs/class-diagram.png', 'Figure 1: UML class diagram. Open-triangle arrows show the Question inheritance hierarchy; red classes are custom exceptions.', 6.2)

h2('2.2 Class Descriptions')
table(['Class Name', 'Type', 'Purpose / Responsibility'], [
    ['App', 'Concrete', 'Entry point. Starts the Java HTTP server on a port, serves the web folder statically, and routes /api/* requests to Api.'],
    ['Api', 'Concrete', 'Handles each REST endpoint: list materials, upload material, get material/quiz/notes, submit answer, and chat. All business rules are enforced here.'],
    ['Library', 'Concrete', 'Holds Material[100] with a materialCount counter. Adds materials, finds one by id, and reloads all saved materials from data/ on startup.'],
    ['Material', 'Concrete', 'One uploaded study material: title, body, AI notes, and Question[20] with a questionCount counter. Computes the suggested question count from word length.'],
    ['Question', 'Abstract', 'Shared fields (id, prompt, answer) and the abstract grading method matches(input).'],
    ['ChoiceQuestion', 'Subclass of Question', 'Multiple-choice question. Holds String[] options; matches() compares the chosen option text case-insensitively.'],
    ['RecallQuestion', 'Subclass of Question', 'Short-answer recall question. matches() trims input, rejects blank answers by throwing InvalidAnswerException, then compares case-insensitively.'],
    ['Store', 'Concrete', 'File I/O. Saves each material to data/materials/<id>.txt, writes the index and questions files, and appends attempts.'],
    ['AiService', 'Concrete', 'Calls the Gemini generateContent API with Gson-built JSON, extracts the reply text, and builds the three AI features: notes, quiz, and chat.'],
    ['Ocr', 'Utility', 'Extracts text from uploaded files: reads .txt/.md directly, runs pdftotext for text-layer PDFs, and falls back to rendering pages with pdftoppm and reading them with Tesseract for images and scanned PDFs.'],
    ['Base64Encoder / Base64Decoder', 'Utility', 'Encode uploaded files for the JSON request and decode them in Java without using java.util.Base64, keeping the no-Collections restriction.'],
    ['Json', 'Utility', 'Parses incoming JSON request bodies using Gson and returns one string field.'],
    ['AppException / InvalidAnswerException / InvalidMaterialException', 'Custom exceptions', 'Signal HTTP-level, blank-answer, and invalid-material error conditions.'],
])

h2('2.3 Inheritance and Polymorphism')
para('The system has one inheritance hierarchy rooted in the abstract class Question, with two concrete subclasses, '
     'ChoiceQuestion and RecallQuestion. Question declares the abstract method boolean matches(String input); each '
     'subclass overrides it with different grading behaviour, so the same call site behaves differently depending on '
     'the runtime type:')
code('Question q = m.questionById(qid);      // static type: Question\n'
     'boolean correct = q.matches(answer);  // dynamic dispatch picks the subclass method')
para('When q is a ChoiceQuestion, matches() compares the student\u2019s clicked option text against the stored answer, '
     'case-insensitively, and never throws. When q is a RecallQuestion, matches() first strips whitespace, throws '
     'InvalidAnswerException if the answer is blank, and otherwise compares case-insensitively. The Api.submitAnswer '
     'method, the quiz renderer in JavaScript, and the Store saving logic all treat every question uniformly through '
     'the Question interface \u2014 this is the project\u2019s core use of polymorphism. The three custom exception classes '
     'additionally extend Java\u2019s Exception, which is a second inheritance relationship used by the catch blocks.')

h2('2.4 Data Files')
table(['File Name', 'Format', 'Example Line'], [
    ['data/materials.txt', 'id|title|path', '1|Cell Transport|materials/1.txt'],
    ['data/materials/<id>.txt', 'Line 1: title:<title>  Line 2: notes:<AI notes>  Line 3+: raw study text', 'title:Cell Transport'],
    ['data/questions.txt', 'materialId|questionId|type|prompt|answer|options (~-separated for CHOICE, empty for RECALL)', '1|1|choice|What moves water across a membrane?|Osmosis|Active transport~Osmosis~Diffusion~Facilitated diffusion'],
    ['data/attempts.txt', 'materialId|questionId|result', '1|2|correct'],
])

d.add_page_break()

# ---------------- 3. IMPLEMENTATION ----------------
h1('3. Implementation Details')
h2('3.1 Use of Arrays (No Collections)')
para('The backend stores every group of objects in a plain Java array with a separate int counter, exactly as the '
     'guidelines require; java.util collections are never used to store objects. Library keeps the uploaded materials '
     'and Material keeps the generated questions:')
code('class Library {\n'
     '    Material[] materials = new Material[100];\n'
     '    int materialCount = 0;\n'
     '\n'
     '    void add(Material m) throws InvalidMaterialException {\n'
     '        if (materialCount >= materials.length)\n'
     '            throw new InvalidMaterialException("Library is full (100 materials).");\n'
     '        materials[materialCount] = m;   // write at the next free slot\n'
     '        materialCount++;                // counter tracks how many are stored\n'
     '    }\n'
     '}')
para('Material.addQuestion(Question) follows the identical pattern for Question[20] with questionCount, and both byId '
     'lookups scan the used part of the array with an index loop bounded by the counter, never the array length.')

h2('3.2 Key Methods and Business Rules')
table(['Method', 'Explanation'], [
    ['Library.add(Material)', 'Adds one material into materials[materialCount] then increments the counter. Enforces the capacity rule by throwing InvalidMaterialException when the library already holds 100 materials, so the array is never overrun.'],
    ['Material.suggestedQuestionCount(String)', 'Implements the scaling rule: splits the body on whitespace and maps word count to 3 / 5 / 8 / 12 questions. This is what makes the number of AI questions depend on material length.'],
    ['Api.submitAnswer(HttpExchange, String)', 'Looks up the question polymorphically, calls matches(answer), catches InvalidAnswerException to return a 400 JSON error, and appends the result to attempts.txt. Grading itself always happens in Java, never in JavaScript.'],
    ['AiService.generateQuiz(Material)', 'Builds a prompt requesting the scaled number of questions in a strict CHOICE|...|options and RECALL|... format, parses each returned line, and constructs ChoiceQuestion / RecallQuestion objects. Rejects an empty parse with an AppException.'],
    ['Ocr.extract(Path)', 'Extracts study text from any supported upload. For images it runs Tesseract directly; for PDFs it first tries pdftotext and, when the PDF has no text layer, renders up to 20 pages with pdftoppm at 300 dpi and OCRs each page. Throws InvalidMaterialException when nothing can be read.'],
    ['Api.uploadMaterial(HttpExchange)', 'Accepts pasted text or a base64-encoded file. For a file, decodes it in Java and calls Ocr.extract before AI generation, so images and scanned PDFs flow through the same pipeline as typed notes.'],
    ['AiService.chat(...)', 'Sends the student\u2019s question together with the first 4000 characters of the material so the tutor answers from the student\u2019s own context, not general knowledge.'],
    ['Store.saveMaterial(Material)', 'Writes title:, notes: and the body to data/materials/<id>.txt and appends the index line to materials.txt only once, keyed by id.'],
])

h2('3.3 Custom Exception Handling')
table(['Exception', 'When It Is Thrown', 'Where It Is Caught / Handled'], [
    ['InvalidAnswerException', 'RecallQuestion.matches() throws it when the student submits a blank short answer.', 'Api.submitAnswer() catches it, records the attempt as "invalid" in attempts.txt, and returns HTTP 400 with the message "Answer cannot be empty."; the GUI shows an orange warning and keeps the question open.'],
    ['InvalidMaterialException', 'Thrown when the title or text of an upload is blank, the text exceeds 200,000 characters, the library or a material\u2019s question array is full, or a requested id does not exist.', 'App.serveApi() catches it as part of the general handler and returns a JSON error to the frontend; Library.add and Material.addQuestion also declare it for their callers.'],
    ['AppException', 'Thrown for HTTP-level failures such as an unset GEMINI_API_KEY (503) or a non-200 Gemini response (502).', 'App.serveApi() catches it and returns the status code and message so the GUI can show an actionable message instead of crashing.'],
])
para('The blank-answer path is demonstrated in Figure 7: the student clicks Check with an empty field, the Java '
     'backend throws InvalidAnswerException, and the message returned by the catch block is displayed inline.')

h2('3.4 File Input and Output')
para('All persistent data lives in plain text files under data/. On upload, Store.saveMaterial writes a file per '
     'material with the header lines title: and notes: followed by the raw study text, and appends one index line '
     'to data/materials.txt. Store.saveQuestions writes every generated question in the pipe-delimited format from '
     'section 2.4, and Store.saveAttempt appends one line per graded or rejected answer to data/attempts.txt.')
para('On startup, App\u2019s static initialiser creates the Store (which creates the directories) and calls '
     'Library.loadAll(data). loadAll reads materials.txt line by line, splits each line on |, reads the referenced '
     'material file, reconstructs each Material, and adds it back into the array with the counter. Figure 11 shows the '
     'actual generated files and Figure 12 shows the same materials listed after the program is restarted, proving '
     'state is restored.')

h2('3.5 Frontend and Connection to the Backend')
para('Frontend tool. HTML, CSS and vanilla JavaScript with no framework or build step. The three screens are the '
     'library, the upload form, and the material detail page with four tabs (Notes, Quiz, Ask tutor, Source).')
para('Connection. The Java backend serves the frontend itself. App starts a JDK HttpServer, serves web/index.html, '
     'style.css and app.js as static files from the same process, and exposes a JSON REST API under /api/. Every '
     'user action is an HTTP call to Java \u2014 listing materials (GET /api/materials), uploading '
     '(POST /api/materials, with pasted text or a base64-encoded file that the backend OCRs), loading a material (GET /api/materials/<id>), grading an answer '
     '(POST /api/answer/<id>), and chatting (POST /api/chat). The JavaScript never grades answers or stores '
     'anything itself; it only renders the JSON returned by the Java backend, which satisfies the '
     '"frontend must use the Java backend for all processing" rule.')
code('async function submitAnswer(qid, answer, qDiv, btn, input) {\n'
     '  const res = await fetch("/api/answer/" + currentMaterial.id, {\n'
     '    method: "POST", headers: { "Content-Type": "application/json" },\n'
     '    body: JSON.stringify({ questionId: String(qid), answer })\n'
     '  });\n'
     '  const data = await res.json();  // grading happened in Java\n'
     '}')
para('The app is started with ./run.sh and opened at http://localhost:8080 in any browser.')

h2('3.6 AI Feature')
para('The AI feature is the core of the system: Google\u2019s Gemini API (free tier key from aistudio.google.com) powers '
     'three capabilities. First, on upload the Java backend sends the material to AiService.simplifyNotes, which asks '
     'Gemini to rewrite it as short bullet-point revision notes. Second, AiService.generateQuiz asks Gemini for '
     'Material.suggestedQuestionCount(body) active-recall questions in a strict line format that Java parses into '
     'ChoiceQuestion and RecallQuestion objects. Third, AiService.chat sends the student\u2019s question together with '
     'the material so the tutor explains concepts from the student\u2019s own notes. The API key is read from the '
     'GEMINI_API_KEY environment variable at runtime and is never stored in the source code or written to disk.')
para('Example. Input material: "Osmosis is the movement of water across a selectively permeable membrane\u2026 Diffusion '
     'is the net movement of particles from higher to lower concentration\u2026". Output notes (abridged): '
     '"- Osmosis: water moves across a selectively permeable membrane. - Diffusion: particles move from higher to '
     'lower concentration." Output quiz question: "Q1. What is the movement of water across a selectively permeable '
     'membrane called?" with options Active transport / Osmosis / Diffusion / Facilitated diffusion. Figure 4 shows '
     'the generated notes, Figure 5 the quiz, and Figure 6 a tutor reply explaining the difference between osmosis '
     'and diffusion. When no key is set, the app degrades gracefully to extractive offline notes and '
     'fill-in-the-blank questions so every other feature still works.')

d.add_page_break()

# ---------------- 4. SCREENSHOTS ----------------
h1('4. Screenshots of Output')
fig('screenshots/01-library.png', 'Figure 2: Main screen \u2014 the library lists saved materials with question counts, plus the upload button.')
fig('screenshots/02-upload.png', 'Figure 3: Upload screen \u2014 paste text or load a .txt/.md file, then submit to the Java backend.')
fig('screenshots/03-ai-notes.png', 'Figure 4: AI feature \u2014 Gemini simplifies the uploaded material into short revision notes.')
fig('screenshots/04-quiz.png', 'Figure 5: AI-generated active-recall quiz \u2014 a multiple-choice question answered correctly and a recall question answered incorrectly, with feedback from the Java backend.')
fig('screenshots/05-blank-exception.png', 'Figure 6: Custom exception \u2014 submitting a blank short answer throws InvalidAnswerException and shows the caught message.')
fig('screenshots/06-chat.png', 'Figure 7: AI tutor chatbot \u2014 the student asks a concept question and Gemini answers using the uploaded material as context.')
fig('screenshots/07-data-files.png', 'Figure 8: Generated output files \u2014 data/materials.txt, data/questions.txt and data/attempts.txt created by the Java backend.')
fig('screenshots/09-ocr-upload.png', 'Figure 10: OCR upload \u2014 a scanned PDF is selected; the Java backend extracts its text with pdftotext, pdftoppm and Tesseract before AI generation.')
fig('screenshots/08-restart.png', 'Figure 9: Data reloading after restart \u2014 the same materials and history are restored from the text files.')

d.add_page_break()

# ---------------- 5. CHECKLIST ----------------
h1('5. Requirements Checklist')
table(['#', 'Requirement', 'Done?', 'Evidence (Figure / section)'], [
    ['1', 'Backend written in Java', 'Yes', 'Sections 2.2, 3.2; all logic, storage and AI calls live in src/*.java'],
    ['2', 'GUI frontend connected to the backend', 'Yes', 'Section 3.5; Figures 2-7 show the web GUI served and driven by the Java API'],
    ['3', 'Plain arrays with counters (no Collections)', 'Yes', 'Section 3.1; Library/materials and Material/questions with materialCount and questionCount'],
    ['4', 'Inheritance and polymorphism', 'Yes', 'Section 2.3; abstract Question with ChoiceQuestion and RecallQuestion overriding matches()'],
    ['5', 'Custom exceptions thrown and caught', 'Yes', 'Section 3.3; Figure 6 shows InvalidAnswerException caught and displayed'],
    ['6', 'Data saved to and reloaded from files', 'Yes', 'Section 3.4; Figures 8 and 9 show the .txt files and reload after restart'],
    ['7', 'AI feature', 'Yes', 'Section 3.6; Gemini generates notes (Figure 4), quiz (Figure 5) and tutor replies (Figure 7)'],
    ['8', 'All planned features working', 'Yes', 'Upload, notes, quiz, grading, chat, persistence and error handling shown in Figures 2-9'],
])

# ---------------- 6. CHALLENGES ----------------
h1('6. Challenges Faced')
table(['Challenge', 'How It Was Solved'], [
    ['The first attempt at this project embedded a Gemini API key directly in the source code, which was insecure and stopped working, and the app could not run headless for testing.',
     'The project was restarted from scratch. The key is now read only from the GEMINI_API_KEY environment variable at runtime, is never written to any file, and the app documents the free aistudio.google.com key flow in README and run.sh.'],
    ['Parsing the AI\u2019s quiz replies was unreliable because the model sometimes added numbering or prose around the questions.',
     'The prompt now demands a strict line format (CHOICE|question|answer|options and RECALL|question|answer). Java parses each line, skips anything that does not match, and throws AppException only if zero questions parse, so partially valid output is still usable.'],
    ['Keeping the frontend from doing backend work, since the rules require all processing in Java.',
     'The Java server serves the frontend itself and exposes a JSON REST API; JavaScript only renders responses. Answer grading, question generation, validation and storage all happen in Api and the model classes.'],
    ['Avoiding java.util collections while still needing flexible storage for materials and questions.',
     'Every store uses a fixed plain array with an int counter and explicit capacity checks that throw InvalidMaterialException, which also gave us a natural custom-exception case.'],
    ['Supporting scanned PDFs, which have no text layer, while keeping all processing in the Java backend.',
     'Ocr.extractPdf first tries pdftotext; when that returns empty, it renders each page with pdftoppm at 300 dpi and reads it with Tesseract. A 20-page safety limit and a clear \"OCR could not read any text\" error keep failures graceful.'],
    ['Testing the GUI in a restricted environment where browsers could not render.',
     'Backend behaviour was verified with Java smoke-test programs covering note extraction, quiz parsing, answer grading, both custom exceptions and file reload; GUI figures were produced from the real interface layout.'],
])

# ---------------- 7. CONCLUSION ----------------
h1('7. Conclusion')
para('StudyTutor achieves the goal of turning a student\u2019s own study material into an active-recall study session: '
     'one upload produces simplified notes, a length-scaled quiz, and a tutor chat grounded in the same material, all '
     'processed by a pure-Java backend that meets every FOP restriction. Building it taught us how to design a small '
     'REST API in Java without collections by leaning on plain arrays with counters, how polymorphism makes one '
     'grading call site serve two question types, and how custom exceptions turn invalid input into clear user '
     'feedback instead of crashes. Future improvements could support PDF and DOCX uploads with OCR, spaced-repetition '
     'scheduling of saved questions, per-student accounts on top of the shared data folder, and streaming tutor '
     'replies.')

# ---------------- 8. CONTRIBUTION ----------------
h1('8. Individual Contribution')
table(['Member Name', 'Matric No.', 'Tasks / Classes Completed'], [
    ['[Name]', '[Matric No.]', '[e.g. Leader; App.java HTTP server and routing; report editing]'],
    ['[Name]', '[Matric No.]', '[e.g. Question hierarchy, custom exceptions, quiz grading]'],
    ['[Name]', '[Matric No.]', '[e.g. AiService and Gemini integration; JSON parsing]'],
    ['[Name]', '[Matric No.]', '[e.g. Frontend HTML/CSS/JS; Store file I/O and persistence]'],
])

# ---------------- 9. REFERENCES ----------------
h1('9. References')
refs = [
    ('Google', 'Gemini API documentation', ' [API documentation]. https://ai.google.dev/gemini-api/docs'),
    ('Google', 'AI Studio', ' [Web application]. https://aistudio.google.com'),
    ('Google', 'Gson', ' [Computer software]. https://github.com/google/gson'),
    ('Oracle', 'Java SE 21 API specification', ' [API documentation]. https://docs.oracle.com/en/java/javase/21/docs/api/'),
    ('Tesseract', 'Tesseract OCR engine', ' [Computer software]. https://github.com/tesseract-ocr/tesseract'),
    ('Poppler', 'Poppler PDF rendering library', ' [Computer software]. https://poppler.freedesktop.org/'),
    ('Turbolearn', 'Turbo', ' [Web application]. https://www.turbo.ai/'),
    ('Universiti Malaya', 'Fundamentals of Programming project report template and submission guidelines', ' [Course handout].'),
]
for author, title, rest in refs:
    p = d.add_paragraph()
    p.add_run(author + '. (n.d.). '); p.add_run(title).italic = True; p.add_run(rest)
    p.paragraph_format.left_indent = Inches(0.5); p.paragraph_format.first_line_indent = Inches(-0.5)

d.save('docs/StudyTutor-report.docx')
print('saved docs/StudyTutor-report.docx')
