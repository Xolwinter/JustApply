// Finds new facts in what the person changed by hand, on the CV and form pages.
import { actions, api, h, nextStep, toast } from "./core.js";
import { aiButtons, steps } from "./ai.js";

let id = null, view = { edited: 0, suggestions: [] }, reload = null;

/** Call before drawing a page. `redraw` is called when an answer here changes what the page shows. */
export async function loadLearn(applicationId, redraw) {
  id = applicationId; reload = redraw;
  view = await api("GET", `applications/${id}/learn`);
}

const goTo = (label) => `<button class="main" data-act="go-to" data-to="#learn">${label}</button>`;
const texts = () => (view.edited === 1 ? "1 text" : `${view.edited} texts`);

/** The next step this part suggests, or nothing. */
export const learnNext = () => view.suggestions.length
  ? nextStep(`say if ${view.suggestions.length === 1 ? "the new fact" : `the ${view.suggestions.length} new facts`} found in your changes ${view.suggestions.length === 1 ? "is" : "are"} true.`, goTo("Check"))
  : view.edited ? nextStep(`${texts()} may contain something new about you. Look for facts to remember for your next applications.`, goTo("Show me")) : "";

export const learnPanel = () => {
  if (view.suggestions.length) return `<section class="panel" id="learn"><h2>New in your changes: is this true?</h2>
    <p class="soft small">Facts you confirm join your library, and support the text they come from. If one corrects an older fact, remove the old one from your <a href="#/library">library</a>.</p>
    <ul class="list">${view.suggestions.map(({ fact, experience }) => `<li class="fact"><div><span class="tag">${h(experience || "Untitled")}</span>
      <textarea rows="1" data-change="learn-text" data-id="${fact.id}" aria-label="Fact">${h(fact.text)}</textarea></div>
      <div class="row"><button data-act="learn-answer" data-id="${fact.id}" data-status="confirmed">Yes</button><button class="quiet" data-act="learn-answer" data-id="${fact.id}" data-status="rejected">No</button></div>
      ${fact.grounded ? "" : `<div class="flag">This may come from the AI and not from you. Confirm only if it is true.</div>`}</li>`).join("")}</ul></section>`;
  if (view.edited) return `<section class="panel" id="learn"><div class="head" style="margin:0"><div><h2>Did you add something new?</h2>
    <p class="soft small">${texts()} may contain facts your library does not have. Once confirmed, they can be used in all your applications.</p></div>${aiButtons("learn", "Look for new facts")}</div></section>`;
  return "";
};

steps.learn = {
  id: () => id,
  async received(data) {
    await reload();
    toast(data.suggestions.length ? `${data.suggestions.length} to check` : "Nothing new to remember");
  },
};
Object.assign(actions, {
  async "learn-text"(input) { await api("PATCH", "facts/" + input.dataset.id, { text: input.value }); toast("Saved"); },
  async "learn-answer"(button) { await api("PATCH", "facts/" + button.dataset.id, { status: button.dataset.status }); await reload(); },
});
