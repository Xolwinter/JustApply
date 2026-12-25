import { $, actions, api, h, main, nextStep, screens, toast } from "./core.js";
import { aiButtons, steps } from "./ai.js";
import { toolHeader } from "./application.js";
import { learnNext, learnPanel, loadLearn } from "./learn.js";

let job = null, form = null, experiences = [];
const url = () => `applications/${job.id}/form`;

screens["form/id"] = async (id) => {
  [job, form, experiences] = await Promise.all([api("GET", "applications/" + id), api("GET", `applications/${id}/form`), api("GET", "experiences"), loadLearn(id, reload)]);
  draw();
};
async function reload() {
  [form] = await Promise.all([api("GET", url()), loadLearn(job.id, reload)]);
  draw();
}

const about = (f, i) => `<label>About<select data-change="box-about" data-i="${i}"><option value="">Whole career</option>${experiences
  .map((e) => `<option value="${e.id}" ${e.id === f.experience_id ? "selected" : ""}>${h(e.title || "Untitled")}${e.organisation ? `, ${h(e.organisation)}` : ""}</option>`).join("")}</select></label>`;

const box = (f, i) => {
  const { text, flags, ok } = f.answer, doubtful = flags.length && !ok, long = f.max_length && text.length > f.max_length;
  return `<section class="panel"><div class="grid">
      <label>Name of the box on the website<input data-change="box-label" data-i="${i}" value="${h(f.label)}"></label>${about(f, i)}
      <label>Character limit<input type="number" min="1" data-change="box-limit" data-i="${i}" value="${f.max_length ?? ""}" placeholder="None"></label></div>
    <textarea class="gap answer ${doubtful ? "todo" : ""}" rows="3" data-change="box-text" data-i="${i}" aria-label="${h(f.label || "Answer")}" placeholder="Filled in by the AI, or by you">${h(text)}</textarea>
    ${doubtful ? `<p class="flag">${flags.map(h).join(". ")}</p>` : ""}
    <div class="row gap"><button class="main" data-act="box-copy" data-i="${i}" ${text ? "" : "hidden"}>Copy</button>
      <span class="small ${long ? "flag" : "soft"}">${text.length}${f.max_length ? ` of ${f.max_length}` : ""} characters${long ? ": too long" : ""}</span>
      ${text ? `<label class="row small"><input type="checkbox" data-change="box-ok" data-i="${i}" ${ok ? "checked" : ""}> I can defend this</label>` : ""}
      <button class="quiet danger" style="margin-left:auto" data-act="box-remove" data-i="${i}">Remove</button></div></section>`;
};

function whatNow() {
  const written = form.fields.filter((f) => f.answer.text), doubtful = written.filter((f) => f.answer.flags.length && !f.answer.ok).length;
  if (!job.ad) return nextStep("paste the job ad first.", `<a class="btn main" href="#/apply/${job.id}">Go to the job</a>`);
  if (!written.length) return nextStep("make these boxes match the ones on the website, then write the answers.");
  if (learnNext()) return learnNext();
  if (doubtful) return nextStep(`check the ${doubtful === 1 ? "answer" : `${doubtful} answers`} in orange. Correct the text, or tick “I can defend this”.`);
  return nextStep("read each answer, then copy it into the website.");
}

function draw() {
  main.innerHTML = `${toolHeader(job, "form", "Form answers")}${whatNow()}
    <section class="panel"><div class="head" style="margin:0"><h2>List the boxes the website asks you to fill in</h2>${aiButtons("fill", form.fields.some((f) => f.answer.text) ? "Write them again" : "Write the answers")}</div></section>
    ${form.fields.map(box).join("")}
    <button class="gap" data-act="box-add">Add a box</button>
    <div class="gap">${learnPanel()}</div>`;
}

async function save() {
  const { change, i } = document.activeElement?.dataset ?? {};
  form = await api("PUT", url(), form);
  await loadLearn(job.id, reload);
  draw();
  if (change) $(`[data-change="${change}"][data-i="${i}"]`)?.focus();
}
const set = (edit) => async (input) => { edit(form.fields[input.dataset.i], input); await save(); };

steps.fill = {
  id: () => job.id,
  confirm: () => !form.fields.some((f) => f.answer.text) || confirm("This replaces the current answers and your edits. Continue?"),
  received: () => reload(),
};

Object.assign(actions, {
  "box-label": set((f, input) => { f.label = input.value; }),
  "box-about": set((f, input) => { f.experience_id = input.value ? +input.value : null; f.answer.ok = false; }),
  "box-limit": set((f, input) => { f.max_length = input.value ? Math.floor(+input.value) : null; }),
  "box-text": set((f, input) => { f.answer.text = input.value; f.answer.ok = false; }),
  "box-ok": set((f, input) => { f.answer.ok = input.checked; }),
  "box-remove": set((f) => { form.fields.splice(form.fields.indexOf(f), 1); }),
  async "box-add"() {
    form.fields.push({ label: "", experience_id: form.fields.at(-1)?.experience_id ?? null, max_length: null, answer: { text: "", fact_ids: [], ok: false, flags: [], baseline: "" } });
    await save(); $(`[data-change="box-label"][data-i="${form.fields.length - 1}"]`).focus();
  },
  async "box-copy"(button) { await navigator.clipboard.writeText(form.fields[button.dataset.i].answer.text); toast("Copied"); },
});
