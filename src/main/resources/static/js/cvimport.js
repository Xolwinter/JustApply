// Brings an existing CV into the library: choose a file, let the AI split it, keep what is right.
import { actions, api, enqueue, h, main, nextStep, savers, screens, toast } from "./core.js";
import { aiButtons, steps } from "./ai.js";
import { DATE, KINDS } from "./library.js";

let cv = null, chosen = []; // chosen[i]: whether the experience i will be added

screens.import = async () => {
  const [unfinished] = await api("GET", "cv-imports");
  if (unfinished) return void location.replace("#/import/" + unfinished);
  main.innerHTML = `<div class="head"><h1>Import a CV</h1></div>
    ${nextStep("choose your CV, or paste its text.")}
    <section class="panel"><h2>From a file</h2><p class="soft small">PDF, Word (.docx) or text. The file stays on your computer.</p>
      <button class="main" data-act="cv-file">Choose a file</button></section>
    <form class="panel" data-submit="cv-text"><label>Or paste the text<textarea class="gap" name="text" rows="9"></textarea></label>
      <button class="gap">Continue</button></form>`;
};

screens["import/id"] = async (id) => { show(await api("GET", "cv-imports/" + id)); };

function show(data) {
  cv = data;
  chosen = (cv.found ?? []).map((e) => !e.duplicate);
  draw();
}

const input = (e, i, name, label, attrs = "") => `<label>${label}<input data-change="found-edit" data-i="${i}" name="${name}" value="${h(e[name])}" ${attrs}></label>`;

const card = (e, i) => `<section class="panel">
  <label class="row"><input type="checkbox" data-change="found-choose" data-i="${i}" ${chosen[i] ? "checked" : ""}> Add this one
    ${e.duplicate ? `<span class="tag warn">Perhaps already in your library: ${h(e.duplicate)}</span>` : ""}</label>
  <div class="grid gap"><label>Type<select data-change="found-edit" data-i="${i}" name="kind">${Object.entries(KINDS)
    .map(([k, v]) => `<option value="${k}" ${k === e.kind ? "selected" : ""}>${v}</option>`).join("")}</select></label>
    ${input(e, i, "title", "Title")}${input(e, i, "organisation", "Organisation")}${input(e, i, "location", "Place")}
    ${input(e, i, "start", "Start", `placeholder="2024-09" ${DATE}`)}${input(e, i, "end", "End (empty if ongoing)", `placeholder="2026-12" ${DATE}`)}</div>
  <label class="gap">Text from your CV<textarea class="answer" rows="2" data-change="found-edit" data-i="${i}" name="raw">${h(e.raw)}</textarea></label>
  ${e.faithful ? "" : `<p class="flag">Some of these words are not in your CV. Check them before adding.</p>`}
  <p class="soft small gap">${e.facts.length ? `${e.facts.length} fact${e.facts.length > 1 ? "s" : ""} to confirm after adding.` : "No fact found. You can add some after."}</p></section>`;

const addLabel = () => { const n = chosen.filter(Boolean).length; return `Add ${n} experience${n === 1 ? "" : "s"}`; };
const addButton = () => `<button class="main" data-act="found-add" ${chosen.some(Boolean) ? "" : "disabled"}>${addLabel()}</button>`;

function draw() {
  main.innerHTML = `<div class="head"><h1>Import a CV</h1><button class="quiet danger" data-act="cv-cancel">Cancel this import</button></div>
    ${cv.found ? (cv.found.length ? nextStep("correct what is wrong, untick what you do not want, then add the rest.", addButton())
      : nextStep("no experience was found. Check the text below, then try again."))
    : nextStep("remove what you do not want to share, such as your address, then find the experiences.", aiButtons("read-cv", "Find the experiences"))}
    ${(cv.found ?? []).map(card).join("")}
    ${cv.found?.length ? `<div class="gap">${addButton()}</div>` : ""}
    <form class="panel" data-save="cv-import" style="margin-top:18px"><h2>Text of your CV</h2>
      <p class="soft small">Emails, phone numbers and the name in your profile were removed. This text is deleted once the import is done. Skills and languages are not imported: write your languages in your <a href="#/profile">profile</a>.</p>
      <textarea class="gap" name="text" rows="${cv.found ? 5 : 16}" aria-label="Text of your CV">${h(cv.text)}</textarea>
      ${cv.found ? `<div class="gap">${aiButtons("read-cv", "Find the experiences again")}</div>` : ""}</form>`;
}

steps["read-cv"] = {
  id: () => cv.id,
  confirm: () => !cv.found?.length || confirm("This replaces the experiences found and your corrections. Continue?"),
  received(data) { show(data); toast(`${data.found.length} experience${data.found.length === 1 ? "" : "s"} found`); },
};
savers["cv-import"] = async (name, value) => { cv.text = (await api("PATCH", "cv-imports/" + cv.id, { [name]: value })).text; };

const open = (data) => { location.hash = "#/import/" + data.id; };
Object.assign(actions, {
  "cv-file"() {
    const picker = Object.assign(document.createElement("input"), { type: "file", accept: ".pdf,.docx,.txt,.md" });
    picker.onchange = () => enqueue(async () => {
      const body = new FormData();
      body.append("file", picker.files[0]);
      open(await api("POST", "cv-imports/file", body));
    });
    picker.click();
  },
  async "cv-text"(form) { open(await api("POST", "cv-imports", { text: form.elements.text.value })); },
  async "cv-cancel"() { await api("DELETE", "cv-imports/" + cv.id); location.hash = "#/library"; },
  "found-choose"(box) { chosen[box.dataset.i] = box.checked; document.querySelectorAll("[data-act=found-add]").forEach((b) => { b.textContent = addLabel(); b.disabled = !chosen.some(Boolean); }); },
  "found-edit"(field) {
    if (!field.checkValidity()) return toast(field.title, true);
    cv.found[field.dataset.i][field.name] = field.value; // kept here until "Add"
  },
  async "found-add"() {
    const experiences = cv.found.filter((_, i) => chosen[i]);
    await api("POST", `cv-imports/${cv.id}/add`, { experiences });
    location.hash = "#/library"; toast(`${experiences.length} added`);
  },
});
