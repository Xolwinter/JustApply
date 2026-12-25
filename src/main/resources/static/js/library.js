import { $, actions, api, enqueue, field, h, main, nextStep, savers, screens, select, toast } from "./core.js";
import { aiButtons, steps } from "./ai.js";

export const KINDS = { job: "Job", project: "Project", education: "Education", certification: "Certification", volunteering: "Volunteering" };
export const DATE = 'pattern="\\d{4}(-\\d{2})?" title="Write dates as 2024-09."';
const DEGREES = ["education", "certification"]; // complete without a story or facts
let exp = null, editingRaw = false;
const revisited = new Set(); // handled questions the person has opened again

screens.library = async () => {
  const list = await api("GET", "experiences");
  const add = `<button class="main" data-act="add-exp">Add an experience</button>`;
  const unfinished = list.find((e) => e.proposed || e.open_questions || (!e.confirmed && !DEGREES.includes(e.kind)));
  const next = !list.length ? "" : unfinished
    ? nextStep(`finish “${h(unfinished.title || "Untitled")}”.`, `<a class="btn main" href="#/library/${unfinished.id}">Open it</a>`)
    : nextStep("your library is ready. Add another experience, or apply for a job.", `<button class="main" data-act="add-job">Create an application</button>`);
  main.innerHTML = `<div class="head"><h1>Your library</h1>
    <div class="row"><button class="quiet" data-act="import">Restore a backup</button><a class="btn quiet" href="/api/export">Back up</a><a class="btn" href="#/import">Import a CV</a>${add}</div></div>${next}
    ${list.length ? `<div class="items">${list.map((e) => `<a class="item" href="#/library/${e.id}">
      <div><strong>${h(e.title || "Untitled")}</strong>
      <div class="soft small">${h([KINDS[e.kind], e.organisation, [e.start, e.end].filter(Boolean).join(" to ")].filter(Boolean).join(" · "))}</div></div>
      <div class="row">${e.proposed ? `<span class="tag warn">${e.proposed} to review</span>` : ""}
      ${e.open_questions ? `<span class="tag warn">${e.open_questions} question${e.open_questions > 1 ? "s" : ""}</span>` : ""}
      <span class="tag">${e.confirmed} fact${e.confirmed === 1 ? "" : "s"}</span></div></a>`).join("")}</div>`
    : `<div class="panel empty"><h2>Nothing here yet</h2><p>Start with one job, project or degree. Tell it in your own words, as messy as you like. You will clean it up in the next step.</p><div class="row" style="justify-content:center">${add}<a class="btn" href="#/import">Import a CV</a></div></div>`}`;
};

screens["library/id"] = async (id) => {
  exp = await api("GET", "experiences/" + id);
  editingRaw = !exp.raw; revisited.clear();
  draw();
};

const fact = (f, buttons) => `<li class="fact" data-fact="${f.id}"><div><span class="tag">${h(f.category)}</span>
  <textarea rows="1" data-change="fact-text" data-id="${f.id}" aria-label="Fact">${h(f.text)}</textarea></div><div class="row">${buttons}</div>
  ${f.grounded ? "" : `<div class="flag">Not found in your text. Confirm only if it is true.</div>`}</li>`;

// Marks the passages quoted by the facts. When two overlap, the first one wins.
function highlighted(raw, facts) {
  const spans = [], low = raw.toLowerCase();
  for (const f of facts) {
    const at = f.quote && f.status !== "rejected" ? low.indexOf(f.quote.toLowerCase()) : -1;
    if (at >= 0) spans.push([at, at + f.quote.length, f.id]);
  }
  spans.sort((a, b) => a[0] - b[0]);
  let out = "", from = 0;
  for (const [start, end, id] of spans) {
    if (start < from) continue;
    out += h(raw.slice(from, start)) + `<mark data-mark="${id}">${h(raw.slice(start, end))}</mark>`; from = end;
  }
  return out + h(raw.slice(from));
}

const plural = (n, word) => `${n} ${word}${n === 1 ? "" : "s"}`;
const goTo = (id, label) => `<button class="main" data-act="go-to" data-to="#${id}">${label}</button>`;

function whatNow(proposed, open, confirmed) {
  const waiting = open.filter((q) => !q.answer).length, unused = exp.unused_answers;
  if (proposed) return nextStep(`check ${plural(proposed, "fact")}. Say yes only to what is true.`, goTo("review", "Check them"));
  if (waiting) return nextStep(`answer the useful questions${unused ? `. You have answered ${unused}` : ""}.`,
    `<div class="row">${goTo("questions", "See the questions")}<button data-act="skip-rest">Skip the ${waiting} left</button></div>`);
  if (unused) return nextStep(`turn your ${plural(unused, "answer")} into facts.`, aiButtons("enhance", "Look again"));
  if (confirmed || DEGREES.includes(exp.kind)) return nextStep("this experience is ready. Add another one, or apply for a job.",
    `<div class="row"><button data-act="add-exp">Add an experience</button><button class="main" data-act="add-job">Create an application</button></div>`);
  return exp.raw ? nextStep("find the facts in your story, and what is missing.", aiButtons("enhance", "Find facts and gaps"))
    : nextStep("tell the story in your words, then click outside the box.");
}
const refreshNext = () => {
  const count = (status) => exp.facts.filter((f) => f.status === status).length;
  $("#next").innerHTML = whatNow(count("proposed"), exp.questions.filter((q) => q.status === "open"), count("confirmed"));
};

function draw() {
  const e = exp, by = (status) => e.facts.filter((f) => f.status === status);
  const confirmed = by("confirmed"), proposed = by("proposed"), solid = proposed.filter((f) => f.grounded).length;
  const isOpen = (q) => q.status === "open" || revisited.has(q.id);
  const open = e.questions.filter(isOpen), handled = e.questions.filter((q) => !isOpen(q));
  main.innerHTML = `<div class="head"><h1>${h(e.title || "New experience")}</h1>
    <button class="quiet danger" data-act="del-exp">Delete</button></div>
    <div id="next"></div>
    <form class="panel" data-save="exp"><div class="grid">${select("Type", "kind", e.kind, KINDS)}
      ${field("Title", "title", e.title)}${field("Organisation", "organisation", e.organisation)}${field("Place", "location", e.location)}
      ${field("Start", "start", e.start, `placeholder="2024-09" ${DATE}`)}${field("End (empty if ongoing)", "end", e.end, `placeholder="2026-12" ${DATE}`)}</div></form>
    <div class="two gap"><div>
      <section class="panel"><div class="head" style="margin:0"><h2>In your words</h2>${e.raw ? `<button class="quiet" data-act="raw">${editingRaw ? "Done" : "Edit"}</button>` : ""}</div>
        ${editingRaw ? `<form data-save="exp"><textarea name="raw" rows="13" aria-label="Your story" placeholder="What was the situation? What did you do yourself? With which tools? What changed at the end?">${h(e.raw)}</textarea></form>
        <p class="soft small gap">The AI reads this text but never changes it.</p>`
        : `<div class="source">${highlighted(e.raw, e.facts)}</div>`}
        <div class="gap">${aiButtons("enhance", e.facts.length ? "Look again" : "Find facts and gaps")}</div></section>
      ${handled.length ? `<section class="panel"><h2>Questions you have seen</h2><ul class="list">${handled.map((q) => `<li><div class="soft small">${h(q.question)}</div>
        ${q.status === "answered" ? h(q.answer) : `<span class="tag">Skipped</span>`}
        <button class="quiet small" data-act="reopen" data-id="${q.id}" aria-label="${q.status === "answered" ? "Change" : "Answer"}: ${h(q.question)}">${q.status === "answered" ? "Change" : "Answer"}</button></li>`).join("")}</ul></section>` : ""}
    </div><div>
      ${open.length ? `<section class="panel" id="questions"><h2>What is missing</h2><ul class="list">${open.map((q) => `<li><label>${h(q.question)}<textarea rows="2" id="q${q.id}" data-change="keep-answer" data-id="${q.id}">${h(q.answer)}</textarea></label>
        ${q.why ? `<p class="soft small">${h(q.why)}</p>` : ""}<div class="row"><button data-act="answer" data-id="${q.id}">Save answer</button><button class="quiet" data-act="skip" data-id="${q.id}">Skip</button></div></li>`).join("")}</ul>
        <p class="soft small">Your answers are kept as you go. When you are done, look again to turn them into facts.</p></section>` : ""}
      ${proposed.length ? `<section class="panel" id="review"><div class="head" style="margin:0"><h2>Is this true?</h2>${solid > 1 ? `<button data-act="confirm-all">Confirm the ${solid} found in your text</button>` : ""}</div>
        <ul class="list">${proposed.map((f) => fact(f, `<button data-act="fact" data-id="${f.id}" data-status="confirmed">Yes</button><button class="quiet" data-act="fact" data-id="${f.id}" data-status="rejected">No</button>`)).join("")}</ul></section>` : ""}
      <section class="panel"><h2>Confirmed facts</h2><p class="soft small">Your CVs are written from these only.</p>
        ${confirmed.length ? `<ul class="list">${confirmed.map((f) => fact(f, `<button class="quiet danger" data-act="fact" data-id="${f.id}" data-status="rejected">Remove</button>`)).join("")}</ul>` : ""}
        <form class="row gap" data-submit="add-fact"><input name="text" aria-label="New fact" placeholder="Add a fact yourself" style="flex:1 1 200px"><button>Add</button></form></section>
    </div></div>`;
  refreshNext();
}
const show = (data) => { exp = data; draw(); };

steps.enhance = {
  id: () => exp.id,
  received(data) {
    editingRaw = false; revisited.clear(); show(data);
    toast(`${data.facts.filter((f) => f.status === "proposed").length} facts to review`);
  },
};

savers.exp = async (name, value) => {
  exp = await api("PATCH", "experiences/" + exp.id, { [name]: value });
  if (name === "title") $("h1").textContent = exp.title || "New experience";
  if (name === "raw" || name === "kind") refreshNext();
};

Object.assign(actions, {
  async "add-exp"() { location.hash = "#/library/" + (await api("POST", "experiences", {})).id; },
  async "del-exp"() {
    if (!confirm("Delete this experience, its facts and answers? This cannot be undone.")) return;
    await api("DELETE", "experiences/" + exp.id); location.hash = "#/library";
  },
  raw() { editingRaw = !editingRaw; draw(); if (editingRaw) $("textarea[name=raw]").focus(); },
  async "add-fact"(form) { show(await api("POST", `experiences/${exp.id}/facts`, { text: form.elements.text.value })); $("[data-submit] input").focus(); },
  async "fact-text"(input) { exp = await api("PATCH", "facts/" + input.dataset.id, { text: input.value }); },
  async fact(button) { show(await api("PATCH", "facts/" + button.dataset.id, { status: button.dataset.status })); },
  async "confirm-all"() {
    let last;
    for (const f of exp.facts.filter((f) => f.status === "proposed" && f.grounded)) last = await api("PATCH", "facts/" + f.id, { status: "confirmed" });
    show(last);
  },
  // Leaving the box keeps the answer without moving anything, so the other questions stay in place.
  async "keep-answer"(input) {
    const answer = input.value.trim();
    exp = await api("PATCH", "questions/" + input.dataset.id, { answer, status: answer ? "answered" : "open" });
    revisited.add(+input.dataset.id);
    refreshNext(); toast("Saved");
  },
  async "skip-rest"() {
    let last;
    for (const q of exp.questions.filter((q) => q.status === "open" && !q.answer)) last = await api("PATCH", "questions/" + q.id, { status: "skipped" });
    show(last);
  },
  async answer(button) {
    const data = await api("PATCH", "questions/" + button.dataset.id, { answer: $("#q" + button.dataset.id).value, status: "answered" });
    revisited.delete(+button.dataset.id); show(data);
  },
  async skip(button) {
    const data = await api("PATCH", "questions/" + button.dataset.id, { status: "skipped" });
    revisited.delete(+button.dataset.id); show(data);
  },
  reopen(button) { revisited.add(+button.dataset.id); draw(); $("#q" + button.dataset.id).focus(); },
  import() {
    const input = Object.assign(document.createElement("input"), { type: "file", accept: ".json" });
    input.onchange = () => enqueue(async () => {
      let data; try { data = JSON.parse(await input.files[0].text()); } catch { throw new Error("This file is not a JustApply library."); }
      const { added } = await api("POST", "import", data);
      await screens.library(); toast(`${added} experience${added === 1 ? "" : "s"} added`);
    });
    input.click();
  },
});

// Pointing at a fact shows where it comes from in the text.
for (const [event, on] of [["pointerover", true], ["pointerout", false], ["focusin", true], ["focusout", false]])
  document.addEventListener(event, (e) => {
    const item = e.target.closest?.("[data-fact]");
    if (item) $(`[data-mark="${item.dataset.fact}"]`)?.classList.toggle("hot", on);
  });
