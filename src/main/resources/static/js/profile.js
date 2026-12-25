import { api, field, h, main, savers, screens } from "./core.js";

screens.profile = async () => {
  const p = await api("GET", "profile");
  main.innerHTML = `<div class="head"><h1>Profile</h1><span class="soft">Printed on your CV, never added to AI prompts</span></div>
    <form class="panel" data-save="profile"><div class="grid">${field("Full name", "name", p.name, 'autocomplete="name"')}
    ${field("Email", "email", p.email, 'type="email" title="Check this email address."')}${field("Phone", "phone", p.phone)}${field("City", "city", p.city)}</div>
    <div class="gap">${field("Links, separated by spaces", "links", p.links, 'placeholder="linkedin.com/in/you github.com/you"')}</div>
    <div class="grid gap">${field("Languages, for French CVs", "languages_fr", p.languages_fr, 'placeholder="Français : langue maternelle, Anglais : C1"')}
    ${field("Languages, for English CVs", "languages_en", p.languages_en, 'placeholder="French: native, English: C1"')}</div>
    <p class="soft small gap">Photo, age, nationality and family status are left out on purpose: they should not appear on a Canadian CV and are optional in France.</p></form>
    <form class="panel" data-save="profile"><h2>Names to hide from the AI</h2>
    <p class="soft small">One per line: real name =&gt; what the AI sees instead. Use it for clients and internal project names.</p>
    <textarea class="gap" name="hide" aria-label="Names to hide" placeholder="Acme Corp => a large retailer">${h(p.hide)}</textarea></form>`;
};

savers.profile = async (name, value) => api("PUT", "profile", { ...(await api("GET", "profile")), [name]: value });
