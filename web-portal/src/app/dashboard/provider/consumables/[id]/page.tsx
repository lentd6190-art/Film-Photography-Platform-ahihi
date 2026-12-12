"use client";

import Link from "next/link";
import { Suspense } from "react";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";

import ProtectedRoute from "@/components/auth/ProtectedRoute";
import DashboardLayout from "@/components/layout/DashboardLayout";
import { providerInventoryLocalService } from "@/services/provider-inventory.local.service";
import type {
  Consumable,
  ConsumableFormData,
  StockMovementType,
} from "@/types/provider-inventory";

function formatPrice(value: number) {
  return new Intl.NumberFormat("vi-VN").format(value) + " đ";
}

function formatDate(value: string) {
  if (!value) return "Chưa cập nhật";
  return new Date(value + "T00:00:00").toLocaleDateString("vi-VN");
}

function InfoItem({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <p className="text-sm text-[#806F62]">{label}</p>
      <p className="mt-1 whitespace-pre-wrap font-medium text-[#49382D]">
        {value || "Chưa cập nhật"}
      </p>
    </div>
  );
}

function ConsumableDetailContent() {
  const params = useParams<{ id: string }>();
  const id = params.id;
  const router = useRouter();

  const [item, setItem] = useState<Consumable | null>(null);
  const [form, setForm] = useState<ConsumableFormData | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [editing, setEditing] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState("");

  const [movementType, setMovementType] =
    useState<StockMovementType>("IN");
  const [movementQuantity, setMovementQuantity] = useState("1");
  const [movementNote, setMovementNote] = useState("");
  const [moving, setMoving] = useState(false);

  async function handleDelete() {
    if (!item || deleting) return;
    if (!window.confirm(`Bạn có chắc muốn xóa vật tư "${item.name}"?`)) {
      return;
    }
    try {
      setDeleting(true);
      setDeleteError("");
      await providerInventoryLocalService.deleteConsumable(id);
      router.push("/dashboard/provider/consumables");
    } catch {
      setDeleteError("Không thể xóa vật tư. Vui lòng thử lại.");
      setDeleting(false);
    }
  }
  useEffect(() => {
    let active = true;

    async function loadData() {
      try {
        setLoading(true);
        setError("");

        const result =
          await providerInventoryLocalService.getConsumableById(id);

        if (!active) return;

        setItem(result);

        if (result) {
          setForm({
            name: result.name,
            category: result.category ?? "",
            description: result.description,
            stockQuantity: result.stockQuantity,
            reorderLevel: result.reorderLevel,
            unitPrice: result.unitPrice,
            unit: result.unit,
            expiryDate: result.expiryDate,
            status: result.status,
            relatedServiceIds: result.relatedServiceIds ?? [],
            packageCompatibility: result.packageCompatibility ?? [],
          });
        }
      } catch {
        if (active) {
          setError("Không thể tải thông tin Consumable.");
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    if (id) loadData();

    return () => {
      active = false;
    };
  }, [id]);

  function updateField<K extends keyof ConsumableFormData>(
    field: K,
    value: ConsumableFormData[K],
  ) {
    setForm((current) =>
      current ? { ...current, [field]: value } : current,
    );
  }

  async function handleStockMovement(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    if (!item) return;

    setError("");
    setSuccess("");

    const quantity = Number(movementQuantity);

    if (!Number.isSafeInteger(quantity)) {
      setError("Số lượng phải là số nguyên hợp lệ.");
      return;
    }

    if (
      (movementType === "IN" || movementType === "OUT") &&
      quantity <= 0
    ) {
      setError("Số lượng nhập hoặc xuất phải lớn hơn 0.");
      return;
    }

    if (movementType === "ADJUSTMENT" && quantity === 0) {
      setError("Số điều chỉnh không được bằng 0.");
      return;
    }

    try {
      setMoving(true);

      const updated =
        await providerInventoryLocalService.adjustConsumableStock(
          item.id,
          movementType,
          quantity,
          movementNote,
        );

      setItem(updated);
      setForm((current) =>
        current
          ? { ...current, stockQuantity: updated.stockQuantity }
          : current,
      );

      setMovementQuantity("1");
      setMovementNote("");
      setSuccess("Đã cập nhật tồn kho và ghi nhận lịch sử thành công.");
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Không thể cập nhật tồn kho.",
      );
    } finally {
      setMoving(false);
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!form || !item) return;

    setError("");
    setSuccess("");

    // Số lượng tồn kho chỉ được thay đổi qua chức năng biến động kho.
    const stock = item.stockQuantity;
    const reorder = Number(form.reorderLevel);
    const price = Number(form.unitPrice);

    if (!form.name.trim()) {
      setError("Vui lòng nhập tên Consumable.");
      return;
    }

    if (!form.unit.trim()) {
      setError("Vui lòng nhập đơn vị tính.");
      return;
    }

    if (
      !Number.isSafeInteger(stock) ||
      stock < 0 ||
      !Number.isSafeInteger(reorder) ||
      reorder < 0
    ) {
      setError("Số lượng tồn và ngưỡng tồn kho phải là số nguyên không âm.");
      return;
    }

    if (!Number.isFinite(price) || price < 0) {
      setError("Đơn giá phải là số hợp lệ và không âm.");
      return;
    }

    const data: ConsumableFormData = {
      ...form,
      name: form.name.trim(),
      category: form.category?.trim() ?? "",
      description: form.description.trim(),
      unit: form.unit.trim(),
      stockQuantity: stock,
      reorderLevel: reorder,
      unitPrice: price,
      relatedServiceIds: form.relatedServiceIds ?? [],
      packageCompatibility: form.packageCompatibility ?? [],
    };

    try {
      setSaving(true);

      const updated = await providerInventoryLocalService.updateConsumable(
        item.id,
        data,
      );

      if (!updated) {
        setError("Không tìm thấy Consumable để cập nhật.");
        return;
      }

      setItem(updated);
      setForm({
        name: updated.name,
        category: updated.category ?? "",
        description: updated.description,
        stockQuantity: updated.stockQuantity,
        reorderLevel: updated.reorderLevel,
        unitPrice: updated.unitPrice,
        unit: updated.unit,
        expiryDate: updated.expiryDate,
        status: updated.status,
        relatedServiceIds: updated.relatedServiceIds ?? [],
        packageCompatibility: updated.packageCompatibility ?? [],
      });
      setEditing(false);
      setSuccess("Đã cập nhật Consumable thành công.");
    } catch {
      setError("Không thể lưu thay đổi. Vui lòng thử lại.");
    } finally {
      setSaving(false);
    }
  }

  function cancelEditing() {
    if (!item) return;

    setForm({
      name: item.name,
      category: item.category ?? "",
      description: item.description,
      stockQuantity: item.stockQuantity,
      reorderLevel: item.reorderLevel,
      unitPrice: item.unitPrice,
      unit: item.unit,
      expiryDate: item.expiryDate,
      status: item.status,
      relatedServiceIds: item.relatedServiceIds ?? [],
      packageCompatibility: item.packageCompatibility ?? [],
    });

    setEditing(false);
    setError("");
    setSuccess("");
  }

  return (
    <ProtectedRoute allowedRoles={["SERVICE_PROVIDER"]}>
      <DashboardLayout title="Chi tiết Consumable">
        <div className="mx-auto max-w-5xl space-y-6">
          <Link
            href="/dashboard/provider/consumables"
            className="text-sm font-medium text-[#E94F00] transition-colors hover:text-[#49382D]"
          >
            ← Quay lại danh sách Consumables
          </Link>

          {loading ? (
            <div className="rounded-xl border border-[#E9DED2] bg-white p-10 text-center text-[#806F62]">
              Đang tải thông tin Consumable...
            </div>
          ) : error && !item ? (
            <div
              role="alert"
              className="rounded-xl border border-red-200 bg-red-50 p-5 text-red-700"
            >
              {error}
            </div>
          ) : !item || !form ? (
            <div className="rounded-xl border border-[#E9DED2] bg-white p-10 text-center">
              <h2 className="font-semibold text-[#49382D]">
                Không tìm thấy Consumable
              </h2>
              <p className="mt-2 text-sm text-[#806F62]">
                Consumable không tồn tại trong dữ liệu kiểm thử.
              </p>
            </div>
          ) : (
            <>
              <section className="flex flex-col justify-between gap-4 rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm sm:flex-row sm:items-center">
                <div>
                  <div className="flex flex-wrap items-center gap-3">
                    <h1 className="text-2xl font-bold text-[#49382D]">
                      {item.name}
                    </h1>
                    <span
                      className={`inline-flex rounded-full px-3 py-1 text-xs font-semibold ${
                        item.status === "ACTIVE"
                          ? "bg-green-100 text-green-700"
                          : "bg-[#F5EEE7] text-[#806F62]"
                      }`}
                    >
                      {item.status === "ACTIVE"
                        ? "Đang hoạt động"
                        : "Ngừng hoạt động"}
                    </span>
                  </div>
                  <p className="mt-2 text-sm text-[#806F62]">
                    {item.stockQuantity <= item.reorderLevel
                      ? "Cảnh báo: Tồn kho thấp"
                      : "Tồn kho bình thường"}
                  </p>
                </div>

                {!editing && (
                  <div className="flex flex-wrap gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        setError("");
                        setSuccess("");
                        setEditing(true);
                      }}
                      className="rounded-lg bg-[#FF5A00] px-4 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#E94F00]"
                    >
                      Chỉnh sửa
                    </button>

                    <button
                      type="button"
                      onClick={handleDelete}
                      disabled={deleting}
                      className="rounded-lg border border-red-200 px-4 py-2.5 text-sm font-medium text-red-600 transition-colors hover:bg-red-50 disabled:cursor-not-allowed disabled:opacity-50"
                    >
                      {deleting ? "Đang xóa..." : "Xóa vật tư"}
                    </button>
                  </div>
                )}
              </section>

              {deleteError && (
                <div
                  role="alert"
                  className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700"
                >
                  {deleteError}
                </div>
              )}

              {error && (
                <div
                  role="alert"
                  className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700"
                >
                  {error}
                </div>
              )}

              {success && (
                <div
                  role="status"
                  className="rounded-lg border border-green-200 bg-green-50 p-4 text-sm text-green-700"
                >
                  {success}
                </div>
              )}

              {editing ? (
                <form
                  onSubmit={handleSubmit}
                  className="space-y-8 rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm"
                >
                  <h2 className="border-b border-[#E9DED2] pb-3 text-lg font-semibold text-[#49382D]">
                    Chỉnh sửa Consumable
                  </h2>

                  <div className="grid gap-5 sm:grid-cols-2">
                    <div className="sm:col-span-2">
                      <label
                        htmlFor="name"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Tên Consumable *
                      </label>
                      <input
                        id="name"
                        required
                        value={form.name}
                        onChange={(event) =>
                          updateField("name", event.target.value)
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="category"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Danh mục
                      </label>
                      <input
                        id="category"
                        value={form.category ?? ""}
                        onChange={(event) =>
                          updateField("category", event.target.value)
                        }
                        placeholder="Ví dụ: Film, hóa chất, giấy ảnh"
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="unit"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Đơn vị tính *
                      </label>
                      <input
                        id="unit"
                        required
                        value={form.unit}
                        onChange={(event) =>
                          updateField("unit", event.target.value)
                        }
                        placeholder="Ví dụ: cuộn, hộp, tờ"
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div className="sm:col-span-2">
                      <label
                        htmlFor="description"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Mô tả
                      </label>
                      <textarea
                        id="description"
                        rows={3}
                        value={form.description}
                        onChange={(event) =>
                          updateField("description", event.target.value)
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="reorderLevel"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Ngưỡng tồn kho *
                      </label>
                      <input
                        id="reorderLevel"
                        type="number"
                        min="0"
                        step="1"
                        required
                        value={form.reorderLevel}
                        onChange={(event) =>
                          updateField(
                            "reorderLevel",
                            Number(event.target.value),
                          )
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="unitPrice"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Đơn giá (VNĐ) *
                      </label>
                      <input
                        id="unitPrice"
                        type="number"
                        min="0"
                        step="any"
                        required
                        value={form.unitPrice}
                        onChange={(event) =>
                          updateField("unitPrice", Number(event.target.value))
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="expiryDate"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Hạn sử dụng
                      </label>
                      <input
                        id="expiryDate"
                        type="date"
                        value={form.expiryDate}
                        onChange={(event) =>
                          updateField("expiryDate", event.target.value)
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      />
                    </div>

                    <div>
                      <label
                        htmlFor="status"
                        className="mb-1.5 block text-sm font-medium text-[#49382D]"
                      >
                        Trạng thái
                      </label>
                      <select
                        id="status"
                        value={form.status}
                        onChange={(event) =>
                          updateField(
                            "status",
                            event.target.value as ConsumableFormData["status"],
                          )
                        }
                        className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00] focus:ring-2 focus:ring-orange-100"
                      >
                        <option value="ACTIVE">Đang hoạt động</option>
                        <option value="INACTIVE">Ngừng hoạt động</option>
                      </select>
                    </div>
                  </div>

                  <div className="rounded-lg border border-[#E9DED2] bg-[#FFF9F2] p-4 text-sm text-[#806F62]">
                    Số lượng tồn hiện tại:{" "}
                    <strong className="text-[#49382D]">
                      {item.stockQuantity} {item.unit}
                    </strong>
                    . Muốn thay đổi số lượng, hãy sử dụng chức năng quản lý biến
                    động kho sau khi lưu thông tin.
                  </div>

                  <div className="flex flex-wrap justify-end gap-3 border-t pt-5">
                    <button
                      type="button"
                      onClick={cancelEditing}
                      disabled={saving}
                      className="rounded-lg border border-[#DCCBBB] px-4 py-2.5 text-sm font-medium text-[#49382D] transition-colors hover:bg-[#FFF3E8] disabled:opacity-50"
                    >
                      Hủy
                    </button>
                    <button
                      type="submit"
                      disabled={saving}
                      className="rounded-lg bg-[#FF5A00] px-5 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#E94F00] disabled:cursor-not-allowed disabled:opacity-50"
                    >
                      {saving ? "Đang lưu..." : "Lưu thay đổi"}
                    </button>
                  </div>
                </form>
              ) : (
                <>
                  <section className="grid gap-4 sm:grid-cols-3">
                    <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
                      <p className="text-sm text-[#806F62]">
                        Số lượng tồn kho
                      </p>
                      <p className="mt-2 text-2xl font-bold text-[#49382D]">
                        {item.stockQuantity} {item.unit}
                      </p>
                    </div>

                    <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
                      <p className="text-sm text-[#806F62]">
                        Ngưỡng tồn kho
                      </p>
                      <p className="mt-2 text-2xl font-bold text-[#49382D]">
                        {item.reorderLevel} {item.unit}
                      </p>
                    </div>

                    <div className="rounded-xl border border-[#E9DED2] bg-white p-5 shadow-sm">
                      <p className="text-sm text-[#806F62]">Đơn giá</p>
                      <p className="mt-2 text-2xl font-bold text-[#E94F00]">
                        {formatPrice(item.unitPrice)}
                      </p>
                    </div>
                  </section>

                  <section className="space-y-5 rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm">
                    <h2 className="border-b border-[#E9DED2] pb-3 text-lg font-semibold text-[#49382D]">
                      Quản lý biến động kho
                    </h2>

                    <form
                      onSubmit={handleStockMovement}
                      className="space-y-4"
                    >
                      <div className="grid gap-4 sm:grid-cols-2">
                        <div>
                          <label
                            htmlFor="movementType"
                            className="mb-1.5 block text-sm font-medium text-[#49382D]"
                          >
                            Loại biến động
                          </label>
                          <select
                            id="movementType"
                            value={movementType}
                            onChange={(event) =>
                              setMovementType(
                                event.target.value as StockMovementType,
                              )
                            }
                            className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00]"
                          >
                            <option value="IN">Nhập kho</option>
                            <option value="OUT">Xuất kho</option>
                            <option value="ADJUSTMENT">
                              Điều chỉnh tồn kho
                            </option>
                          </select>
                        </div>

                        <div>
                          <label
                            htmlFor="movementQuantity"
                            className="mb-1.5 block text-sm font-medium text-[#49382D]"
                          >
                            Số lượng
                          </label>
                          <input
                            id="movementQuantity"
                            type="number"
                            step="1"
                            required
                            value={movementQuantity}
                            onChange={(event) =>
                              setMovementQuantity(event.target.value)
                            }
                            placeholder={
                              movementType === "ADJUSTMENT"
                                ? "Số dương để tăng, số âm để giảm"
                                : "Nhập số nguyên dương"
                            }
                            className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00]"
                          />
                        </div>
                      </div>

                      <div>
                        <label
                          htmlFor="movementNote"
                          className="mb-1.5 block text-sm font-medium text-[#49382D]"
                        >
                          Ghi chú
                        </label>
                        <textarea
                          id="movementNote"
                          rows={2}
                          value={movementNote}
                          onChange={(event) =>
                            setMovementNote(event.target.value)
                          }
                          placeholder="Lý do nhập, xuất hoặc điều chỉnh..."
                          className="w-full rounded-lg border border-[#DCCBBB] px-3 py-2.5 text-sm text-[#49382D] outline-none focus:border-[#FF5A00]"
                        />
                      </div>

                      <div className="flex justify-end">
                        <button
                          type="submit"
                          disabled={moving}
                          className="rounded-lg bg-[#FF5A00] px-5 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#E94F00] disabled:cursor-not-allowed disabled:opacity-50"
                        >
                          {moving
                            ? "Đang cập nhật..."
                            : "Xác nhận biến động kho"}
                        </button>
                      </div>
                    </form>
                  </section>

                  <section className="space-y-5 rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm">
                    <h2 className="border-b border-[#E9DED2] pb-3 text-lg font-semibold text-[#49382D]">
                      Thông tin cơ bản
                    </h2>

                    <div className="grid gap-5 sm:grid-cols-2">
                      <InfoItem
                        label="Tên Consumable"
                        value={item.name}
                      />
                      <InfoItem
                        label="Danh mục"
                        value={item.category ?? ""}
                      />
                      <InfoItem
                        label="Đơn vị tính"
                        value={item.unit}
                      />
                      <InfoItem
                        label="Mô tả"
                        value={item.description}
                      />
                      <InfoItem
                        label="Hạn sử dụng"
                        value={formatDate(item.expiryDate)}
                      />
                      <InfoItem
                        label="Trạng thái"
                        value={
                          item.status === "ACTIVE"
                            ? "Đang hoạt động"
                            : "Ngừng hoạt động"
                        }
                      />
                      <InfoItem
                        label="Tình trạng tồn kho"
                        value={
                          item.stockQuantity <= item.reorderLevel
                            ? "Tồn kho thấp - cần bổ sung"
                            : "Tồn kho bình thường"
                        }
                      />
                    </div>
                  </section>

                  <section className="space-y-4 rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm">
                    <h2 className="border-b border-[#E9DED2] pb-3 text-lg font-semibold text-[#49382D]">
                      Lịch sử biến động kho
                    </h2>

                    {!item.stockMovements?.length ? (
                      <p className="py-6 text-center text-sm text-[#806F62]">
                        Chưa có lịch sử biến động kho.
                      </p>
                    ) : (
                      <div className="overflow-x-auto">
                        <table className="w-full min-w-[650px] text-left text-sm">
                          <thead>
                            <tr className="border-b border-[#E9DED2] text-[#806F62]">
                              <th className="px-3 py-3 font-medium">
                                Thời gian
                              </th>
                              <th className="px-3 py-3 font-medium">
                                Loại
                              </th>
                              <th className="px-3 py-3 font-medium">
                                Số lượng
                              </th>
                              <th className="px-3 py-3 font-medium">
                                Trước
                              </th>
                              <th className="px-3 py-3 font-medium">
                                Sau
                              </th>
                              <th className="px-3 py-3 font-medium">
                                Ghi chú
                              </th>
                            </tr>
                          </thead>

                          <tbody>
                            {[...(item.stockMovements ?? [])]
                              .sort(
                                (a, b) =>
                                  new Date(b.createdAt).getTime() -
                                  new Date(a.createdAt).getTime(),
                              )
                              .map((movement) => (
                                <tr
                                  key={movement.id}
                                  className="border-b border-[#F1E9E1] last:border-0"
                                >
                                  <td className="whitespace-nowrap px-3 py-3 text-[#806F62]">
                                    {new Date(
                                      movement.createdAt,
                                    ).toLocaleString("vi-VN")}
                                  </td>
                                  <td className="px-3 py-3 font-medium text-[#49382D]">
                                    {movement.type === "IN"
                                      ? "Nhập kho"
                                      : movement.type === "OUT"
                                        ? "Xuất kho"
                                        : "Điều chỉnh"}
                                  </td>
                                  <td className="px-3 py-3 font-semibold text-[#49382D]">
                                    {movement.quantity > 0 ? "+" : ""}
                                    {movement.quantity}
                                  </td>
                                  <td className="px-3 py-3 text-[#806F62]">
                                    {movement.previousQuantity}
                                  </td>
                                  <td className="px-3 py-3 font-medium text-[#49382D]">
                                    {movement.newQuantity}
                                  </td>
                                  <td className="px-3 py-3 text-[#806F62]">
                                    {movement.note || "—"}
                                  </td>
                                </tr>
                              ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </section>

                  <section className="rounded-xl border border-[#E9DED2] bg-white p-6 shadow-sm">
                    <h2 className="mb-4 text-lg font-semibold text-[#49382D]">
                      Lịch sử dữ liệu
                    </h2>

                    <div className="grid gap-4 sm:grid-cols-2">
                      <InfoItem
                        label="Ngày tạo"
                        value={new Date(item.createdAt).toLocaleString(
                          "vi-VN",
                        )}
                      />
                      <InfoItem
                        label="Cập nhật gần nhất"
                        value={new Date(item.updatedAt).toLocaleString(
                          "vi-VN",
                        )}
                      />
                    </div>
                  </section>
                </>
              )}

              <p className="text-xs text-[#806F62]">
                Thông tin vật tư được tải và cập nhật thông qua Resource API.
                Lịch sử biến động kho bổ sung được lưu cục bộ trên trình duyệt.
              </p>
            </>
          )}
        </div>
      </DashboardLayout>
    </ProtectedRoute>
  );
}
export default function ConsumableDetailPage() {
  return (
    <Suspense
      fallback={
        <div className="p-10 text-center text-[#806F62]">
          Đang tải thông tin Consumable...
        </div>
      }
    >
      <ConsumableDetailContent />
    </Suspense>
  );
}