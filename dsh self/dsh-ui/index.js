/**
 * dsh-ui — tiny zero-dependency UI kit.
 * Components: statCard, badge, table (sortable), barChart.
 * Every component returns a plain DOM element; styles live in styles.css.
 */

/** Create an element with class and optional text. */
export function h(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text != null) el.textContent = text;
  return el;
}

/** Big-number stat card. delta: { value: number, label?: string } — positive is good/green. */
export function createStatCard({ title, value, suffix = "", delta = null, icon = "" }) {
  const card = h("div", "dsh-stat-card");
  const head = h("div", "dsh-stat-card__head");
  head.append(h("span", "dsh-stat-card__title", title));
  if (icon) head.append(h("span", "dsh-stat-card__icon", icon));
  card.append(head);

  const val = h("div", "dsh-stat-card__value");
  val.append(document.createTextNode(String(value)));
  if (suffix) val.append(h("small", "dsh-stat-card__suffix", suffix));
  card.append(val);

  if (delta) {
    const up = delta.value >= 0;
    const d = h("div", `dsh-stat-card__delta ${up ? "is-up" : "is-down"}`);
    d.append(h("span", "", (up ? "▲ " : "▼ ") + Math.abs(delta.value) + "%"));
    if (delta.label) d.append(h("span", "dsh-stat-card__delta-label", " " + delta.label));
    card.append(d);
  }
  return card;
}

/** Colored pill. type: "ok" | "warn" | "error" | "info". */
export function createBadge({ text, type = "info" }) {
  return h("span", `dsh-badge dsh-badge--${type}`, text);
}

/**
 * Sortable data table.
 * columns: [{ key, title, sortable = true, align = "left", render?: (value, row) => Node|string }]
 * defaultSort: { key, dir: 1 | -1 }
 * Returns { element, setData, getSort } — setData re-renders keeping the current sort.
 */
export function createTable({ columns, data, defaultSort = null }) {
  let rows = [...data];
  let sortKey = defaultSort ? defaultSort.key : null;
  let sortDir = defaultSort ? defaultSort.dir : 1;

  const wrap = h("div", "dsh-table-wrap");
  const table = h("table", "dsh-table");
  const thead = h("thead");
  const tbody = h("tbody");
  const headRow = h("tr");

  columns.forEach((col) => {
    const th = h("th", `dsh-table__th is-${col.align || "left"}`);
    if (col.sortable !== false) {
      const btn = h("button", "dsh-table__sort", col.title);
      btn.type = "button";
      const arrow = h("span", "dsh-table__arrow");
      btn.append(arrow);
      btn.addEventListener("click", () => {
        if (sortKey === col.key) sortDir = -sortDir;
        else { sortKey = col.key; sortDir = 1; }
        render();
      });
      th.append(btn);
      th.dataset.key = col.key;
    } else {
      th.textContent = col.title;
    }
    headRow.append(th);
  });
  thead.append(headRow);
  table.append(thead, tbody);
  wrap.append(table);

  function cmp(a, b) {
    const va = a[sortKey], vb = b[sortKey];
    let out;
    if (typeof va === "number" && typeof vb === "number") out = va - vb;
    else out = String(va).localeCompare(String(vb), "zh-Hans-CN", { numeric: true });
    return out * sortDir;
  }

  function render() {
    // header arrow state
    thead.querySelectorAll("th[data-key]").forEach((th) => {
      const active = th.dataset.key === sortKey;
      th.classList.toggle("is-sorted", active);
      const arrow = th.querySelector(".dsh-table__arrow");
      if (arrow) arrow.textContent = active ? (sortDir === 1 ? "↑" : "↓") : "";
    });

    tbody.replaceChildren();
    const sorted = sortKey ? [...rows].sort(cmp) : rows;
    for (const row of sorted) {
      const tr = h("tr", "dsh-table__row");
      for (const col of columns) {
        const td = h("td", `dsh-table__td is-${col.align || "left"}`);
        const v = row[col.key];
        if (col.render) {
          const out = col.render(v, row);
          td.append(out instanceof Node ? out : document.createTextNode(String(out)));
        } else {
          td.textContent = v == null ? "—" : String(v);
        }
        tr.append(td);
      }
      tbody.append(tr);
    }
  }

  render();
  return {
    element: wrap,
    setData(next) { rows = [...next]; render(); },
    getSort: () => ({ key: sortKey, dir: sortDir }),
  };
}

/**
 * Horizontal bar chart.
 * items: [{ label, value, color? }]; valueFormatter optional.
 */
export function createBarChart({ title = "", items, valueFormatter = (v) => String(v) }) {
  const box = h("div", "dsh-bars");
  if (title) box.append(h("div", "dsh-bars__title", title));
  const max = Math.max(1e-9, ...items.map((i) => i.value));
  for (const item of items) {
    const row = h("div", "dsh-bars__row");
    row.append(h("span", "dsh-bars__label", item.label));
    const track = h("div", "dsh-bars__track");
    const fill = h("div", "dsh-bars__fill");
    fill.style.width = Math.max(2, (item.value / max) * 100) + "%";
    if (item.color) fill.style.background = item.color;
    track.append(fill);
    row.append(track, h("span", "dsh-bars__value", valueFormatter(item.value)));
    box.append(row);
  }
  return box;
}

/** Section wrapper with a title. */
export function createSection({ title, children = [], actions = [] }) {
  const sec = h("section", "dsh-section");
  const head = h("div", "dsh-section__head");
  head.append(h("h2", "dsh-section__title", title));
  const act = h("div", "dsh-section__actions");
  actions.forEach((a) => act.append(a));
  head.append(act);
  sec.append(head);
  children.forEach((c) => sec.append(c));
  return sec;
}
