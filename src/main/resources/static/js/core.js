// Shared by every screen: server calls, small HTML helpers, events and navigation.
// Feature modules fill these three registries.
export const screens = {}; // name -> async (id) => draws into #main
export const actions = {}; // data-act value -> (button) => ...
export const savers = {};  // data-save value -> async (field name, value) => ...

export const $ = (selector, root = document) => root.querySelector(selector);
export const main = $("#main"), dialog = $("#dialog");
export const h = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);

export async function api(method, path, body) {
  const upload = body instanceof FormData; // the browser then writes the content type itself
  let res;
  try {
    res = await fetch("/api/" + path, {
      method, headers: { "X-JustApply": "1", ...(upload ? {} : { "Content-Type": "application/json" }) },
      body: body === undefined || upload ? body : JSON.stringify(body),
    });
  } catch { throw new Error("The app is not running any more. Start it again."); }
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.detail ?? "The app could not do this.");
  return data;
}

let toastTimer;
export function toast(text, bad = false) {
  const t = $("#toast");
  t.textContent = text; t.className = bad ? "on bad" : "on";
  clearTimeout(toastTimer); toastTimer = setTimeout(() => (t.className = ""), bad ? 7000 : 2200);
}

/** The line at the top of a page that says what to do now. */
export const nextStep = (text, action = "") => `<div class="next"><p><strong>Next step:</strong> ${text}</p>${action}</div>`;

export const field = (label, name, value, attrs = "") => `<label>${label}<input name="${name}" value="${h(value)}" ${attrs}></label>`;
export const select = (label, name, value, options) => `<label>${label}<select name="${name}">${Object.entries(options)
  .map(([k, v]) => `<option value="${k}" ${k === value ? "selected" : ""}>${v}</option>`).join("")}</select></label>`;

async function guard(work, button) {
  if (button) button.disabled = true;
  try { await work(); } catch (e) { toast(e.message, true); } finally { if (button) button.disabled = false; }
}
// Work runs one piece after the other, so a click right after typing always sees the saved text.
let queue = Promise.resolve();
export const enqueue = (work, button) => (queue = queue.then(() => guard(work, button)));

document.addEventListener("click", (event) => {
  const button = event.target.closest("[data-act]");
  if (button?.dataset.act === "go-to") return $(button.dataset.to)?.scrollIntoView({ block: "start", behavior: "smooth" });
  if (button) { event.preventDefault(); enqueue(() => actions[button.dataset.act](button), button); }
});
document.addEventListener("submit", (event) => {
  event.preventDefault();
  const form = event.target;
  if (form.dataset.submit) enqueue(() => actions[form.dataset.submit](form));
});
document.addEventListener("change", (event) => {
  const input = event.target, own = input.dataset.change;
  if (own) return enqueue(() => actions[own](input));
  const saver = input.closest("[data-save]")?.dataset.save;
  if (!saver || !input.name) return;
  if (!input.checkValidity()) return toast(input.title || "Check this value.", true);
  enqueue(async () => { await savers[saver](input.name, input.value); toast("Saved"); });
});

let home;
function route() {
  const [, name = home, id] = location.hash.split("/");
  const section = { cv: "apply", form: "apply", import: "library" }[name] ?? name;
  document.querySelectorAll("[data-nav]").forEach((a) => a.classList.toggle("on", a.dataset.nav === section));
  enqueue(async () => {
    const screen = screens[id ? name + "/id" : name];
    if (!screen) return void (location.hash = "#/" + home);
    try { await screen(id); }
    catch (e) { main.innerHTML = `<div class="panel empty"><h2>This page could not open</h2><p>${h(e.message)}</p><a class="btn" href="#/${home}">Go back to the start</a></div>`; }
    scrollTo(0, 0);
  });
}
export function start(homeScreen) { home = homeScreen; addEventListener("hashchange", route); route(); }
