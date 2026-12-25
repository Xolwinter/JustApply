import { $, actions, api, enqueue, field, h, main, savers, screens, select, toast } from "./core.js";

const KINDS = { job: "Job", project: "Project", education: "Education", certification: "Certification", volunteering: "Volunteering" };
const DATE = 'pattern="\\d{4}(-\\d{2})?" title="Write dates as 2024-09."';
let exp = null, editingRaw = false;

screens.library = async () => {
  const list = await api("GET", "experiences");
  const add = `<button class="main" data-act="add-exp">Add an experience</button>`;
  main.innerHTML = `<div class="head"><h1>Your library</h1>
    <div class="row"><button class="quiet" data-act="import">Import</button><a class="btn quiet" href="/api/export">Export</a>${add}</div></div>
    ${list.length ? `<div class="items">${list.map((e) => `<a class="item" href="#/library/${e.id}">
      <div><strong>${h(e.title || "Untitled")}</strong>
      <div class="soft small">${h([KINDS[e.kind], e.organisation, [e.start, e.end].filter(Boolean).join(" to ")].filter(Boolean).join(" · "))}</div></div>
      <div class="row">
      <span class="tag">${e.confirmed} fact${e.confirmed === 1 ? "" : "s"}</span></div></a>`).join("")}</div>`
    : `<div class="panel empty"><h2>Nothing here yet</h2><p>Start with one job, project or degree. Tell it in your own words, as messy as you like. You will clean it up in the next step.</p>${add}</div>`}`;
};

screens["library/id"] = async (id) => {
  exp = await api("GET", "experiences/" + id);
  editingRaw = !exp.raw;
  draw();
};

const fact = (f, buttons) => `<li class="fact" data-fact="${f.id}"><div><span class="tag">${h(f.category)}</span>
  <textarea rows="1" data-change="fact-text" data-id="${f.id}" aria-label="Fact">${h(f.text)}</textarea></div><div class="row">${buttons}</div></li>`;

function draw() {
  const e = exp, confirmed = e.facts.filter((f) => f.status === "confirmed");
  main.innerHTML = `<div class="head"><h1>${h(e.title || "New experience")}</h1>
    <button class="quiet danger" data-act="del-exp">Delete</button></div>
    <form class="panel" data-save="exp"><div class="grid">${select("Type", "kind", e.kind, KINDS)}
      ${field("Title", "title", e.title)}${field("Organisation", "organisation", e.organisation)}${field("Place", "location", e.location)}
      ${field("Start", "start", e.start, `placeholder="2024-09" ${DATE}`)}${field("End (empty if ongoing)", "end", e.end, `placeholder="2026-12" ${DATE}`)}</div></form>
    <div class="two gap"><div>
      <section class="panel"><div class="head" style="margin:0"><h2>In your words</h2>${e.raw ? `<button class="quiet" data-act="raw">${editingRaw ? "Done" : "Edit"}</button>` : ""}</div>
        ${editingRaw ? `<form data-save="exp"><textarea name="raw" rows="13" aria-label="Your story" placeholder="What was the situation? What did you do yourself? With which tools? What changed at the end?">${h(e.raw)}</textarea></form>`
        : `<div class="source">${h(e.raw)}</div>`}</section>
    </div><div>
      <section class="panel"><h2>Confirmed facts</h2><p class="soft small">Your CVs are written from these only.</p>
        ${confirmed.length ? `<ul class="list">${confirmed.map((f) => fact(f, `<button class="quiet danger" data-act="fact" data-id="${f.id}" data-status="rejected">Remove</button>`)).join("")}</ul>` : ""}
        <form class="row gap" data-submit="add-fact"><input name="text" aria-label="New fact" placeholder="Add a fact yourself" style="flex:1 1 200px"><button>Add</button></form></section>
    </div></div>`;
}
const show = (data) => { exp = data; draw(); };

savers.exp = async (name, value) => {
  exp = await api("PATCH", "experiences/" + exp.id, { [name]: value });
  if (name === "title") $("h1").textContent = exp.title || "New experience";
};

Object.assign(actions, {
  async "add-exp"() { location.hash = "#/library/" + (await api("POST", "experiences", {})).id; },
  async "del-exp"() {
    if (!confirm("Delete this experience and its facts? This cannot be undone.")) return;
    await api("DELETE", "experiences/" + exp.id); location.hash = "#/library";
  },
  raw() { editingRaw = !editingRaw; draw(); if (editingRaw) $("textarea[name=raw]").focus(); },
  async "add-fact"(form) { show(await api("POST", `experiences/${exp.id}/facts`, { text: form.elements.text.value })); $("[data-submit] input").focus(); },
  async "fact-text"(input) { exp = await api("PATCH", "facts/" + input.dataset.id, { text: input.value }); },
  async fact(button) { show(await api("PATCH", "facts/" + button.dataset.id, { status: button.dataset.status })); },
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
