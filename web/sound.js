// Short original cues. Audio starts only after a user gesture.
const soundButton = document.getElementById("soundToggle");
let audio;
let soundEnabled = true;
try {
  soundEnabled = localStorage.getItem("studytutor.sound") !== "off";
} catch { /* Private browsing can disable preference storage. */ }

function updateSoundButton() {
  soundButton.setAttribute("aria-pressed", String(soundEnabled));
  soundButton.title = soundEnabled ? "Mute sound effects" : "Enable sound effects";
}
updateSoundButton();

const cues = {
  navigate: [420, 620],
  correct: [494, 659, 880],
  retry: [330, 277]
};

async function playStudyCue(name) {
  if (!soundEnabled || !window.AudioContext) return;
  try {
    audio ??= new AudioContext();
    if (audio.state === "suspended") await audio.resume();
    if (!soundEnabled || audio.state !== "running") return;
    const start = audio.currentTime;
    const step = name === "navigate" ? 0.035 : 0.082;
    cues[name].forEach((frequency, index) => {
      const tone = audio.createOscillator();
      const volume = audio.createGain();
      const time = start + index * step;
      tone.type = "triangle";
      tone.frequency.value = frequency;
      volume.gain.setValueAtTime(0, time);
      volume.gain.linearRampToValueAtTime(0.07, time + 0.006);
      volume.gain.exponentialRampToValueAtTime(0.0001, time + step + 0.04);
      tone.connect(volume).connect(audio.destination);
      tone.start(time);
      tone.stop(time + step + 0.05);
      tone.onended = () => { tone.disconnect(); volume.disconnect(); };
    });
  } catch { /* Studying also works on devices without available audio output. */ }
}

soundButton.onclick = () => {
  soundEnabled = !soundEnabled;
  updateSoundButton();
  try {
    localStorage.setItem("studytutor.sound", soundEnabled ? "on" : "off");
  } catch { /* Keep the preference for this page session. */ }
  if (soundEnabled) playStudyCue("navigate");
};

document.addEventListener("click", event => {
  if (!event.isTrusted) return;
  if (event.target.closest(".tab, .card button, .back, #uploadBtn")) playStudyCue("navigate");
});
