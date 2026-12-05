# StudyTutor teammate setup

1. Extract the whole submission ZIP. Install Java 21 or later. For PDF or image
   import, install Poppler and Tesseract with English language data and put them
   on PATH. Typed notes work without those tools.
2. Get your own key from https://openrouter.ai/keys or https://aistudio.google.com/apikey.
   In the extracted project folder, copy .env.example to a file named exactly
   .env. On Windows, enable file extensions so it does not end in .txt.
3. Open .env in a text editor and use one setting per line:

       OPENROUTER_API_KEY=your_own_openrouter_key
       OPENROUTER_MODEL=openrouter/free
       GEMINI_API_KEY=

   To enable Gemini fallback, fill in GEMINI_API_KEY with your own key. If you
   only have Gemini, leave OPENROUTER_API_KEY blank. Keep .env private.
4. Open a terminal in the extracted folder. Compile the Java backend:

   Linux or macOS:

       mkdir -p build
       javac -encoding UTF-8 -cp lib/gson-2.13.2.jar -d build src/*.java
       bash run.sh 3000

   Windows Command Prompt:

       if not exist build mkdir build
       javac -encoding UTF-8 -cp lib\gson-2.13.2.jar -d build src\*.java
       run.bat 3000

5. Open http://localhost:3000. Upload a sample file, review the extracted text,
   generate notes, and try a quiz and Ask Tutor. Restart the server after changing
   configuration. Environment variables take precedence over .env.

The keys belong on the machine hosting the Java backend. If you are only
visiting somebody else's hosted instance, you use that host's configuration.
The web page has no API key field. Without keys, StudyTutor preserves uploaded
text and can generate practice questions from clearly labelled definitions.
