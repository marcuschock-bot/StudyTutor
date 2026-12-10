# StudyTutor

StudyTutor is a small TurboLearn-inspired study app for the Fundamentals of Programming Track 1 project. Upload a PDF, image or notes, review the extracted text, and turn it into a study notebook and quiz. Ask Tutor finds a passage in the material you opened. **Download notes (.md)** saves your notebook for offline reading or editing.

## What you need

| Tool | Why |
| --- | --- |
| **JDK 21 or newer** | Compiles and runs the Java backend. |
| **A browser** | Opens the HTML/CSS/JavaScript interface locally. |
| **Poppler and Tesseract with English data** | Reads PDF text and OCRs scanned pages and images. Pasted notes work without these tools. |
| **An OpenRouter or Gemini API key** | Enables AI features. OpenRouter is tried first when configured. |

Gson is bundled. The app stores materials, questions and attempts in text files. You can run it locally without a database, Node.js, Python or a hosting account.

## Get started

1. On GitHub, choose **Code → Download ZIP**, or extract the submission ZIP. Open the extracted folder containing `src` and `run.sh`.
2. Install a [JDK 21+](https://adoptium.net/) and check `java -version` and `javac -version`.
3. For PDF and image import, install both OCR tools and check `pdftotext -v`, `pdftoppm -v`, and `tesseract --list-langs`. The language list should include `eng`.

   - **macOS with Homebrew:** `brew install poppler tesseract`
   - **Ubuntu or Debian:** `sudo apt install poppler-utils tesseract-ocr`
   - **Arch or Omarchy:** `sudo pacman -S poppler tesseract tesseract-data-eng`
   - **Windows:** Follow the [Poppler project’s Windows binary link](https://poppler.freedesktop.org/) and the [Tesseract installation instructions](https://tesseract-ocr.github.io/tessdoc/Installation.html), then add both executable folders to PATH. Open a new Command Prompt to check.

4. Copy `.env.example` to **.env** beside the launch scripts. On Windows, enable file extensions to avoid creating `.env.txt`. Paste your own key from [OpenRouter](https://openrouter.ai/keys), or get one from [Google AI Studio](https://aistudio.google.com/apikey).

   ```dotenv
   OPENROUTER_API_KEY=your_own_key_here
   OPENROUTER_MODEL=openrouter/free
   GEMINI_API_KEY=
   ```

   Fill in Gemini only if you use it. With both keys configured, Gemini can take over when OpenRouter fails. Keep `.env` private. Existing environment variables override the file. Only the computer running the Java server needs a key.
   If your account supports a dedicated notes model, set `OPENROUTER_NOTES_MODEL` to its OpenRouter model ID.

5. In the project folder, compile and start the server.

   **Windows Command Prompt**

   ```bat
   if not exist build mkdir build
   javac -encoding UTF-8 -cp lib\gson-2.13.2.jar -d build src\*.java
   run.bat 3000
   ```

   **macOS or Linux**

   ```sh
   mkdir -p build
   javac -encoding UTF-8 -cp lib/gson-2.13.2.jar -d build src/*.java
   bash run.sh 3000
   ```

6. Open **http://localhost:3000**. Keep the terminal open while using the app. Press **Ctrl+C** there to stop it.

## Try it

1. Upload a PDF or paste notes. Review and correct the editable preview, especially columns and scanned labels.
2. Generate notes and a quiz. **Rebuild notes** and **Rebuild quiz** refresh saved material, independently. Longer PDFs may take several minutes.
3. Open **Ask tutor** from the material page and ask a question covered by the source. If it cannot verify a supporting passage, it says so.
4. Download the notebook as Markdown or reopen the app to check saved quizzes and source text.
5. To remove an item from your library, open it and choose **Delete material**. Confirm to remove its notes, quiz and attempts.

## Architecture

The Java HTTP server serves the web UI and handles OCR orchestration, note generation, provider fallback, grading, Markdown download and persistence. The browser submits requests and displays results. Questions use a plain array and counter, with choice and recall subclasses and custom exceptions for invalid input. PDF text and OCR run on the host through Poppler and Tesseract. The structured notebook interaction was inspired by NoteCraft-AI and implemented here in Java.

See [TEAM_SETUP.md](TEAM_SETUP.md) for the short teammate handoff.

## Hosted demo

[Open StudyTutor on Vercel](https://studytutor.vercel.app). Each browser profile opens its own library using a persistent cookie. For an offline quiz, paste a term and its definition on each line, separated by a colon. Run locally with your own API key for Ask Tutor.

The Dockerfile runs the Java server with Poppler and Tesseract. Mount a persistent
volume at `/app/data` writable by UID 10001, and run one instance. The server
listens on `PORT` (default 8080). Check `/api/health` after deployment.
For multi-user HTTPS hosting set STUDYTUTOR_PRIVATE_LIBRARIES=1. Libraries are stored separately under data/browsers. Previous shared files stay on disk without public access. Clearing the cookie loses access. Devices do not sync.

The Vercel deployment serves the static interface from `web/`. The API bridge
resumes the named persistent Vercel Sandbox `studytutor-library` and forwards
requests to the Java server on port 8080. The sandbox contains the JDK, Poppler,
Tesseract and the compiled project under `/vercel/studytutor`. After updating
Java source, update and recompile that checkout before restarting the server.
Vercel snapshots the demo library between sessions; snapshot retention and
hosting quotas apply. The public demo starts with provider keys unset.
