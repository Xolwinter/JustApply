import { $, actions, api, h, main, nextStep, savers, screens, select } from "./core.js";
import { aiButtons, steps } from "./ai.js";
import { toolHeader } from "./application.js";
import { learnNext, learnPanel, loadLearn } from "./learn.js";

let job = null, cv = null; // cv = { content, style, accent }
const at = (path) => path.split(".").reduce((node, key) => node[key], cv.content);
const url = () => `applications/${job.id}/cv`;

screens["cv/id"] = async (id) => {
  [job, cv] = await Promise.all([api("GET", "applications/" + id), api("GET", `applications/${id}/cv`), loadLearn(id, reload)]);
  draw();
};
async function reload() {
  [cv] = await Promise.all([api("GET", url()), loadLearn(job.id, reload)]);
  draw();
}

function draw() {
  main.innerHTML = `${toolHeader(job, "cv", "Your CV")}<div id="next">${cv.content ? "" : job.ad ? nextStep("draft your CV from your confirmed facts.")
      : nextStep("paste the job ad first.", `<a class="btn main" href="#/apply/${job.id}">Go to the job</a>`)}</div>
    <section class="panel"><div class="head" style="margin:0"><h2>${cv.content ? "Not happy with it?" : "Start from your confirmed facts"}</h2>${aiButtons("draft", cv.content ? "Write a new draft" : "Draft my CV")}</div></section>
    ${cv.content ? `<div class="two gap"><div class="panel" id="editor"></div><div class="sticky"><form data-save="look"><div class="grid">
      ${select("Style", "style", cv.style, { modern: "Modern", classic: "Classic", compact: "Compact" })}
      <label>Colour<input type="color" name="accent" value="${h(cv.accent)}"></label></div></form>
      <div class="row gap"><a class="btn main" href="/cv/${job.id}" target="_blank" rel="noopener">Open to print or save as PDF</a><span class="soft small" id="pages"></span></div>
      <p class="flag" id="left"></p>
      <div class="sheet gap"><iframe title="CV preview"></iframe></div></div></div>` : ""}
    <div class="gap" id="learn-box"></div>`;
  if (cv.content) { drawEditor(); refreshPreview(); }
}

const line = (path, l, label) => {
  const doubtful = l.flags.length && !l.ok;
  return `<div class="line ${doubtful ? "todo" : ""}">
    <input type="checkbox" data-change="cv-ok" data-path="${path}" ${l.ok ? "checked" : ""} aria-label="I can defend: ${h(l.text || label)}">
    <textarea rows="1" data-change="cv-text" data-path="${path}" aria-label="${label}">${h(l.text)}</textarea>
    <button class="quiet danger" data-act="cv-cut" data-path="${path}" aria-label="Remove: ${h(l.text || label)}">✕</button>
    ${doubtful ? `<div class="flag">${l.flags.map(h).join(". ")}</div>` : ""}</div>`;
};

function drawEditor() {
  const { headline, summary, experiences, skills } = cv.content;
  const lines = [headline, summary, ...experiences.flatMap((e) => e.bullets), ...skills.flatMap((g) => g.items)].filter((l) => l.text);
  $("#editor").innerHTML = `<h2>Could you talk about each line for two minutes?</h2>
    <p class="soft small">Tick the lines you can defend, reword or remove the others. ${lines.filter((l) => l.ok).length} of ${lines.length} ticked.</p>
    <div class="block"><strong>Title and summary</strong>${line("headline", headline, "Headline")}${line("summary", summary, "Summary")}</div>
    ${experiences.map((e, i) => `<div class="block"><input data-change="cv-title" data-path="experiences.${i}" aria-label="Job title" value="${h(e.title)}" style="font-weight:600">
      ${e.title_flags.length && !e.title_ok ? `<p class="flag">${h(e.title_flags[0])}. <button class="quiet small" data-act="cv-title-ok" data-path="experiences.${i}">It is a fair translation</button></p>` : ""}
      ${e.bullets.map((b, j) => line(`experiences.${i}.bullets.${j}`, b, "Bullet")).join("")}</div>`).join("")}
    ${skills.map((g, i) => `<div class="block"><strong>${h(g.group)}</strong>${g.items.map((s, j) => line(`skills.${i}.items.${j}`, s, "Skill")).join("")}</div>`).join("")}`;
  const left = lines.filter((l) => l.flags.length && !l.ok).length + experiences.filter((e) => e.title_flags.length && !e.title_ok).length;
  $("#left").textContent = left ? `${left} flagged line${left > 1 ? "s" : ""} still to check before you send this CV.` : "";
  $("#learn-box").innerHTML = learnPanel();
  $("#next").innerHTML = learnNext() || (left ? nextStep(`check the ${left === 1 ? "line" : `${left} lines`} in orange. Reword, remove or tick ${left === 1 ? "it" : "each one"}.`)
    : nextStep("read your CV once more, then save it as a PDF."));
}

/** Shows the real printed page, scaled to fit, and estimates its length. */
function refreshPreview() {
  const frame = $("iframe"), sheet = $(".sheet");
  if (!frame) return;
  const canada = job.country === "CA", px = 96 / 25.4, margin = 15 * px;
  const width = (canada ? 215.9 : 210) * px, room = (canada ? 279.4 : 297) * px - 2 * margin;
  frame.onload = () => {
    const page = frame.contentDocument;
    frame.style.width = width + "px";
    const height = page.body.scrollHeight, scale = sheet.clientWidth / width;
    frame.style.height = height + "px"; frame.style.transform = `scale(${scale})`; sheet.style.height = height * scale + "px";
    const bottom = Math.max(...[...page.body.children].map((c) => c.getBoundingClientRect().bottom));
    const pages = Math.max(1, Math.ceil((bottom - margin) / room - 0.005)), limit = canada ? 2 : 1;
    $("#pages").textContent = `About ${pages} page${pages > 1 ? "s" : ""}${pages > limit ? `: aim for ${limit}` : ""}`;
  };
  frame.src = `/cv/${job.id}?t=${Date.now()}`;
}

async function save() {
  const { change, path } = document.activeElement?.dataset ?? {};
  cv = await api("PUT", url(), cv.content);
  await loadLearn(job.id, reload);
  drawEditor(); refreshPreview();
  if (change) $(`[data-change="${change}"][data-path="${path}"]`)?.focus();
}

steps.draft = {
  id: () => job.id,
  confirm: () => !cv.content || confirm("This replaces the current draft and your edits. Continue?"),
  received: () => reload(),
};
savers.look = async (name, value) => { cv = await api("PATCH", url(), { [name]: value }); refreshPreview(); };

Object.assign(actions, {
  async "cv-ok"(input) { at(input.dataset.path).ok = input.checked; await save(); },
  async "cv-text"(input) { Object.assign(at(input.dataset.path), { text: input.value, ok: false }); await save(); },
  async "cv-title"(input) { Object.assign(at(input.dataset.path), { title: input.value, title_ok: false }); await save(); },
  async "cv-title-ok"(button) { at(button.dataset.path).title_ok = true; await save(); },
  async "cv-cut"(button) {
    const parts = button.dataset.path.split("."), last = parts.pop();
    if (parts.length) at(parts.join(".")).splice(+last, 1); else cv.content[last] = { text: "", fact_ids: [], ok: false, flags: [], baseline: "" };
    cv.content.skills = cv.content.skills.filter((g) => g.items.length);
    await save();
  },
});
