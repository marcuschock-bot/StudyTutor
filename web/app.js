const $ = id => document.getElementById(id);
let currentMaterial = null;
let answers = {};

function show(view) {
  for (const s of ["library", "upload", "detail"]) $(s).hidden = s !== view;
}

async function loadLibrary() {
  try {
  const res = await fetch("/api/materials");
  const list = await res.json();
  const box = $("materialList");
  box.innerHTML = "";
  for (const m of list) {
    const card = document.createElement("div");
    card.className = "card";
    card.innerHTML = '<div><div class="card-title"></div><div class="card-meta"></div></div><button>Open</button>';
    card.querySelector(".card-title").textContent = m.title;
    card.querySelector(".card-meta").textContent =
      (m.hasNotes ? "Notes ready - " : "No notes - ") + m.questionCount + " questions";
    card.querySelector("button").onclick = () => openMaterial(m.id);
    box.appendChild(card);
  }
  } catch (e) {
    $("materialList").innerHTML = "<div class='card'><div class='card-title'>Could not load materials</div><div class='card-meta'>" + e.message + "</div></div>";
  }
}

$("uploadBtn").onclick = () => { show("upload"); $("uploadStatus").textContent = ""; };
$("backBtn").onclick = () => show("library");
$("backToLib").onclick = () => show("library");
let activeRead = null;
let suggestedTitle = "";
$("file").onchange = async e => {
  if (activeRead) activeRead.abort();
  const reader = new AbortController();
  activeRead = reader;
  const file = e.target.files[0];
  const input = $("text");
  const status = $("uploadStatus");
  input.value = "";
  input.readOnly = !!file;
  $("submitUpload").disabled = !!file;
  status.textContent = "";
  if (!file) { activeRead = null; return; }
  if (!$("title").value || $("title").value === suggestedTitle) {
    suggestedTitle = file.name.replace(/\.[^.]+$/, "");
    $("title").value = suggestedTitle;
  }
  const ext = file.name.split(".").pop().toLowerCase();
  status.textContent = "Reading " + file.name + "… Scanned pages may take longer.";
  try {
    if (file.size > 50000000) throw new Error("File exceeds 50 MB.");
    let text;
    if (["txt", "md", "markdown"].includes(ext)) {
      text = await file.text();
    } else {
      const response = await fetch("/api/extract/" + encodeURIComponent(ext), {
        method: "POST", body: file, signal: reader.signal
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || "Could not read the file.");
      text = data.text;
    }
    if (reader !== activeRead) return;
    input.value = text;
    status.textContent = "Text ready. Review or edit it before generating notes.";
  } catch (err) {
    if (reader === activeRead) status.textContent = "Error: " + err.message;
  } finally {
    if (reader === activeRead) {
      input.readOnly = false;
      $("submitUpload").disabled = false;
      activeRead = null;
    }
  }
};

$("submitUpload").onclick = async () => {
  const title = $("title").value.trim();
  const text = $("text").value.trim();
  if (!title) { $("uploadStatus").textContent = "Please enter a title."; return; }
  if (!text) { $("uploadStatus").textContent = "Please paste or load your study material."; return; }
  const payload = { title, text };
  const submitBtn = $("submitUpload");
  submitBtn.disabled = true;
  submitBtn.textContent = "Working...";
  $("uploadStatus").textContent = "Generating notes and quiz…";
  startProgressPolling();
  try {
    const res = await fetch("/api/materials", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Upload failed");
    stopProgressPolling();
    submitBtn.disabled = false;
    submitBtn.textContent = "Generate notes and quiz";
    $("uploadStatus").textContent = "";
    $("title").value = ""; $("text").value = ""; $("file").value = "";
    suggestedTitle = "";
    await loadLibrary();
    openMaterial(data.id);
  } catch (e) {
    stopProgressPolling();
    submitBtn.disabled = false;
    submitBtn.textContent = "Generate notes and quiz";
    $("uploadStatus").textContent = "Error: " + e.message;
  }
};

let progressTimer = null;
function startProgressPolling() {
  stopProgressPolling();
  progressTimer = setInterval(async () => {
    try {
      const r = await fetch("/api/progress");
      const d = await r.json();
      if (d.status && d.status !== "Idle") $("uploadStatus").textContent = d.status;
    } catch (e) {}
  }, 1000);
}
function stopProgressPolling() {
  if (progressTimer) { clearInterval(progressTimer); progressTimer = null; }
}

$("deleteMaterial").onclick = async () => {
  const material = currentMaterial;
  if (!material || !confirm("Delete “" + material.title + "” and its notes, quiz, and attempts?")) return;
  const button = $("deleteMaterial");
  button.disabled = true;
  $("deleteStatus").textContent = "";
  try {
    const response = await fetch("/api/materials/" + material.id, { method: "DELETE" });
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || "Could not delete material.");
    if (currentMaterial === material) {
      currentMaterial = null;
      show("library");
    }
    await loadLibrary();
  } catch (error) {
    $("deleteStatus").textContent = error.message;
  } finally {
    button.disabled = false;
  }
};

async function openMaterial(id) {
  const res = await fetch("/api/materials/" + id);
  currentMaterial = await res.json();
  answers = {};
  $("deleteStatus").textContent = "";
  $("detailTitle").textContent = currentMaterial.title;
  renderNotes(currentMaterial.notes);
  $("exportNotes").href = "/api/export-notes/" + currentMaterial.id;
  $("source").textContent = currentMaterial.body;
  renderQuiz();
  $("chatLog").innerHTML = "";
  show("detail");
}

for (const tab of document.querySelectorAll(".tab")) {
  tab.onclick = () => {
    for (const t of document.querySelectorAll(".tab")) t.classList.remove("active");
    tab.classList.add("active");
    for (const p of document.querySelectorAll(".tabpane")) p.hidden = true;
    $("tab-" + tab.dataset.tab).hidden = false;
  };
}

function renderNotes(notes) {
  const box = $("notes");
  box.replaceChildren();
  let list;
  for (const raw of (notes || "No notes generated yet.").split("\n")) {
    const line = raw.trim();
    if (!line || /^(?:```|~~~)/.test(line) || /^([-*_])(?:\s*\1){2,}$/.test(line)) {
      list = null;
      continue;
    }
    const heading = line.match(/^#{1,6}\s+(.+?)\s*#*$/);
    const bullet = line.match(/^[-*+]\s+(.+)$/);
    const numbered = line.match(/^(\d+)[.)]\s+(.+)$/);
    let element;
    if (bullet || numbered) {
      const tag = bullet ? "UL" : "OL";
      if (!list || list.tagName !== tag) {
        list = document.createElement(tag.toLowerCase());
        if (numbered) list.start = Number(numbered[1]);
        box.append(list);
      }
      element = document.createElement("li");
      list.append(element);
    } else {
      list = null;
      element = document.createElement(heading ? "h3" : "div");
      box.append(element);
    }
    const content = heading?.[1] ?? bullet?.[1] ?? numbered?.[2] ?? line;
    element.textContent = content
      .replace(/\*\*([^*]+)\*\*|__([^_]+)__/g, (_, stars, underscores) => stars ?? underscores)
      .replace(/(^|\s)[*_]([^*_]+)[*_](?=\s|[.,!?;:]|$)/g, "$1$2")
      .replace(/`([^`]+)`/g, "$1");
  }
}

$("rebuildNotes").onclick = async () => {
  const id = currentMaterial.id;
  const status = $("notesStatus");
  $("rebuildNotes").disabled = true;
  status.textContent = "Rebuilding notes from the full source…";
  try {
    const res = await fetch("/api/rebuild-notes/" + id, {method: "POST"});
    const data = await res.json();
    if (!res.ok) throw new Error(data.error || "Could not rebuild notes.");
    if (currentMaterial.id === id) renderNotes(currentMaterial.notes = data.notes);
    status.textContent = "Notes rebuilt.";
  } catch (err) { status.textContent = err.message; }
  finally { $("rebuildNotes").disabled = false; }
};

$("rebuildQuiz").onclick = async () => {
  const id = currentMaterial.id;
  $("rebuildQuiz").disabled = true;
  $("quizStatus").textContent = "Building shorter questions…";
  try {
    const res = await fetch("/api/rebuild-quiz/" + id, { method: "POST" });
    if (!res.ok) throw new Error((await res.json()).error || "Could not rebuild quiz.");
    if (currentMaterial.id === id) await openMaterial(id);
    $("quizStatus").textContent = "Quiz rebuilt.";
  } catch (err) { $("quizStatus").textContent = err.message; }
  finally { $("rebuildQuiz").disabled = false; }
};

function renderQuiz() {
  const box = $("quizList");
  box.innerHTML = "";
  let correct = 0, answered = 0;
  for (const q of currentMaterial.questions) {
    const div = document.createElement("div");
    div.className = "q";
    const prompt = document.createElement("div");
    prompt.className = "q-prompt";
    prompt.textContent = "Q" + q.id + ". " + q.prompt;
    div.appendChild(prompt);
    if (q.type === "choice") {
      const opts = document.createElement("div");
      opts.className = "q-options";
      for (const o of q.options) {
        const b = document.createElement("button");
        b.className = "q-option";
        b.textContent = o;
        b.onclick = () => submitAnswer(q.id, o, div, b);
        opts.appendChild(b);
      }
      div.appendChild(opts);
    } else {
      const form = document.createElement("form");
      form.style.cssText = "display:flex;gap:8px";
      const inp = document.createElement("input");
      inp.type = "text"; inp.placeholder = "Your answer";
      const btn = document.createElement("button");
      btn.type = "submit"; btn.textContent = "Check"; btn.className = "primary";
      form.onsubmit = e => { e.preventDefault(); submitAnswer(q.id, inp.value, div, null, inp); };
      form.append(inp, btn);
      div.appendChild(form);
    }
    box.appendChild(div);
  }
  if (!currentMaterial.questions.length) {
    box.textContent = "No clear questions could be generated. Add explicit terms and definitions to your notes, or rebuild with AI configured.";
  }
  $("score").textContent = "";
}

async function submitAnswer(qid, answer, qDiv, btn, input) {
  const buttons = qDiv.querySelectorAll("button");
  if ([...buttons].some(button => button.disabled)) return;
  buttons.forEach(button => button.disabled = true);
  try {
  const res = await fetch("/api/answer/" + currentMaterial.id, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ questionId: String(qid), answer })
  });
  const data = await res.json();
  const result = document.createElement("div");
  result.className = "q-result " + (res.ok ? (data.correct ? "correct" : "wrong") : "invalid");
  if (res.ok) {
    result.textContent = (data.correct ? "Correct! " : "Not quite. The answer is: " + data.answer);
    if (btn) btn.classList.add("selected");
  } else {
    result.textContent = data.error || "Invalid answer";
  }
  const old = qDiv.querySelector(".q-result");
  if (old) old.remove();
  qDiv.appendChild(result);
  if (res.ok) {
    if (input) input.disabled = true;
    return;
  }
  buttons.forEach(button => button.disabled = false);
  } catch (error) {
    buttons.forEach(button => button.disabled = false);
    $("quizStatus").textContent = "Could not check that answer. Try again.";
  }
}

$("chatForm").onsubmit = async e => {
  e.preventDefault();
  const q = $("chatInput").value.trim();
  if (!q) return;
  addMsg(q, "user");
  $("chatInput").value = "";
  $("chatInput").disabled = true;
  const thinking = addMsg("Thinking...", "ai");
  const thinkStart = Date.now();
  const thinkTimer = setInterval(() => {
    const secs = Math.round((Date.now() - thinkStart) / 1000);
    thinking.textContent = "Thinking... " + secs + "s";
  }, 1000);
  try {
    const res = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        materialId: currentMaterial ? String(currentMaterial.id) : "",
        question: q
      })
    });
    let data;
    try { data = await res.json(); }
    catch (parseErr) { throw new Error("Server returned an invalid response (HTTP " + res.status + ")"); }
    if (!res.ok) throw new Error(data.error || "Chat failed (HTTP " + res.status + ")");
    if (!data.reply || !data.reply.trim()) throw new Error("AI returned an empty reply");
    thinking.textContent = data.reply;
  } catch (err) {
    thinking.textContent = "Error: " + err.message;
    thinking.classList.add("error");
  } finally {
    clearInterval(thinkTimer);
    $("chatInput").disabled = false;
    $("chatInput").focus();
  }
};

function addMsg(text, who) {
  const div = document.createElement("div");
  div.className = "msg " + who;
  div.textContent = text;
  $("chatLog").appendChild(div);
  $("chatLog").scrollTop = 999999;
  return div;
}

async function checkAiStatus() {
  try {
    const res = await fetch("/api/ai-status");
    const data = await res.json();
    $("aiStatus").textContent = data.available
      ? "AI provider configured for notes, quizzes, and tutor chat."
      : "No AI key configured. Uploads fall back to offline mode; AI chat is unavailable. Set the key and restart.";
  } catch (e) {
    $("aiStatus").textContent = "";
  }
}
loadLibrary();
checkAiStatus();
