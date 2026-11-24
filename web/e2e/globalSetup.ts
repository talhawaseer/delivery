import { execFileSync } from "node:child_process";
import { writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";

export default function globalSetup() {
  const backend = resolve("..", "backend");
  const python = resolve(backend, ".venv", "Scripts", "python.exe");
  const output = execFileSync(python, ["manage.py", "seed_e2e"], { cwd: backend, env: process.env, encoding: "utf8" });
  writeFileSync(join(tmpdir(), "delivery-task009-fixtures.json"), output.trim(), { mode: 0o600 });
}
