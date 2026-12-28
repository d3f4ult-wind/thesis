#!/usr/bin/env node
/* tools/cap-nhat-danh-sach.js — ghi lại danh sách file trong data/ vào khối dataFiles của index.html.
 * Trình duyệt mở file trực tiếp trên máy thì không tự liệt kê thư mục được, nên danh sách phải nằm sẵn trong index.html.
 * Chạy sau tools/nap-output.py mỗi khi thêm bài mới: node tools/cap-nhat-danh-sach.js */
"use strict";
const fs = require("fs"), path = require("path");
const goc = path.join(__dirname, "..");
// 00-plan trước, rồi N1–N3, rồi B01–B20: tên file sắp theo chữ thì B đứng trước N nên phải tự sắp
const thuTu = f => (f.startsWith("00") ? 0 : f[0] === "N" ? 1 : 2);
const ds = fs.readdirSync(path.join(goc, "data")).filter(f => f.endsWith(".js")).sort((a, b) => thuTu(a) - thuTu(b) || a.localeCompare(b));
const f = path.join(goc, "index.html"), s = fs.readFileSync(f, "utf8");
const moi = s.replace(/dataFiles: \[[\s\S]*?\n  \],/, "dataFiles: [\n" + ds.map(x => `    "data/${x}",`).join("\n") + "\n  ],");
if (moi === s && !ds.every(x => s.includes(`"data/${x}"`))) { console.error("Không tìm thấy khối dataFiles trong index.html"); process.exit(1); }
fs.writeFileSync(f, moi); console.log(`Đã ghi ${ds.length} file vào index.html`);
