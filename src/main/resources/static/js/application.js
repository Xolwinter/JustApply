import { $, actions, api, field, h, main, nextStep, savers, screens, select } from "./core.js";
import { aiButtons, steps } from "./ai.js";

const STATUS = { covered: ["good", "Covered"], partial: ["warn", "Partly"], gap: ["bad", "Gap"] };
const NEEDS = { cv: "A CV", form: "Text boxes to fill in", both: "Both" };
const TOOLS = { cv: { cv: "CV" }, form: { form: "Form answers" }, both: { cv: "CV", form: "Form answers" } };
let job = null, choosing = false;

screens.apply = async () => {
  const list = await api("GET", "applications");
  const add = `<button class="main" data-act="add-job">New application</button>`;
  main.innerHTML = `<div class="head"><h1>Applications</h1>${add}</div>
    ${list.length ? `<div class="items">${list.map((a) => `<a class="item" href="#/apply/${a.id}">
      <div><strong>${h(a.role || "New application")}</strong><div class="soft small">${h([a.company, a.country === "CA" ? "Canada" : "France", a.created].filter(Boolean).join(" · "))}</div></div>
      <span class="tag">${a.analysed ? "Ad compared" : "To start"}</span></a>`).join("")}</div>`
    : `<div class="panel empty"><h2>No application yet</h2><p>Give the link and the text of a job ad. You then get what that website asks for: a CV, text for its form, or both.</p>${add}</div>`}`;
};

screens["apply/id"] = async (id) => { job = await api("GET", "applications/" + id); choosing = false; draw(); };

/** Top of the CV and form pages: the job, and the way to the other tool when both are needed. */
export const toolHeader = (application, current, title) => `<div class="head"><div>
  <a class="small" href="#/apply/${application.id}">${h([application.role || "The job", application.company].filter(Boolean).join(", "))}</a><h1>${title}</h1></div>
  ${application.needs === "both" ? `<div class="row">${Object.entries(TOOLS.both).filter(([tool]) => tool !== current)
    .map(([tool, name]) => `<a class="btn" href="#/${tool}/${application.id}">Go to ${name}</a>`).join("")}</div>` : ""}</div>`;

const choices = (highlight) => `<div class="row gap">${Object.entries(NEEDS).map(([needs, name]) =>
  `<button data-act="choose" data-needs="${needs}" ${needs === highlight ? 'class="main"' : ""}>${name}</button>`).join("")}</div>`;

function needsPanel() {
  if (job.needs && !choosing) return `<section class="panel"><div class="head" style="margin:0"><div><h2>Your tools for this job</h2>
    <p class="soft small">This application asks for: ${NEEDS[job.needs].toLowerCase()}. <button class="quiet small" data-act="rechoose">Change</button></p></div></div></section>`;
  if (job.suggestion && !choosing) return `<section class="panel"><h2>Last time, ${h(job.site)} asked for: ${NEEDS[job.suggestion].toLowerCase()}</h2>
    <p class="soft">Is it the same this time?</p><div class="row gap"><button class="main" data-act="choose" data-needs="${job.suggestion}">Yes, continue</button>
    <button data-act="rechoose">No, choose again</button></div></section>`;
  return `<section class="panel"><h2>What does this application ask for?</h2>${job.site ? `<p class="soft small">Your choice is remembered for ${h(job.site)}.</p>` : ""}${choices(job.needs)}</section>`;
}

function whatNow() {
  if (!job.ad) return nextStep("paste the link and the full text of the job ad, then click outside the box.");
  if (!job.needs || choosing) return nextStep(job.suggestion && !choosing ? `confirm what ${h(job.site)} asks for.` : "choose what this application asks for.");
  return nextStep(job.needs === "both" ? "write your CV and your form answers." : job.needs === "cv" ? "write your CV." : "write your form answers.",
    `<div class="row">${Object.entries(TOOLS[job.needs]).map(([tool, name]) => `<a class="btn main" href="#/${tool}/${job.id}">Open ${name}</a>`).join("")}</div>`);
}

function draw() {
  const requirements = job.analysis?.requirements;
  main.innerHTML = `<div class="head"><h1>${h(job.role || "New application")}${job.company ? ` <span class="soft">at ${h(job.company)}</span>` : ""}</h1>
    <button class="quiet danger" data-act="del-job">Delete</button></div>
    ${whatNow()}
    <form class="panel" data-save="job">${field("Link to the job", "url", job.url, 'placeholder="https://" inputmode="url"')}
      <label class="gap">Job ad<textarea name="ad" rows="${requirements ? 4 : 9}" placeholder="Paste the full text of the ad">${h(job.ad)}</textarea></label>
      <div class="grid gap">${field("Role", "role", job.role)}${field("Company", "company", job.company)}
      ${select("Country", "country", job.country, { FR: "France", CA: "Canada" })}${select("Language to write in", "language", job.language, { fr: "French", en: "English" })}</div></form>
    ${job.ad || job.site ? needsPanel() : ""}
    ${job.ad ? `<section class="panel"><div class="head" style="margin:0"><h2>What the job asks for</h2>${aiButtons("analyse", requirements ? "Compare again" : "Compare with my facts")}</div>
      ${requirements ? `<ul class="list">${requirements.map((r) => `<li class="row" style="align-items:start;flex-wrap:nowrap">
      <span class="tag ${STATUS[r.status][0]}">${STATUS[r.status][1]}</span><div>${h(r.text)}${r.importance === "nice" ? ' <span class="soft small">(nice to have)</span>' : ""}<div class="soft small">${h(r.note)}</div></div></li>`).join("")}</ul>
      <p class="soft small gap">Have you done something marked as a gap? Add it to your <a href="#/library">library</a>, then compare again. If not, leave it out.</p>`
      : `<p class="soft small">Optional, but it shows what to add to your library before you write.</p>`}</section>` : ""}`;
}

steps.analyse = { id: () => job.id, received(data) { job = data; draw(); } };

savers.job = async (name, value) => {
  job = await api("PATCH", "applications/" + job.id, { [name]: value });
  if (name === "ad" || name === "url") draw(); // these decide what the page offers next
};

Object.assign(actions, {
  async "add-job"() { location.hash = "#/apply/" + (await api("POST", "applications", {})).id; },
  async "del-job"() {
    if (!confirm("Delete this application, its CV and its answers? This cannot be undone.")) return;
    await api("DELETE", "applications/" + job.id); location.hash = "#/apply";
  },
  rechoose() { choosing = true; draw(); $("[data-act=choose]").focus(); },
  async choose(button) {
    job = await api("PUT", `applications/${job.id}/needs`, { needs: button.dataset.needs });
    location.hash = `#/${Object.keys(TOOLS[job.needs])[0]}/${job.id}`;
  },
});
