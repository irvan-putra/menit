// Properties for the Menit web page (site/index.html).
//
// The page's promise is a split: AI apps count, "may include AI" apps never do.
// So the summary total has to equal the AI rows and nothing else, an app and a
// day can only appear once (adding again replaces), and what is shown is what was
// saved in this browser.
import { always, extract } from "@antithesishq/bombadil";

export * from "@antithesishq/bombadil/browser/defaults";

const STORAGE_KEY = "menit-web-v1";

const stored = extract((state) => {
  try {
    const raw = state.window.localStorage.getItem(STORAGE_KEY);
    const list = raw ? JSON.parse(raw) : [];
    return Array.isArray(list) ? list.length : 0;
  } catch {
    return 0;
  }
});

const rows = extract((state) =>
  Array.from(state.document.querySelectorAll("#rows tr")).map((tr) => {
    const cells = tr.querySelectorAll("td");
    return {
      day: cells[0]?.textContent?.trim() ?? "",
      app: cells[1]?.childNodes[0]?.textContent?.trim() ?? "",
      tag: cells[1]?.querySelector(".tag")?.textContent?.trim() ?? "",
      minutes: Number.parseInt(cells[2]?.textContent?.trim() ?? "", 10),
    };
  }),
);

const emptyNoticeShown = extract((state) => {
  const el = state.document.getElementById("empty");
  return el === null
    ? null
    : state.window.getComputedStyle(el).display !== "none";
});

// The big number is the AI total, in the page's own "1 h 5 min" / "12 min" shape.
const aiTotalMinutes = extract((state) => {
  const big = state.document.querySelector("#sum .big");
  const text = big?.textContent?.trim() ?? "";
  if (text === "") return null;
  const hours = /(\d+)\s*h/.exec(text);
  const minutes = /(\d+)\s*min/.exec(text);
  if (hours === null && minutes === null) return null;
  return (hours ? Number(hours[1]) * 60 : 0) + (minutes ? Number(minutes[1]) : 0);
});

const aiRowMinutes = (list: { tag: string; minutes: number }[]) =>
  list.filter((r) => r.tag === "AI").reduce((sum, r) => sum + r.minutes, 0);

// "May include AI: shown separately, not part of the AI total": the summary total
// is exactly the AI rows added up.
export const ai_total_is_the_ai_rows = always(() => {
  const total = aiTotalMinutes.current;
  if (total === null) return rows.current.length === 0;
  return total === aiRowMinutes(rows.current);
});

export const summary_appears_with_entries = always(
  () => (aiTotalMinutes.current !== null) === (rows.current.length > 0),
);

// "Adding the same app and day again replaces it": no day and app appears twice.
export const no_duplicate_day_and_app = always(() => {
  const keys = rows.current.map((r) => `${r.day}\u0000${r.app}`);
  return new Set(keys).size === keys.length;
});

// Every row says which side of the split it is on, and only those two exist.
export const every_row_carries_a_known_tag = always(() =>
  rows.current.every((r) => r.tag === "AI" || r.tag === "may include AI"),
);

// The app only accepts minutes a day can hold.
export const minutes_stay_within_a_day = always(() =>
  rows.current.every((r) => Number.isInteger(r.minutes) && r.minutes >= 1 && r.minutes <= 1440),
);

// "Entries stay in this browser (localStorage)": the table is what was saved.
export const rows_match_saved_entries = always(
  () => rows.current.length === stored.current,
);

export const empty_notice_matches_the_list = always(
  () => emptyNoticeShown.current === (rows.current.length === 0),
);
