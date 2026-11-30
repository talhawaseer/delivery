import { defineConfig } from "@playwright/test";

process.env.DJANGO_ENV = "development";
process.env.DEBUG = "True";
process.env.SECRET_KEY = "task009-local-only-test-secret-key-123456789";
process.env.ALLOWED_HOSTS = "127.0.0.1,localhost,testserver";
process.env.DATABASE_URL = process.env.E2E_DATABASE_URL ?? "postgresql://postgres:postgres@127.0.0.1:5432/homedelivery_e2e";
process.env.CORS_ALLOWED_ORIGINS = "http://127.0.0.1:5173";
process.env.CSRF_TRUSTED_ORIGINS = "http://127.0.0.1:5173";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,
  retries: 0,
  reporter: "list",
  globalSetup: "./e2e/globalSetup.ts",
  globalTeardown: "./e2e/globalTeardown.ts",
  use: { baseURL: "http://127.0.0.1:5173", browserName: "chromium", trace: "retain-on-failure" },
  webServer: [
    {
      command: "..\\backend\\.venv\\Scripts\\python.exe ..\\backend\\manage.py runserver 127.0.0.1:8000 --noreload",
      url: "http://127.0.0.1:8000/api/v1/health/",
      reuseExistingServer: true,
      timeout: 30000,
    },
    {
      command: "npm run dev -- --host 127.0.0.1",
      url: "http://127.0.0.1:5173",
      reuseExistingServer: true,
      timeout: 30000,
    },
  ],
});
