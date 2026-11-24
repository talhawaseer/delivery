import { readFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

import { expect, test } from "@playwright/test";

const fixtures = JSON.parse(readFileSync(join(tmpdir(), "delivery-task009-fixtures.json"), "utf8")) as {
  product_id: number;
  order_reference: string;
  customer_session: string;
  staff_session: string;
};

test("customer browses catalogue and adds/removes a validated guest cart item", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Fresh groceries, simply ordered." })).toBeVisible();
  await expect(page.getByRole("heading", { name: "E2E Rice" })).toBeVisible();
  await page.getByRole("button", { name: "Add E2E Rice to cart" }).click();
  await expect(page.getByText("E2E Rice").last()).toBeVisible();
  await expect(page.getByText(/Informational subtotal/)).toBeVisible();
  await page.getByRole("button", { name: "Remove" }).click();
  await expect(page.getByText("Your cart is empty. Add something from the catalogue.")).toBeVisible();
});

test("customer session is denied staff order access and staff can process a seeded order", async ({ browser }) => {
  const customerContext = await browser.newContext();
  await customerContext.addCookies([{ name: "sessionid", value: fixtures.customer_session, domain: "127.0.0.1", path: "/", httpOnly: true, sameSite: "Lax" }]);
  const customerPage = await customerContext.newPage();
  await customerPage.goto("http://127.0.0.1:5173/");
  const denied = await customerPage.evaluate(async () => {
    const response = await fetch("/api/v1/admin/orders/", { credentials: "include" });
    return response.status;
  });
  expect(denied).toBe(403);
  const ownOrderStatus = await customerPage.evaluate(async (reference) => {
    const response = await fetch(`/api/v1/orders/${reference}/`, { credentials: "include" });
    return response.status;
  }, fixtures.order_reference);
  expect(ownOrderStatus).toBe(200);
  const unknownOrderStatus = await customerPage.evaluate(async () => {
    const response = await fetch("/api/v1/orders/HD-UNKNOWN00000000/", { credentials: "include" });
    return response.status;
  });
  expect(unknownOrderStatus).toBe(404);
  await customerContext.close();

  const staffPage = await browser.newPage();
  await staffPage.goto("http://127.0.0.1:8000/admin/login/");
  await staffPage.getByLabel("Username:").fill("e2e-staff");
  await staffPage.getByLabel("Password:").fill("Synthetic-E2E-Staff-Only-2026");
  await staffPage.getByRole("button", { name: "Log in" }).click();
  await expect(staffPage).toHaveURL(/\/admin\/$/);
  await staffPage.goto("http://127.0.0.1:5173/admin/orders");
  await expect(staffPage.getByText(fixtures.order_reference)).toBeVisible();
  await staffPage.getByRole("button", { name: fixtures.order_reference }).click();
  await expect(staffPage.getByText("Customer and delivery")).toBeVisible();
  await staffPage.getByRole("button", { name: "Confirmed" }).click();
  await expect(staffPage.locator(".admin-detail-header")).toContainText("Confirmed");
});
