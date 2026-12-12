
"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";

import ProtectedRoute from "@/components/auth/ProtectedRoute";
import DashboardLayout from "@/components/layout/DashboardLayout";
import { providerInventoryLocalService } from "@/services/provider-inventory.local.service";
import type { Consumable } from "@/types/provider-inventory";

type StatusFilter = "ALL" | "ACTIVE" | "INACTIVE";
type StockFilter = "ALL" | "LOW" | "NORMAL";

const formatPrice = (value: number) =>
  new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
  }).format(value);

const formatDate = (value: string) => {
  if (!value) return "—";

  const date = new Date(`${value.slice(0, 10)}T00:00:00`);

  return Number.isNaN(date.getTime())
    ? "—"
    : date.toLocaleDateString("vi-VN");
};

export default function ConsumablesPage() {
  const [items, setItems] = useState<Consumable[]>([]);
  const [keyword, setKeyword] = useState("");
  const [statusFilter, setStatusFilter] =
    useState<StatusFilter>("ALL");
  const [stockFilter, setStockFilter] =
    useState<StockFilter>("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const loadItems = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const data =
        await providerInventoryLocalService.getConsumables();

      setItems(data);
    } catch {
      setError("Không thể tải danh sách vật tư tiêu hao.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let cancelled = false;

    providerInventoryLocalService
      .getConsumables()
      .then((data) => {
        if (!cancelled) {
          setItems(data);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setError("Không thể tải danh sách vật tư tiêu hao.");
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  const filteredItems = useMemo(() => {
    const normalizedKeyword = keyword.trim().toLowerCase();

    return items.filter((item) => {
      const matchesKeyword =
        !normalizedKeyword ||
        [
          item.name,
          item.description,
          item.category ?? "",
          item.unit,
        ].some((value) =>
          value.toLowerCase().includes(normalizedKeyword),
        );

      const matchesStatus =
        statusFilter === "ALL" ||
        item.status === statusFilter;

      const isLowStock =
        item.stockQuantity <= item.reorderLevel;

      const matchesStock =
        stockFilter === "ALL" ||
        (stockFilter === "LOW" && isLowStock) ||
        (stockFilter === "NORMAL" && !isLowStock);

      return matchesKeyword && matchesStatus && matchesStock;
    });
  }, [items, keyword, statusFilter, stockFilter]);

  const activeCount = items.filter(
    (item) => item.status === "ACTIVE",
  ).length;

  const lowStockCount = items.filter(
    (item) => item.stockQuantity <= item.reorderLevel,
  ).length;

  return (
    <ProtectedRoute allowedRoles={["SERVICE_PROVIDER"]}>
      <DashboardLayout title="Quản lý vật tư tiêu hao">
        <main className="space-y-6 p-4 md:p-6">
          {/* Tiêu đề và nút thêm vật tư */}
          <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
            <div>
              <h1 className="text-2xl font-bold text-[#49382D]">
                Quản lý vật tư tiêu hao
              </h1>
              <p className="mt-1 text-sm text-[#806F62]">
                Theo dõi số lượng tồn kho, giá và tình trạng vật tư.
              </p>
            </div>

            <Link
              href="/dashboard/provider/consumables/create"
              className="inline-flex items-center justify-center rounded-lg bg-[#FF5A00] px-5 py-3 text-center text-sm font-semibold text-white transition hover:bg-[#E94F00]"
            >
              + Thêm vật tư
            </Link>
          </section>

          {/* Thống kê */}
          <section className="grid gap-4 sm:grid-cols-3">
            <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
              <p className="text-sm text-[#806F62]">
                Tổng vật tư
              </p>
              <p className="mt-2 text-2xl font-bold text-[#49382D]">
                {loading ? "--" : items.length}
              </p>
            </div>

            <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
              <p className="text-sm text-[#806F62]">
                Đang hoạt động
              </p>
              <p className="mt-2 text-2xl font-bold text-green-700">
                {loading ? "--" : activeCount}
              </p>
            </div>

            <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
              <p className="text-sm text-[#806F62]">
                Cần nhập thêm
              </p>
              <p className="mt-2 text-2xl font-bold text-red-600">
                {loading ? "--" : lowStockCount}
              </p>
            </div>
          </section>

          {/* Bộ lọc và danh sách */}
          <section className="space-y-4 rounded-xl border border-[#E9DED2] bg-white p-4 shadow-sm md:p-5">
            <div className="grid gap-3 md:grid-cols-3">
              <input
                type="text"
                value={keyword}
                onChange={(event) =>
                  setKeyword(event.target.value)
                }
                placeholder="Tìm tên, danh mục, mô tả..."
                aria-label="Tìm kiếm vật tư"
                className="w-full rounded-lg border border-[#DCCBBB] bg-white px-4 py-2.5 text-sm text-[#49382D] outline-none placeholder:text-[#A18F80] focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
              />

              <select
                value={statusFilter}
                onChange={(event) =>
                  setStatusFilter(
                    event.target.value as StatusFilter,
                  )
                }
                aria-label="Lọc theo trạng thái"
                className="w-full rounded-lg border border-[#DCCBBB] bg-white px-4 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
              >
                <option value="ALL">Tất cả trạng thái</option>
                <option value="ACTIVE">Đang hoạt động</option>
                <option value="INACTIVE">Ngừng hoạt động</option>
              </select>

              <select
                value={stockFilter}
                onChange={(event) =>
                  setStockFilter(
                    event.target.value as StockFilter,
                  )
                }
                aria-label="Lọc theo tồn kho"
                className="w-full rounded-lg border border-[#DCCBBB] bg-white px-4 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
              >
                <option value="ALL">Tất cả tồn kho</option>
                <option value="LOW">Tồn kho thấp</option>
                <option value="NORMAL">Tồn kho bình thường</option>
              </select>
            </div>

            <div className="flex items-center justify-between gap-3">
              <p className="text-sm text-[#806F62]">
                Hiển thị {filteredItems.length}/{items.length} vật tư
              </p>

              <button
                type="button"
                onClick={() => {
                  setKeyword("");
                  setStatusFilter("ALL");
                  setStockFilter("ALL");
                }}
                className="text-sm font-medium text-[#E94F00] hover:underline"
              >
                Xóa bộ lọc
              </button>
            </div>

            {error && (
              <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                {error}
                <button
                  type="button"
                  onClick={() => void loadItems()}
                  className="ml-2 font-semibold underline"
                >
                  Thử lại
                </button>
              </div>
            )}

            {loading ? (
              <div className="py-12 text-center text-sm text-[#806F62]">
                Đang tải danh sách vật tư...
              </div>
            ) : filteredItems.length === 0 ? (
              <div className="py-12 text-center">
                <p className="text-4xl" aria-hidden="true">
                  📦
                </p>
                <p className="mt-3 font-medium text-[#49382D]">
                  {items.length === 0
                    ? "Chưa có vật tư nào"
                    : "Không tìm thấy vật tư phù hợp."}
                </p>
                <p className="mt-1 text-sm text-[#806F62]">
                  {items.length === 0
                    ? "Hãy thêm vật tư đầu tiên vào danh sách quản lý."
                    : "Thử thay đổi từ khóa hoặc bộ lọc."}
                </p>
                {items.length === 0 && (
                  <Link
                    href="/dashboard/provider/consumables/create"
                    className="mt-4 inline-flex rounded-lg bg-[#FF5A00] px-4 py-2 text-sm font-semibold text-white transition hover:bg-[#E94F00]"
                  >
                    + Thêm vật tư
                  </Link>
                )}
              </div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full min-w-[850px] text-left text-sm">
                  <thead className="bg-[#FFF9F2]">
                    <tr className="border-b border-[#E9DED2] text-[#806F62]">
                      <th className="px-3 py-3 font-semibold">
                        Vật tư
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Danh mục
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Tồn kho
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Mức tối thiểu
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Đơn giá
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Hạn sử dụng
                      </th>
                      <th className="px-3 py-3 font-semibold">
                        Trạng thái
                      </th>
                      <th className="px-3 py-3 text-right font-semibold">
                        Thao tác
                      </th>
                    </tr>
                  </thead>

                  <tbody className="divide-y divide-[#F2EAE2]">
                    {filteredItems.map((item) => {
                      const isLowStock =
                        item.stockQuantity <= item.reorderLevel;

                      return (
                        <tr
                          key={item.id}
                          className="transition-colors hover:bg-[#FFF9F2]"
                        >
                          <td className="px-3 py-4">
                            <p className="font-semibold text-[#49382D]">
                              {item.name}
                            </p>
                            <p className="mt-1 max-w-[220px] truncate text-xs text-[#806F62]">
                              {item.description || "Chưa có mô tả"}
                            </p>
                          </td>

                          <td className="px-3 py-4 text-[#49382D]">
                            {item.category || "—"}
                          </td>

                          <td className="px-3 py-4">
                            <span
                              className={
                                isLowStock
                                  ? "font-semibold text-red-600"
                                  : "font-medium text-[#49382D]"
                              }
                            >
                              {item.stockQuantity} {item.unit}
                            </span>
                            {isLowStock && (
                              <p className="mt-1 text-xs text-red-600">
                                Tồn kho thấp
                              </p>
                            )}
                          </td>

                          <td className="px-3 py-4 text-[#49382D]">
                            {item.reorderLevel} {item.unit}
                          </td>

                          <td className="whitespace-nowrap px-3 py-4 text-[#49382D]">
                            {formatPrice(item.unitPrice)}
                          </td>

                          <td className="whitespace-nowrap px-3 py-4 text-[#49382D]">
                            {formatDate(item.expiryDate)}
                          </td>

                          <td className="px-3 py-4">
                            <span
                              className={
                                item.status === "ACTIVE"
                                  ? "inline-flex rounded-full bg-green-50 px-3 py-1 text-xs font-medium text-green-700"
                                  : "inline-flex rounded-full bg-gray-100 px-3 py-1 text-xs font-medium text-gray-600"
                              }
                            >
                              {item.status === "ACTIVE"
                                ? "Đang hoạt động"
                                : "Ngừng hoạt động"}
                            </span>
                          </td>

                          <td className="px-3 py-4 text-right">
                            <Link
                              href={`/dashboard/provider/consumables/${item.id}`}
                              className="font-semibold text-[#E94F00] hover:underline"
                            >
                              Chi tiết
                            </Link>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <p className="text-xs text-[#806F62]">
            Dữ liệu vật tư chính được quản lý qua Resource API;
            một số thông tin bổ sung phục vụ FPP70 được lưu cục bộ
            trên trình duyệt.
          </p>
        </main>
      </DashboardLayout>
    </ProtectedRoute>
  );
}
