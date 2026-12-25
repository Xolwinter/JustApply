import { connect } from "./ai.js";
import { start } from "./core.js";
import "./application.js";
import "./library.js";
import "./profile.js";

await connect();
start("library");
