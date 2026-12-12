
"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import ProtectedRoute from "@/components/auth/ProtectedRoute";
import DashboardLayout from "@/components/layout/DashboardLayout";
import {
  providerInventoryLocalService,
} from "@/services/provider-inventory.local.service";
import type { ConsumableFormData } from "@/types/provider-inventory";

const inputClass =
  "w-full rounded-lg border border-[#DCCBBB] bg-white px-4 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-[#FF5A00]/10";

const parseList = (value: string): string[] =>
  [...new Set(
    value
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean),
  )];

export default function CreateConsumablePage() {
  const router = useRouter();

  const [form, setForm] = useState({
    name: "",
    category: "",
    description: "",
    stockQuantity: "0",
    reorderLevel: "0",
    unitPrice: "0",
    unit: "",
    expiryDate: "",
    relatedServiceIds: "",
    packageCompatibility: "",
  });

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const updateField = (
    field: keyof typeof form,
    value: string,
  ) => {
    setForm((current) => ({ ...current, [field]: value }));
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");

    const stockQuantity = Number(form.stockQuantity);
    const reorderLevel = Number(form.reorderLevel);
    const unitPrice = Number(form.unitPrice);

    if (!form.name.trim()) {
      setError("Vui lòng nhập tên vật tư.");
      return;
    }

    if (!form.unit.trim()) {
      setError("Vui lòng nhập đơn vị tính.");
      return;
    }

    if (
      !Number.isSafeInteger(stockQuantity) ||
      stockQuantity < 0
    ) {
      setError("Số lượng tồn kho phải là số nguyên không âm.");
      return;
    }

    if (
      !Number.isSafeInteger(reorderLevel) ||
      reorderLevel < 0
    ) {
      setError("Mức tồn kho tối thiểu phải là số nguyên không âm.");
      return;
    }

    if (!Number.isFinite(unitPrice) || unitPrice < 0) {
      setError("Đơn giá phải là số hợp lệ không âm.");
      return;
    }

    const data: ConsumableFormData = {
      name: form.name.trim(),
      category: form.category.trim(),
      description: form.description.trim(),
      stockQuantity,
      reorderLevel,
      unitPrice,
      unit: form.unit.trim(),
      expiryDate: form.expiryDate,
      status: "ACTIVE",
      relatedServiceIds: parseList(form.relatedServiceIds),
      packageCompatibility: parseList(form.packageCompatibility),
      stockMovements: [],
    };

    setSaving(true);

    try {
      await providerInventoryLocalService.createConsumable(data);
      router.push("/dashboard/provider/consumables");
    } catch {
      setError("Không thể tạo vật tư. Vui lòng thử lại.");
      setSaving(false);
    }
  };

  return (
    <ProtectedRoute allowedRoles={["SERVICE_PROVIDER"]}>
      <DashboardLayout title="Thêm vật tư tiêu hao">
        <main className="mx-auto max-w-4xl space-y-6 p-4 md:p-6">
          <div>
            <Link
              href="/dashboard/provider/consumables"
              className="text-sm font-medium text-[#E94F00] hover:underline"
            >
              ← Quay lại danh sách
            </Link>

            <h1 className="mt-3 text-2xl font-bold text-[#49382D]">
              Thêm vật tư tiêu hao
            </h1>
            <p className="mt-1 text-sm text-[#806F62]">
              Nhập thông tin vật tư và thiết lập mức tồn kho.
            </p>
          </div>

          <form
            onSubmit={handleSubmit}
            className="space-y-6 rounded-xl border border-[#E9DED2] bg-white p-5 md:p-6"
          >
            <section className="space-y-4">
              <h2 className="font-semibold text-[#49382D]">
                Thông tin cơ bản
              </h2>

              <div className="grid gap-4 md:grid-cols-2">
                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Tên vật tư <span className="text-red-500">*</span>
                  <input
                    required
                    value={form.name}
                    onChange={(event) =>
                      updateField("name", event.target.value)
                    }
                    className={inputClass}
                    placeholder="Ví dụ: Film Kodak ColorPlus 200"
                  />
                </label>

                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Danh mục
                  <input
                    value={form.category}
                    onChange={(event) =>
                      updateField("category", event.target.value)
                    }
                    className={inputClass}
                    placeholder="Ví dụ: FILM, PHOTO_PAPER"
                  />
                </label>
              </div>

              <label className="block space-y-1.5 text-sm text-[#49382D]">
                Mô tả
                <textarea
                  rows={3}
                  value={form.description}
                  onChange={(event) =>
                    updateField("description", event.target.value)
                  }
                  className={inputClass}
                  placeholder="Mô tả thông tin vật tư..."
                />
              </label>
            </section>

            <div className="border-t border-[#E9DED2]" />

            <section className="space-y-4">
              <h2 className="font-semibold text-[#49382D]">
                Thông tin kho và giá
              </h2>

              <div className="grid gap-4 md:grid-cols-2">
                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Số lượng tồn kho
                  <input
                    type="number"
                    min="0"
                    step="1"
                    required
                    value={form.stockQuantity}
                    onChange={(event) =>
                      updateField("stockQuantity", event.target.value)
                    }
                    className={inputClass}
                  />
                </label>

                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Mức tồn kho tối thiểu
                  <input
                    type="number"
                    min="0"
                    step="1"
                    required
                    value={form.reorderLevel}
                    onChange={(event) =>
                      updateField("reorderLevel", event.target.value)
                    }
                    className={inputClass}
                  />
                </label>

                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Đơn giá (VNĐ)
                  <input
                    type="number"
                    min="0"
                    step="any"
                    required
                    value={form.unitPrice}
                    onChange={(event) =>
                      updateField("unitPrice", event.target.value)
                    }
                    className={inputClass}
                  />
                </label>

                <label className="space-y-1.5 text-sm text-[#49382D]">
                  Đơn vị tính <span className="text-red-500">*</span>
                  <input
                    required
                    value={form.unit}
                    onChange={(event) =>
                      updateField("unit", event.target.value)
                    }
                    className={inputClass}
                    placeholder="Ví dụ: cuộn, tờ, chai"
                  />
                </label>

                <label className="space-y-1.5 text-sm text-[#49382D] md:col-span-2">
                  Hạn sử dụng
                  <input
                    type="date"
                    value={form.expiryDate}
                    onChange={(event) =>
                      updateField("expiryDate", event.target.value)
                    }
                    className={inputClass}
                  />
                </label>
              </div>
            </section>

            <div className="border-t border-[#E9DED2]" />

            <section className="space-y-4">
              <h2 className="font-semibold text-[#49382D]">
                Liên kết dịch vụ và gói dịch vụ
              </h2>

              <label className="block space-y-1.5 text-sm text-[#49382D]">
                ID dịch vụ liên quan
                <input
                  value={form.relatedServiceIds}
                  onChange={(event) =>
                    updateField("relatedServiceIds", event.target.value)
                  }
                  className={inputClass}
                  placeholder="Nhập các ID, phân cách bằng dấu phẩy"
                />
              </label>

              <label className="block space-y-1.5 text-sm text-[#49382D]">
                Gói dịch vụ tương thích
                <input
                  value={form.packageCompatibility}
                  onChange={(event) =>
                    updateField("packageCompatibility", event.target.value)
                  }
                  className={inputClass}
                  placeholder="Nhập tên hoặc ID gói, phân cách bằng dấu phẩy"
                />
              </label>

              <p className="text-xs text-[#806F62]">
                Có thể nhập nhiều giá trị, phân cách bằng dấu phẩy.
              </p>
            </section>

            {error && (
              <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
                {error}
              </div>
            )}

            <div className="flex flex-col-reverse justify-end gap-3 border-t border-[#E9DED2] pt-5 sm:flex-row">
              <Link
                href="/dashboard/provider/consumables"
                className="rounded-lg border border-[#DCCBBB] px-5 py-2.5 text-center text-sm font-semibold text-[#49382D] hover:bg-[#F8F1E7]"
              >
                Hủy
              </Link>

              <button
                type="submit"
                disabled={saving}
                className="rounded-lg bg-[#FF5A00] px-6 py-2.5 text-sm font-semibold text-white transition hover:bg-[#E94F00] disabled:cursor-not-allowed disabled:opacity-60"
              >
                {saving ? "Đang lưu..." : "Tạo vật tư"}
              </button>
            </div>
          </form>

          <p className="text-xs text-[#806F62]">
            Dữ liệu vật tư được xử lý qua service FPP70; một số thông tin bổ sung
            có thể được lưu cục bộ để phục vụ kiểm thử.
          </p>
        </main>
      </DashboardLayout>
    </ProtectedRoute>
  );
}
