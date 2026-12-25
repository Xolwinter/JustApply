import { $, actions, api, field, h, main, savers, screens, select } from "./core.js";
import { aiButtons, steps } from "./ai.js";
import { drawCv, refreshPreview } from "./cv.js";

const STATUS = { covered: ["good", "Covered"], partial: ["warn", "Partly"], gap: ["bad", "Gap"] };
let job = null;

screens.apply = async () => {
  const list = await api("GET", "applications");
  const add = `<button class="main" data-act="add-job">New application</button>`;
  main.innerHTML = `<div class="head"><h1>Applications</h1>${add}</div>
    ${list.length ? `<div class="items">${list.map((a) => `<a class="item" href="#/apply/${a.id}">
      <div><strong>${h(a.role || "New application")}</strong><div class="soft small">${h([a.company, a.country === "CA" ? "Canada" : "France", a.created].filter(Boolean).join(" · "))}</div></div>
      <span class="tag">${a.analysed ? "Ad compared" : "To start"}</span></a>`).join("")}</div>`
    : `<div class="panel empty"><h2>No application yet</h2><p>Paste a job ad and see what your experience covers, then draft a CV for that job.</p>${add}</div>`}`;
};

screens["apply/id"] = async (id) => { job = await api("GET", "applications/" + id); await draw(); };

async function draw() {
  const requirements = job.analysis?.requirements;
  main.innerHTML = `<div class="head"><h1>${h(job.role || "New application")}${job.company ? ` <span class="soft">at ${h(job.company)}</span>` : ""}</h1>
    <button class="quiet danger" data-act="del-job">Delete</button></div>
    <form class="panel" data-save="job"><div class="grid">${field("Role", "role", job.role)}${field("Company", "company", job.company)}
      ${select("Country", "country", job.country, { FR: "France", CA: "Canada" })}${select("CV language", "language", job.language, { fr: "French", en: "English" })}</div>
      <label class="gap">Job ad<textarea name="ad" rows="${requirements ? 4 : 10}" placeholder="Paste the full text of the ad">${h(job.ad)}</textarea></label>
      <div class="gap">${aiButtons("analyse", requirements ? "Compare again" : "Compare with my facts")}</div></form>
    ${requirements ? `<section class="panel"><h2>What the job asks for</h2><ul class="list">${requirements.map((r) => `<li class="row" style="align-items:start;flex-wrap:nowrap">
      <span class="tag ${STATUS[r.status][0]}">${STATUS[r.status][1]}</span><div>${h(r.text)}${r.importance === "nice" ? ' <span class="soft small">(nice to have)</span>' : ""}<div class="soft small">${h(r.note)}</div></div></li>`).join("")}</ul>
      <p class="soft small gap">Have you done something marked as a gap? Add it to your <a href="#/library">library</a>, then compare again. If not, leave it out of the CV.</p></section>` : ""}
    <div id="cv" style="margin-top:18px"></div>`;
  if (job.ad) await drawCv($("#cv"), job);
}

steps.analyse = { id: () => job.id, received(data) { job = data; return draw(); } };

savers.job = async (name, value) => {
  const firstAd = name === "ad" && !job.ad;
  job = await api("PATCH", "applications/" + job.id, { [name]: value });
  if (firstAd) await draw(); else refreshPreview(job);
};

Object.assign(actions, {
  async "add-job"() { location.hash = "#/apply/" + (await api("POST", "applications", {})).id; },
  async "del-job"() {
    if (!confirm("Delete this application and its CV? This cannot be undone.")) return;
    await api("DELETE", "applications/" + job.id); location.hash = "#/apply";
  },
});
