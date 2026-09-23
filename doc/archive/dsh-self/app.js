import {
  createStatCard,
  createBadge,
  createTable,
  createBarChart,
  createSection,
  h,
} from "./dsh-ui/index.js";

// ---- mock data -------------------------------------------------------------
const services = [
  { name: "api-gateway",     qps: 4820, latency: 42,  errorRate: 0.12, uptime: 99.99, status: "ok"    },
  { name: "user-service",    qps: 2360, latency: 65,  errorRate: 0.31, uptime: 99.95, status: "ok"    },
  { name: "order-service",   qps: 1890, latency: 88,  errorRate: 0.54, uptime: 99.90, status: "ok"    },
  { name: "payment-service", qps: 1240, latency: 120, errorRate: 0.08, uptime: 99.99, status: "ok"    },
  { name: "search-service",  qps: 3150, latency: 96,  errorRate: 1.72, uptime: 99.62, status: "warn"  },
  { name: "auth-service",    qps: 980,  latency: 55,  errorRate: 0.22, uptime: 99.97, status: "ok"    },
  { name: "notify-service",  qps: 640,  latency: 210, errorRate: 3.85, uptime: 98.41, status: "error" },
  { name: "file-service",    qps: 420,  latency: 340, errorRate: 0.96, uptime: 99.71, status: "warn"  },
];

const STATUS_LABEL = { ok: "运行中", warn: "告警", error: "异常" };
const sum = (arr, k) => arr.reduce((s, r) => s + r[k], 0);
const avg = (arr, k) => sum(arr, k) / arr.length;
const fmt = (n, d = 2) => n.toFixed(d);

// ---- stat cards ------------------------------------------------------------
const stats = document.getElementById("stats");
[
  { title: "服务总数",   value: services.length,                 icon: "🧩", delta: { value: 0,    label: "较昨日" } },
  { title: "总 QPS",     value: sum(services, "qps").toLocaleString(), icon: "⚡", delta: { value: 6.4,  label: "较昨日" } },
  { title: "平均延迟",   value: fmt(avg(services, "latency"), 0), suffix: "ms", icon: "⏱", delta: { value: -2.1, label: "较昨日" } },
  { title: "平均错误率", value: fmt(avg(services, "errorRate")), suffix: "%", icon: "🔥", delta: { value: 0.8, label: "较昨日" } },
  { title: "平均可用率", value: fmt(avg(services, "uptime")),    suffix: "%", icon: "✅", delta: { value: 0.02, label: "较昨日" } },
].forEach((c) => stats.append(createStatCard(c)));

// ---- bar chart: top services by QPS ---------------------------------------
document.getElementById("chart").append(
  createSection({
    title: "QPS 排行",
    children: [
      createBarChart({
        title: "各服务每秒请求数",
        items: [...services]
          .sort((a, b) => b.qps - a.qps)
          .slice(0, 5)
          .map((s) => ({
            label: s.name,
            value: s.qps,
            color: s.status === "error" ? "var(--dsh-error)" : s.status === "warn" ? "var(--dsh-warn)" : undefined,
          })),
        valueFormatter: (v) => v.toLocaleString(),
      }),
    ],
  })
);

// ---- sortable services table ------------------------------------------------
const table = createTable({
  columns: [
    { key: "name",      title: "服务名称" },
    { key: "status",    title: "状态", align: "center",
      render: (v) => createBadge({ text: STATUS_LABEL[v] ?? v, type: v }) },
    { key: "qps",       title: "QPS",      align: "right", render: (v) => v.toLocaleString() },
    { key: "latency",   title: "延迟(ms)", align: "right" },
    { key: "errorRate", title: "错误率(%)", align: "right", render: (v) => fmt(v) },
    { key: "uptime",    title: "可用率(%)", align: "right", render: (v) => fmt(v) },
  ],
  data: services,
  defaultSort: { key: "qps", dir: -1 },
});

const hint = h("span", "hint", "");
function syncHint() {
  const { key, dir } = table.getSort();
  const col = { name: "服务名称", status: "状态", qps: "QPS", latency: "延迟", errorRate: "错误率", uptime: "可用率" }[key];
  hint.textContent = key ? `当前排序：${col} · ${dir === 1 ? "升序" : "降序"}` : "";
}
table.element.addEventListener("click", syncHint);
syncHint();

document.getElementById("services").append(
  createSection({ title: "服务列表", children: [table.element], actions: [hint] })
);
