// The AI steps. Each one can run by itself, or through a prompt carried to the person's own chat.
import { $, actions, api, dialog, h, toast } from "./core.js";

export const steps = {}; // step name -> { id(), received(data), confirm?() }
let ai = { ready: false };

export async function connect() {
  ai = await api("GET", "ai/status").catch(() => ai);
  $("#ai").textContent = ai.ready ? `AI: ${ai.model} (${ai.host})` : "No AI connected: copy and paste mode";
}

export const aiButtons = (step, label) => `<div class="row">
  ${ai.ready ? `<button class="main" data-act="run" data-step="${step}">${label}</button>` : ""}
  <button class="${ai.ready ? "quiet" : "main"}" data-act="chat" data-step="${step}">${ai.ready ? "Use my own chat" : label + " with my own chat"}</button></div>`;

const url = (name) => `ai/${name}/${steps[name].id()}`;
const agreed = (step) => !step.confirm || step.confirm();

Object.assign(actions, {
  async run(button) {
    const name = button.dataset.step, page = location.hash, label = button.textContent;
    if (!agreed(steps[name])) return;
    button.textContent = "Working, this can take a minute…";
    try {
      const data = await api("POST", url(name) + "/run");
      if (location.hash === page) await steps[name].received(data); // the person may have moved on meanwhile
    } finally { button.textContent = label; }
  },
  async chat(button) {
    const name = button.dataset.step;
    if (!agreed(steps[name])) return;
    const { prompt } = await api("GET", url(name) + "/prompt");
    dialog.innerHTML = `<h2>Use your own chat</h2><p class="gap">1. Copy this prompt into Claude or another assistant.</p>
      <textarea readonly id="prompt" aria-label="Prompt">${h(prompt)}</textarea><button data-act="copy">Copy the prompt</button>
      <p class="gap">2. Paste its whole answer here.</p><textarea id="reply" aria-label="Answer"></textarea>
      <div class="row gap"><button class="main" data-act="paste" data-step="${name}">Use this answer</button><button class="quiet" data-act="close">Cancel</button></div>`;
    dialog.showModal();
  },
  async copy() { await navigator.clipboard.writeText($("#prompt").value); toast("Prompt copied"); },
  async paste(button) {
    const name = button.dataset.step, data = await api("POST", url(name) + "/paste", { text: $("#reply").value });
    dialog.close(); await steps[name].received(data);
  },
  close() { dialog.close(); },
});
