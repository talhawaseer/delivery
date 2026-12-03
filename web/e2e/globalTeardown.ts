import { rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

export default function globalTeardown() {
  rmSync(join(tmpdir(), "delivery-task009-fixtures.json"), { force: true });
}
