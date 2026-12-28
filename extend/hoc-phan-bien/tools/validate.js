#!/usr/bin/env node
/* =============================================================================
 * tools/validate.js — KIỂM TRA DỮ LIỆU CỦA BỘ HỌC LUYỆN PHẢN BIỆN ĐỒ ÁN
 * -----------------------------------------------------------------------------
 * (Cùng động cơ với các bộ học trước. Lộ trình ngày 0 + 21 ngày, mã bài N1..N3 và B1..B20.)
 *
 * Cách chạy (cần Node.js >= 18), đứng ở thư mục extend/hoc-phan-bien:
 *     python3 tools/nap-output.py          # chèn output lab từ src/ sang data/
 *     node tools/cap-nhat-danh-sach.js     # ghi danh sách bài vào index.html
 *     node tools/validate.js
 *
 * Script này làm 4 việc:
 *   1. Cắt bộ chấm lệnh (đoạn giữa MATCHER-START / MATCHER-END) từ index.html
 *      và chạy vài bài test nhỏ để chắc bộ chấm hoạt động đúng.
 *   2. Nạp từng file data/*.js trong "hộp cát" (vm) giống trình duyệt.
 *   3. Kiểm tra cấu trúc dữ liệu theo schema.
 *   4. Với MỌI bước terminal: đáp án mẫu (sample) PHẢI được bộ chấm chấp nhận;
 *      các lệnh trong "bad" (nếu có) PHẢI bị từ chối.
 *
 * Kết quả: in bảng thống kê. Có lỗi -> thoát với mã 1 (để dễ dùng trong CI).
 * ============================================================================= */
"use strict";
const fs = require("fs");
const path = require("path");
const vm = require("vm");

const ROOT = path.join(__dirname, "..");            // thư mục hoc-phan-bien (cha của tools/)
const errors = [];                                    // lỗi nghiêm trọng -> thoát mã 1
const warns = [];                                     // cảnh báo -> chỉ in ra
const err = (where, msg) => errors.push(`✗ [${where}] ${msg}`);
const warn = (where, msg) => warns.push(`! [${where}] ${msg}`);

/* ---------- 1. Lấy bộ chấm từ index.html ---------- */
const html = fs.readFileSync(path.join(ROOT, "index.html"), "utf8");
const m = html.match(/\/\*MATCHER-START\*\/([\s\S]*?)\/\*MATCHER-END\*\//);
if (!m) { console.error("Không tìm thấy MATCHER-START/END trong index.html"); process.exit(1); }
const matcherCtx = {};
vm.createContext(matcherCtx);
// Chạy đoạn code bộ chấm rồi "xuất" các hàm cần dùng ra ngoài
vm.runInContext(m[1] + "\n;globalThis.__m = { checkCommand, parseSeg, splitPipes };", matcherCtx);
const { checkCommand } = matcherCtx.__m;

// Vài bài test cho chính bộ chấm (nếu sai là do code index.html bị sửa hỏng)
const selfTests = [
  [[{ cmd: "df", opts: ["-h"] }], "df -h", true],
  [[{ cmd: "df", opts: ["-h"] }], "sudo df -Th", true],
  [[{ cmd: "df", opts: ["-h"] }], "df -i", false],
  [[{ cmd: "ss", opts: ["-t", "-l", "-n", "-p"] }], "ss -tulnp", true],
  [[{ cmd: "ss", opts: ["-t", "-l", "-n", "-p"] }], "ss -tln", false],
  [[{ pipe: [{ cmd: "du", opts: ["-s", "-h"], args: ["/var/*"] }, { cmd: "sort", opts: ["-h"] }] }], "du -sh /var/* | sort -h", true],
  [[{ pipe: [{ cmd: "du", opts: ["-s", "-h"], args: ["/var/*"] }, { cmd: "sort", opts: ["-h"] }] }], "du -sh /var/* | sort -h | tail -5", true],
  [[{ cmd: "kill", args: ["1234"], noOpts: ["-9"] }], "kill -15 1234", true],
  [[{ cmd: "kill", args: ["1234"], noOpts: ["-9"] }], "kill -9 1234", false],
  [[{ cmd: "journalctl", opts: ["-u"], args: [/^kafka(\.service)?$/] }], "journalctl -u kafka.service -n 50", true],
  [[{ cmd: "journalctl", opts: ["--vacuum-size"] }], "journalctl --vacuum-size=200M", true],
  [[{ cmd: "grep", opts: ["-i"], args: [/failed/i, "/var/log/auth.log"] }], `grep -i "Failed password" /var/log/auth.log`, true],
  [[{ re: /^echo \$\?$/ }], "echo $?", true],
  [[{ cmd: "touch", args: ["/tmp/x"] }], "sudo -u app touch /tmp/x", true],
  [[{ cmd: "systemctl", args: ["restart", "nginx"] }], "sudo -i systemctl restart nginx", true],
  [[{ cmd: "switch-mode.ps1", args: ["kafka"] }], ".\\scripts\\switch-mode.ps1 -Mode kafka", true],
  [[{ cmd: "docker", opts: ["--describe"], args: ["compose", "exec", "kafka", /kafka-consumer-groups(\.sh)?$/, "vector-clickhouse"] }],
   "docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group vector-clickhouse", true],
];
selfTests.forEach(([acc, line, want], k) => {
  const got = checkCommand(acc, line).ok;
  if (got !== want) err("MATCHER", `Test #${k + 1} "${line}" mong đợi ${want} nhưng ra ${got}`);
});

/* ---------- 2. Nạp các file data ---------- */
const files = fs.readdirSync(path.join(ROOT, "data")).filter(f => f.endsWith(".js")).sort();
const modules = []; let plan = null;
const dataCtx = {
  registerModule: mod => modules.push(mod),
  registerPlan: p => { plan = p; },
  console,
};
vm.createContext(dataCtx);
for (const f of files) {
  try { vm.runInContext(fs.readFileSync(path.join(ROOT, "data", f), "utf8"), dataCtx, { filename: f }); }
  catch (e) { err(f, "Lỗi cú pháp JavaScript: " + e.message); }
}
// Danh sách file trong index.html phải khớp file thật
const listed = [...html.matchAll(/"data\/([^"]+\.js)"/g)].map(x => x[1]);
files.forEach(f => { if (!listed.includes(f)) err(f, "File có trong data/ nhưng CHƯA khai báo trong DATA_FILES của index.html"); });

/* ---------- 3. Kiểm tra schema ---------- */
const isStr = x => typeof x === "string" && x.trim() !== "";
const TAGS = [undefined, "noc", "theory", "extra", "linux"];
// Số lượng tối thiểu
// core = module nghiệp vụ, thiết kế (B1–B14); còn lại = công nghệ, Java, ngẫu hứng (B15–B20).
// Tình huống terminal không bắt buộc (chỉ module có bằng chứng code / dữ liệu mới có).
const CORE_MIN = { cards: 18, quiz: 10, scenarios: 0 };
const SUP_MIN = { cards: 15, quiz: 8, scenarios: 0 };
const PLAN_DAYS = 21;                                 // ngày 1..21, cộng thêm ngày 0 (bài nền N1–N3)

if (!Array.isArray(plan) || plan.length !== PLAN_DAYS + 1) err("00-plan.js", `Cần đúng ${PLAN_DAYS + 1} mục trong registerPlan([...]): ngày 0 tới ngày ${PLAN_DAYS}`);
else plan.forEach(d => {
  if (!Number.isInteger(d.day) || !isStr(d.title) || !Array.isArray(d.tasks) || !d.tasks.length) err("plan", `Ngày ${d.day} thiếu day/title/tasks`);
});

const rows = [];
const modOrder = id => (id[0] === "N" ? -100 : 0) + parseInt(id.slice(1), 10);   // giống hàm cùng tên trong index.html
for (const mod of modules.sort((a, b) => modOrder(a.id) - modOrder(b.id))) {
  const W = mod.id || "?";
  if (!/^[BN]\d{1,2}$/.test(mod.id || "")) err(W, "id phải dạng B + số (B1..B20) hoặc N + số (N1..N3)");
  for (const k of ["title", "vi", "summary"]) if (!isStr(mod[k])) err(W, `Thiếu ${k}`);
  if (!Number.isInteger(mod.day) || mod.day < 0 || mod.day > PLAN_DAYS) err(W, `day phải là số 0..${PLAN_DAYS}`);
  // Bài học: mảng chuỗi, số dấu ``` phải chẵn
  if (!Array.isArray(mod.lesson) || !mod.lesson.length) err(W, "lesson phải là mảng dòng, không rỗng");
  else {
    if (mod.lesson.some(l => typeof l !== "string")) err(W, "lesson chỉ được chứa chuỗi");
    const fences = mod.lesson.join("\n").split("\n").filter(l => l.trim().startsWith("```")).length;
    if (fences % 2) err(W, "lesson có khối ``` chưa đóng");
  }
  (mod.commands || []).forEach((c, k) => {
    if (!isStr(c.c) || !isStr(c.d)) err(W, `commands[${k}] thiếu c hoặc d`);
    if (!TAGS.includes(c.t)) err(W, `commands[${k}] nhãn t không hợp lệ: ${c.t}`);
  });
  // Thẻ vấn đáp
  const seenQ = new Set();
  (mod.cards || []).forEach((c, k) => {
    if (!isStr(c.q) || !isStr(c.a)) err(W, `cards[${k}] thiếu q hoặc a`);
    if (!Array.isArray(c.keys) || !c.keys.length) err(W, `cards[${k}] thiếu keys (ý chính)`);
    if (!TAGS.includes(c.t)) err(W, `cards[${k}] nhãn t không hợp lệ`);
    if (seenQ.has(c.q)) err(W, `cards[${k}] trùng câu hỏi: ${c.q}`); seenQ.add(c.q);
  });
  // Trắc nghiệm
  const seenQz = new Set();
  (mod.quiz || []).forEach((q, k) => {
    if (!isStr(q.q) || !isStr(q.e)) err(W, `quiz[${k}] thiếu q hoặc e (giải thích)`);
    if (!Array.isArray(q.o) || q.o.length < 3 || q.o.length > 4 || q.o.some(x => !isStr(x))) err(W, `quiz[${k}] o phải có 3–4 lựa chọn`);
    else {
      if (!Number.isInteger(q.a) || q.a < 0 || q.a >= q.o.length) err(W, `quiz[${k}] a (chỉ số đáp án) sai`);
      if (new Set(q.o).size !== q.o.length) err(W, `quiz[${k}] có 2 lựa chọn giống nhau`);
    }
    if (seenQz.has(q.q)) err(W, `quiz[${k}] trùng câu hỏi`); seenQz.add(q.q);
  });
  // Tình huống terminal
  let steps = 0;
  (mod.scenarios || []).forEach((s, k) => {
    const S = `${W} scen[${k}] ${s.title || ""}`;
    if (!isStr(s.title) || !isStr(s.story)) err(S, "thiếu title hoặc story");
    if (!Array.isArray(s.steps) || !s.steps.length) { err(S, "thiếu steps"); return; }
    s.steps.forEach((st, j) => {
      steps++;
      const P = `${S} bước ${j + 1}`;
      if (!isStr(st.task)) err(P, "thiếu task");
      if (!isStr(st.sample)) err(P, "thiếu sample (đáp án mẫu)");
      if (!Array.isArray(st.accept) || !st.accept.length) { err(P, "thiếu accept"); return; }
      st.accept.forEach((a, i) => { if (!a || !(a.cmd || a.pipe || a.re)) err(P, `accept[${i}] phải có cmd, pipe hoặc re`); });
      if (isStr(st.sample) && !checkCommand(st.accept, st.sample).ok) err(P, `đáp án mẫu "${st.sample}" KHÔNG được bộ chấm chấp nhận`);
      (st.good || []).forEach(g => { if (!checkCommand(st.accept, g).ok) err(P, `lệnh "${g}" (good) lẽ ra phải được chấp nhận`); });
      (st.bad || []).forEach(b => { if (checkCommand(st.accept, b).ok) err(P, `lệnh "${b}" (bad) lẽ ra phải bị từ chối`); });
      if (st.out && (!Array.isArray(st.out) || st.out.some(x => typeof x !== "string"))) err(P, "out phải là mảng chuỗi");
      if (!isStr(st.explain)) warn(P, "nên có explain (giải thích output)");
    });
  });
  // So với số lượng tối thiểu
  const min = { ...(mod.core ? CORE_MIN : SUP_MIN) };   // chép ra bản riêng để sửa ngoại lệ không ảnh hưởng module khác
  const cnt = { cards: (mod.cards || []).length, quiz: (mod.quiz || []).length, scenarios: (mod.scenarios || []).length };
  for (const k of Object.keys(min)) if (cnt[k] < min[k]) warn(W, `${k}: ${cnt[k]} < tối thiểu ${min[k]}`);
  rows.push([mod.id, cnt.cards, cnt.quiz, cnt.scenarios, steps, (mod.commands || []).length, (mod.lesson || []).length]);
}

/* ---------- 4. In kết quả ---------- */
console.log("\nModule | Thẻ | Quiz | Tình huống | Bước | Lệnh | Dòng bài học");
console.log("-------|-----|------|------------|------|------|-------------");
rows.forEach(r => console.log(r.map(String).map((x, i) => i ? x.padStart(4) : x.padEnd(6)).join(" | ")));
const tot = rows.reduce((a, r) => a.map((x, i) => i ? x + r[i] : x), ["TỔNG", 0, 0, 0, 0, 0, 0]);
console.log(tot.map(String).map((x, i) => i ? x.padStart(4) : x.padEnd(6)).join(" | "));
if (warns.length) console.log("\nCẢNH BÁO:\n" + warns.join("\n"));
if (errors.length) { console.log("\nLỖI:\n" + errors.join("\n")); console.log(`\n=> ${errors.length} lỗi.`); process.exit(1); }
console.log(`\n=> OK (${modules.length} module, ${selfTests.length} test bộ chấm đều qua).`);
