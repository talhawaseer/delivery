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

test("customer browses catalogue and adds/removes a validated guest cart item", async ({ page }, testInfo) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Fresh groceries, simply ordered." })).toBeVisible();
  await expect(page.getByRole("heading", { name: "E2E Rice" })).toBeVisible();
  await page.getByRole("button", { name: "Add E2E Rice to cart" }).click();
  await expect(page.getByText("E2E Rice").last()).toBeVisible();
  await expect(page.getByText(/Informational subtotal/)).toBeVisible();
  await page.screenshot({ path: testInfo.outputPath("customer-catalogue-cart.png"), fullPage: true });
  await page.getByRole("button", { name: "Remove" }).click();
  await expect(page.getByText("Your cart is empty. Add something from the catalogue.")).toBeVisible();
});

test("customer session is denied staff order access and staff can process a seeded order", async ({ browser }, testInfo) => {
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
  const advanceOrder = async (status: string) => {
    await staffPage.getByRole("button", { name: status, exact: true }).click();
    await expect(staffPage.locator(".admin-detail-header")).toContainText(status);
  };
  await advanceOrder("Confirmed");
  await advanceOrder("Preparing");
  await advanceOrder("Ready for Dispatch");
  await staffPage.getByLabel("Rider name").fill("Synthetic E2E Rider");
  await staffPage.getByLabel("Contact number").fill("03001234567");
  await staffPage.getByRole("button", { name: "Save assignment" }).click();
  await expect(staffPage.getByRole("status")).toContainText("Rider assignment saved");
  await expect(staffPage.getByText("Synthetic E2E Rider")).toBeVisible();
  await advanceOrder("Out for Delivery");
  await advanceOrder("Delivered");
  await expect(staffPage.getByText("Synthetic E2E Rider")).toBeVisible();
  await staffPage.screenshot({ path: testInfo.outputPath("admin-delivered-order-history.png"), fullPage: true });

  const customerOrder = await customerPage.evaluate(async (reference) => {
    const response = await fetch(`/api/v1/orders/${reference}/`, { credentials: "include" });
    return { statusCode: response.status, payload: await response.json() };
  }, fixtures.order_reference);
  expect(customerOrder.statusCode).toBe(200);
  expect(customerOrder.payload.status).toBe("delivered");
  await customerContext.close();
});

test("customer checkout creates an order visible to admin", async ({ browser }, testInfo) => {
  const customerPage = await browser.newPage();
  await customerPage.goto("/");
  await customerPage.getByRole("button", { name: "Add E2E Rice to cart" }).click();
  await customerPage.getByRole("link", { name: "Continue to checkout" }).click();
  await expect(customerPage.getByRole("heading", { name: "Delivery details" })).toBeVisible();
  await customerPage.getByLabel("Full name").fill("Synthetic Checkout Guest");
  await customerPage.getByLabel("Phone number").fill("03001112222");
  await customerPage.getByLabel("Complete delivery address").fill("1 Synthetic Checkout Street");
  await customerPage.getByLabel("Delivery locality / area").fill("E2E Zone");
  await customerPage.getByLabel("Delivery area / zone").selectOption({ label: "E2E Zone" });
  await customerPage.getByLabel("Delivery slot").selectOption({ index: 1 });
  await customerPage.getByRole("button", { name: "Place order" }).click();
  await expect(customerPage.getByText("Order confirmed")).toBeVisible();
  const reference = await customerPage.getByRole("heading", { name: /^HD-/ }).textContent();
  expect(reference).toMatch(/^HD-/);
  await customerPage.screenshot({ path: testInfo.outputPath("customer-checkout-confirmation.png"), fullPage: true });

  const staffPage = await browser.newPage();
  await staffPage.goto("http://127.0.0.1:8000/admin/login/");
  await staffPage.getByLabel("Username:").fill("e2e-staff");
  await staffPage.getByLabel("Password:").fill("Synthetic-E2E-Staff-Only-2026");
  await staffPage.getByRole("button", { name: "Log in" }).click();
  await staffPage.goto("http://127.0.0.1:5173/admin/orders");
  await expect(staffPage.getByText(reference!)).toBeVisible();
  await staffPage.getByRole("button", { name: reference! }).click();
  await expect(staffPage.getByText("Synthetic Checkout Guest")).toBeVisible();
  await expect(staffPage.locator(".admin-card").filter({ hasText: "Payment and totals" }).getByText(/223/).last()).toBeVisible();
  await staffPage.screenshot({ path: testInfo.outputPath("admin-checkout-order.png"), fullPage: true });
});
